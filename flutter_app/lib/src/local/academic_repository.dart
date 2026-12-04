import '../academic_api.dart';
import '../models.dart';
import '../tasklink_api.dart';
import 'local_database.dart';

class LocalAcademicResult {
  const LocalAcademicResult({
    required this.items,
    required this.fromCache,
    required this.updatedAt,
  });

  final List<Json> items;
  final bool fromCache;
  final DateTime updatedAt;
}

class AcademicRepository {
  AcademicRepository({required this.api, required this.profile});

  final AcademicApi api;
  final AccessProfile profile;

  final LocalDatabase _db = LocalDatabase.instance;

  Future<LocalAcademicResult> loadSchedule() {
    return _load('student/schedule');
  }

  Future<LocalAcademicResult> loadCourses() {
    return _load('student/assignments');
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
    } on TaskLinkException catch (error) {
      if (error.accessDenied) {
        await _db.clearUser(profile.uid);
        rethrow;
      }

      final connectionError =
          error.statusCode == null &&
          (error.message == 'No se pudo conectar con el servidor.' ||
              error.message.startsWith('La operación tardó demasiado.'));

      if (!connectionError) rethrow;

      final cached = await _db.read(
        uid: profile.uid,
        role: profile.role.apiName,
        key: path,
      );

      if (cached == null) rethrow;

      return LocalAcademicResult(
        items: rows(cached.data),
        fromCache: true,
        updatedAt: cached.updatedAt,
      );
    }

    await _db.save(
      uid: profile.uid,
      role: profile.role.apiName,
      key: path,
      data: items,
    );

    return LocalAcademicResult(
      items: items,
      fromCache: false,
      updatedAt: DateTime.now(),
    );
  }
}
