import 'package:flutter/services.dart';
import 'package:sqflite/sqflite.dart';

import '../academic_api.dart';
import '../models.dart';
import '../tasklink_api.dart';
import 'local_database.dart';

class LocalAcademicResult {
  const LocalAcademicResult({
    required this.items,
    required this.fromCache,
    required this.updatedAt,
    this.savedLocally = true,
  });

  final List<Json> items;
  final bool fromCache;
  final DateTime updatedAt;
  final bool savedLocally;
}

class AcademicRepository {
  AcademicRepository({required this.api, required this.profile});

  final AcademicApi api;
  final AccessProfile profile;

  static const _maxCacheAge = Duration(days: 1);

  final LocalDatabase _db = LocalDatabase.instance;

  Future<LocalAcademicResult> loadSchedule() {
    return switch (profile.role) {
      AppRole.teacher => _load('teacher/schedule', AppRole.teacher),
      _ => _load('student/schedule', AppRole.student),
    };
  }

  Future<LocalAcademicResult> loadCourses() {
    return _load('student/assignments', AppRole.student);
  }

  Future<LocalAcademicResult> loadTeachingAssignments() {
    return _load('teacher/assignments', AppRole.teacher);
  }

  Future<LocalAcademicResult> loadTasks() {
    return _load('student/tasks', AppRole.student);
  }

  Future<LocalAcademicResult> _load(String path, AppRole role) async {
    if (profile.role != role) {
      throw const TaskLinkException(
        'Tu rol no tiene acceso a esta consulta.',
        statusCode: 403,
      );
    }

    final revision = _db.cacheRevision;
    List<Json> items;

    try {
      items = await api.list(path);
      if (path == 'student/tasks') {
        items = items.map(_taskSummary).toList();
      }
    } on TaskLinkException catch (error) {
      if (error.accessDenied) {
        await _tryStorage(() => _db.clearUser(profile.uid));
        rethrow;
      }

      final connectionError =
          error.statusCode == null &&
          (error.message == 'No se pudo conectar con el servidor.' ||
              error.message.startsWith('La operación tardó demasiado.'));

      if (!connectionError) rethrow;

      final cached = await _tryStorage(
        () => _db.read(uid: profile.uid, role: profile.role.apiName, key: path),
      );

      if (_db.cacheRevision != revision || cached == null) rethrow;
      if (DateTime.now().difference(cached.updatedAt) >= _maxCacheAge) {
        throw const TaskLinkException(
          'La copia guardada ha caducado. Conéctate para actualizarla.',
        );
      }

      return LocalAcademicResult(
        items: rows(cached.data),
        fromCache: true,
        updatedAt: cached.updatedAt,
      );
    }

    final updatedAt = DateTime.now();
    final saved = await _tryStorage(() async {
      await _db.save(
        uid: profile.uid,
        role: profile.role.apiName,
        key: path,
        data: items,
        expectedRevision: revision,
      );
      return _db.cacheRevision == revision;
    });

    return LocalAcademicResult(
      items: items,
      fromCache: false,
      updatedAt: updatedAt,
      savedLocally: saved == true,
    );
  }

  Json _taskSummary(Json row) {
    final task = StudentTask.fromJson(row);
    return {
      'id': task.id,
      'title': task.title,
      'description': task.description,
      'courseName': task.courseName,
      'dueDate': dayIso(task.dueDate),
      'submissionStatus': task.submissionStatus,
      'graded': task.graded,
    };
  }

  Future<T?> _tryStorage<T>(Future<T> Function() operation) async {
    try {
      return await operation();
    } on DatabaseException {
      return null;
    } on PlatformException {
      return null;
    } on MissingPluginException {
      return null;
    } on FormatException {
      return null;
    }
  }
}
