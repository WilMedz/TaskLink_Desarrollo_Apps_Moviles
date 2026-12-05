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
    return _load('student/schedule');
  }

  Future<LocalAcademicResult> loadCourses() {
    return _load('student/assignments');
  }

  Future<LocalAcademicResult> loadTasks() {
    return _load('student/tasks');
  }

  Future<LocalAcademicResult> _load(String path) async {
    if (profile.role != AppRole.student) {
      throw const TaskLinkException(
        'Esta consulta corresponde al estudiante.',
        statusCode: 403,
      );
    }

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

      if (cached == null ||
          DateTime.now().difference(cached.updatedAt) >= _maxCacheAge) {
        rethrow;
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
      );
      return true;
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
