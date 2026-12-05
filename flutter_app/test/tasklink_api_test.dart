import 'dart:convert';
import 'dart:typed_data';

import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:tasklink_flutter/src/academic_api.dart';
import 'package:tasklink_flutter/src/models.dart';
import 'package:tasklink_flutter/src/tasklink_api.dart';
import 'package:test/test.dart';

const _profiles = {
  'ESTUDIANTE': AppRole.student,
  'DOCENTE': AppRole.teacher,
  'TUTOR': AppRole.tutor,
  'ADMIN': AppRole.admin,
};

TaskLinkApi apiWith(MockClient client) => TaskLinkApi(
  client,
  TaskLinkApi.parseBaseUrl('https://tasklink.example/api', allowHttp: false),
);

http.Response jsonResponse(Object? body, [int status = 200]) => http.Response(
  jsonEncode(body),
  status,
  headers: {'content-type': 'application/json; charset=utf-8'},
);

Map<String, Object?> taskJson(int id, String dueDate, {bool? graded}) => {
  'id': id,
  'title': 'Actividad $id',
  'description': 'Descripción',
  'dueDate': dueDate,
  'courseName': 'Ciencia y Tecnología',
  'submissionStatus': null,
  'graded': ?graded,
};

void main() {
  test(
    'usa el campo rol y autoriza según el perfil devuelto por el servidor',
    () async {
      for (final entry in _profiles.entries) {
        final api = apiWith(
          MockClient((request) async {
            expect(request.method, 'GET');
            expect(request.url.path, '/api/access');
            expect(request.headers['Authorization'], 'Bearer token');
            return jsonResponse({
              'uid': 'estudiante-prueba',
              'rol': entry.key,
              'emailVerified': true,
              'fullName': 'Nombre de prueba',
            });
          }),
        );
        final access = await api.loadAccess(
          'estudiante-prueba',
          (_) async => 'token',
        );
        expect(access.role, entry.value);
        expect(access.fullName, 'Nombre de prueba');
      }
    },
  );

  test('rechaza un perfil de otro usuario y los roles desconocidos', () async {
    final otherAccount = apiWith(
      MockClient(
        (_) async => jsonResponse({
          'uid': 'otra-cuenta',
          'rol': 'ESTUDIANTE',
          'emailVerified': true,
        }),
      ),
    );
    await expectLater(
      otherAccount.loadAccess('estudiante-prueba', (_) async => 'token'),
      throwsA(
        isA<TaskLinkException>().having(
          (error) => error.statusCode,
          'status',
          403,
        ),
      ),
    );
    final invalidRole = apiWith(
      MockClient(
        (_) async => jsonResponse({
          'uid': 'estudiante-prueba',
          'rol': 'INVITADO',
          'emailVerified': true,
        }),
      ),
    );
    await expectLater(
      invalidRole.loadAccess('estudiante-prueba', (_) async => 'token'),
      throwsA(isA<TaskLinkException>()),
    );
  });

  test(
    'renueva el token una vez y lee las tareas de la sección en orden',
    () async {
      final requests = <String?>[];
      final refreshes = <bool>[];
      final api = apiWith(
        MockClient((request) async {
          requests.add(request.headers['Authorization']);
          expect(request.url.path, '/api/student/tasks');
          if (requests.length == 1) return jsonResponse({}, 401);
          return jsonResponse([
            taskJson(2, '2026-12-10', graded: true),
            taskJson(1, '2026-12-05'),
          ]);
        }),
      );
      final tasks = await api.loadStudentTasks((refresh) async {
        refreshes.add(refresh);
        return refresh ? 'nuevo' : 'anterior';
      });
      expect(refreshes, [false, true]);
      expect(requests, ['Bearer anterior', 'Bearer nuevo']);
      expect(tasks.map((task) => task.id), [1, 2]);
      expect(tasks.map((task) => task.graded), [false, true]);
      expect(tasks.first.courseName, 'Ciencia y Tecnología');
    },
  );

  test('una segunda respuesta 401 termina el reintento', () async {
    var attempts = 0;
    final api = apiWith(
      MockClient((_) async {
        attempts++;
        return jsonResponse({}, 401);
      }),
    );
    await expectLater(
      api.loadStudentTasks((_) async => 'token'),
      throwsA(
        isA<TaskLinkException>().having(
          (error) => error.statusCode,
          'status',
          401,
        ),
      ),
    );
    expect(attempts, 2);
  });

  test('reenvía el adjunto completo al renovar un token vencido', () async {
    final headers = <String?>[];
    final api = apiWith(
      MockClient((request) async {
        headers.add(request.headers['Authorization']);
        expect(request.method, 'POST');
        expect(request.url.path, '/api/student/tasks/7/submissions');
        expect(
          request.headers['content-type'],
          startsWith('multipart/form-data'),
        );
        expect(
          request.body,
          contains('name="attachment"; filename="evidencia.pdf"'),
        );
        expect(request.body, contains('name="comment"'));
        expect(request.body, contains('Entrega de prueba'));
        expect(request.body, contains('%PDF-1.7 ejemplo'));
        return headers.length == 1
            ? jsonResponse({}, 401)
            : jsonResponse({'status': 'ENTREGADA'}, 201);
      }),
    );

    final response = await api.upload(
      'student/tasks/7/submissions',
      (refresh) async => refresh ? 'nuevo' : 'vencido',
      UploadFile(
        'evidencia.pdf',
        Uint8List.fromList(utf8.encode('%PDF-1.7 ejemplo')),
      ),
      part: 'attachment',
      fields: {'comment': 'Entrega de prueba'},
    );
    expect(response, {'status': 'ENTREGADA'});
    expect(headers, ['Bearer vencido', 'Bearer nuevo']);
  });

  test('403 se informa sin renovar el token', () async {
    final refreshes = <bool>[];
    final api = apiWith(MockClient((_) async => jsonResponse({}, 403)));
    await expectLater(
      api.loadStudentTasks((refresh) async {
        refreshes.add(refresh);
        return 'token';
      }),
      throwsA(
        isA<TaskLinkException>().having(
          (error) => error.statusCode,
          'status',
          403,
        ),
      ),
    );
    expect(refreshes, [false]);
  });

  test('actualiza cuentas administrativas por PUT con motivo', () async {
    final api = apiWith(
      MockClient((request) async {
        expect(request.method, 'PUT');
        expect(request.url.path, '/api/admin/accounts/uid-123');
        expect(request.headers['Authorization'], 'Bearer token');
        expect(jsonDecode(request.body), {
          'fullName': 'Ana Pérez',
          'role': 'DOCENTE',
          'active': true,
          'reason': 'Corrección de rol',
        });
        return jsonResponse({'uid': 'uid-123', 'rol': 'DOCENTE'});
      }),
    );

    expect(
      await api.updateAdminAccount(
        'uid-123',
        (_) async => 'token',
        fullName: 'Ana Pérez',
        role: 'DOCENTE',
        active: true,
        reason: 'Corrección de rol',
      ),
      {'uid': 'uid-123', 'rol': 'DOCENTE'},
    );
  });

  test('elimina cuentas administrativas por DELETE con motivo', () async {
    final api = apiWith(
      MockClient((request) async {
        expect(request.method, 'DELETE');
        expect(request.url.path, '/api/admin/accounts/uid-123');
        expect(request.headers['Authorization'], 'Bearer token');
        expect(jsonDecode(request.body), {'reason': 'Cuenta duplicada'});
        return http.Response('', 204);
      }),
    );

    expect(
      await api.deleteAdminAccount(
        'uid-123',
        (_) async => 'token',
        reason: 'Cuenta duplicada',
      ),
      isNull,
    );
  });

  test('actualiza cursos administrativos por PUT', () async {
    final api = apiWith(
      MockClient((request) async {
        expect(request.method, 'PUT');
        expect(request.url.path, '/api/admin/courses/17');
        expect(request.headers['Authorization'], 'Bearer token');
        expect(jsonDecode(request.body), {'name': 'Ciencia y Tecnología'});
        return jsonResponse({'id': 17, 'name': 'Ciencia y Tecnología'});
      }),
    );

    expect(
      await api.updateAdminCourse(
        17,
        (_) async => 'token',
        name: 'Ciencia y Tecnología',
      ),
      {'id': 17, 'name': 'Ciencia y Tecnología'},
    );
  });

  test('elimina cursos administrativos por DELETE', () async {
    final api = apiWith(
      MockClient((request) async {
        expect(request.method, 'DELETE');
        expect(request.url.path, '/api/admin/courses/17');
        expect(request.headers['Authorization'], 'Bearer token');
        return http.Response('', 204);
      }),
    );

    expect(await api.deleteAdminCourse(17, (_) async => 'token'), isNull);
  });

  test('envía la respuesta del tutor al confirmar un aviso', () async {
    final api = apiWith(
      MockClient((request) async {
        expect(request.method, 'PUT');
        expect(request.url.path, '/api/tutor/notices/23/read');
        expect(request.headers['Authorization'], 'Bearer token');
        expect(jsonDecode(request.body), {
          'guardianReply': 'Revisaremos el aviso.',
        });
        return jsonResponse({
          'id': 23,
          'guardianReply': 'Revisaremos el aviso.',
          'repliedAt': '2026-12-05T12:00:00Z',
        });
      }),
    );

    expect(
      await api.replyToGuardianNotice(
        23,
        (_) async => 'token',
        guardianReply: 'Revisaremos el aviso.',
      ),
      {
        'id': 23,
        'guardianReply': 'Revisaremos el aviso.',
        'repliedAt': '2026-12-05T12:00:00Z',
      },
    );
  });

  test('muestra el detalle del backend al rechazar una eliminación', () async {
    final api = apiWith(
      MockClient(
        (_) async => jsonResponse({
          'detail': 'No se puede eliminar la cuenta porque tiene información académica vinculada.',
        }, 409),
      ),
    );

    await expectLater(
      api.deleteAdminAccount(
        'uid-123',
        (_) async => 'token',
        reason: 'Solicitud de baja',
      ),
      throwsA(
        isA<TaskLinkException>().having(
          (error) => error.message,
          'message',
          'No se puede eliminar la cuenta porque tiene información académica vinculada.',
        ),
      ),
    );
  });

  test('envía la fecha ISO como parámetro al consultar asistencia', () async {
    final api = apiWith(
      MockClient((request) async {
        expect(request.method, 'GET');
        expect(
          request.url.path,
          '/api/teacher/teaching-assignments/42/attendance',
        );
        expect(request.url.queryParameters, {'date': '2026-06-15'});
        return jsonResponse([]);
      }),
    );
    final academic = AcademicApi(api, (_) async => 'token');

    expect(
      await academic.list(
        'teacher/teaching-assignments/42/attendance',
        query: {'date': '2026-06-15'},
      ),
      isEmpty,
    );
  });

  test(
    'vencer una tarea usa el día local, y una calificación tiene prioridad',
    () {
      final today = DateTime(2026, 12, 4, 16);
      final overdue = StudentTask.fromJson(taskJson(1, '2026-12-03'));
      final dueToday = StudentTask.fromJson(taskJson(1, '2026-12-04'));
      final graded = StudentTask.fromJson(
        taskJson(1, '2026-12-03', graded: true),
      );
      expect(overdue.stateOn(today), TaskState.overdue);
      expect(dueToday.stateOn(today), TaskState.pending);
      expect(graded.stateOn(today), TaskState.graded);
    },
  );

  test('permite HTTP en desarrollo y exige HTTPS en lanzamiento', () {
    expect(
      TaskLinkApi.parseBaseUrl(
        'http://10.0.2.2:8080/api',
        allowHttp: true,
      ).path,
      '/api/',
    );
    expect(
      () => TaskLinkApi.parseBaseUrl(
        'http://tasklink.example/api',
        allowHttp: false,
      ),
      throwsFormatException,
    );
  });
}
