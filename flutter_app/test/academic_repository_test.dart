import 'dart:async';
import 'dart:io';

import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:sqflite/sqflite.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart' show databaseFactoryFfi;
import 'package:tasklink_flutter/src/academic_api.dart';
import 'package:tasklink_flutter/src/local/academic_repository.dart';
import 'package:tasklink_flutter/src/local/local_database.dart';
import 'package:tasklink_flutter/src/models.dart';
import 'package:tasklink_flutter/src/tasklink_api.dart';
import 'package:test/test.dart';

import 'tasklink_api_test.dart' show apiWith, jsonResponse, taskJson;

const _uid = 'student-a';
const _taskPath = 'student/tasks';

void main() {
  final database = LocalDatabase.instance;

  late Directory directory;
  setUpAll(() async {
    directory = await Directory.systemTemp.createTemp('tasklink_sqlite_test');
    databaseFactory = databaseFactoryFfi;
    await databaseFactoryFfi.setDatabasesPath(directory.path);
  });
  tearDownAll(() async {
    final db = await database.database;
    await db.close();
    await databaseFactoryFfi.deleteDatabase(db.path);
    await directory.delete();
  });
  setUp(database.clearAll);

  AcademicRepository repository(String uid, MockClient client) =>
      AcademicRepository(
        api: AcademicApi(apiWith(client), (_) async => 'token'),
        profile: AccessProfile(uid: uid, role: AppRole.student),
      );

  final networkError = MockClient((request) async {
    throw http.ClientException('Sin conexión', request.url);
  });

  test('sincroniza tareas y recupera solo el resumen sin conexión', () async {
    final remote = repository(
      _uid,
      MockClient((request) async {
        expect(request.url.path, '/api/student/tasks');
        return jsonResponse([
          {...taskJson(8, '2026-12-10'), 'grade': 19, 'feedback': 'Privado'},
        ]);
      }),
    );
    final synced = await remote.loadTasks();
    expect(synced.fromCache, isFalse);
    expect(synced.savedLocally, isTrue);

    final offline = await repository(_uid, networkError).loadTasks();
    expect(offline.fromCache, isTrue);
    expect(offline.items.single['id'], 8);
    expect(offline.items.single.keys, isNot(contains('grade')));
    expect(offline.items.single.keys, isNot(contains('feedback')));
    await expectLater(
      repository('student-b', networkError).loadTasks(),
      throwsA(isA<TaskLinkException>()),
    );
    await database.clearUser(_uid);
    await expectLater(
      repository(_uid, networkError).loadTasks(),
      throwsA(isA<TaskLinkException>()),
    );
  });

  test(
    'consulta primero al servidor y sustituye los datos SQLite por los frescos',
    () async {
      await database.save(
        uid: _uid,
        role: AppRole.student.apiName,
        key: _taskPath,
        data: [taskJson(8, '2026-12-10')],
      );
      var requests = 0;
      final remote = repository(
        _uid,
        MockClient((request) async {
          requests++;
          expect(request.method, 'GET');
          expect(request.url.path, '/api/student/tasks');
          return jsonResponse([
            {
              ...taskJson(9, '2026-12-11'),
              'title': 'Actividad recién publicada',
            },
          ]);
        }),
      );

      final result = await remote.loadTasks();
      final cached = await database.read(
        uid: _uid,
        role: AppRole.student.apiName,
        key: _taskPath,
      );

      expect(requests, 1);
      expect(result.fromCache, isFalse);
      expect(result.items.single['id'], 9);
      expect(result.items.single['title'], 'Actividad recién publicada');
      expect(rows(cached!.data).single['id'], 9);
    },
  );

  test('un 401 o 403 rechaza el acceso e invalida la caché', () async {
    for (final status in [401, 403]) {
      await database.save(
        uid: _uid,
        role: AppRole.student.apiName,
        key: _taskPath,
        data: [taskJson(8, '2026-12-10')],
      );
      final denied = repository(
        _uid,
        MockClient((_) async => jsonResponse({}, status)),
      );
      await expectLater(
        denied.loadTasks(),
        throwsA(
          isA<TaskLinkException>().having(
            (error) => error.statusCode,
            'status',
            status,
          ),
        ),
      );
      expect(
        await database.read(
          uid: _uid,
          role: AppRole.student.apiName,
          key: _taskPath,
        ),
        isNull,
      );
    }
  });

  test(
    'una consulta en curso no repuebla la caché tras cerrar sesión',
    () async {
      final requestStarted = Completer<void>();
      final response = Completer<http.Response>();
      final remote = repository(
        _uid,
        MockClient((_) {
          requestStarted.complete();
          return response.future;
        }),
      );
      final loading = remote.loadTasks();
      await requestStarted.future;
      await database.clearUser(_uid);
      response.complete(jsonResponse([taskJson(8, '2026-12-10')]));
      expect((await loading).savedLocally, isFalse);
      await expectLater(
        repository(_uid, networkError).loadTasks(),
        throwsA(isA<TaskLinkException>()),
      );
    },
  );

  test('las asignaciones docentes se consultan y aíslan por rol', () async {
    const teacher = AccessProfile(uid: _uid, role: AppRole.teacher);
    final online = AcademicRepository(
      api: AcademicApi(
        apiWith(
          MockClient((request) async {
            expect(request.url.path, '/api/teacher/assignments');
            return jsonResponse([
              {'assignmentId': 1, 'courseName': 'Ciencia'},
            ]);
          }),
        ),
        (_) async => 'token',
      ),
      profile: teacher,
    );
    await online.loadTeachingAssignments();

    final offline = AcademicRepository(
      api: AcademicApi(apiWith(networkError), (_) async => 'token'),
      profile: teacher,
    );
    expect(
      (await offline.loadTeachingAssignments()).items.single['assignmentId'],
      1,
    );
    await expectLater(
      repository(_uid, networkError).loadTeachingAssignments(),
      throwsA(
        isA<TaskLinkException>().having(
          (error) => error.statusCode,
          'status',
          403,
        ),
      ),
    );
  });

  test('rechaza caché expirada y aísla las claves por rol', () async {
    await database.save(
      uid: _uid,
      role: AppRole.student.apiName,
      key: _taskPath,
      data: [taskJson(8, '2026-12-10')],
    );
    final db = await database.database;
    await db.update('academic_cache', {
      'updated_at': DateTime.now()
          .subtract(const Duration(days: 2))
          .millisecondsSinceEpoch,
    });
    expect(
      await database.read(
        uid: _uid,
        role: AppRole.teacher.apiName,
        key: _taskPath,
      ),
      isNull,
    );
    await expectLater(
      repository(_uid, networkError).loadTasks(),
      throwsA(isA<TaskLinkException>()),
    );
  });
}
