import 'dart:typed_data';

import 'models.dart';
import 'tasklink_api.dart';

typedef Json = Map<String, dynamic>;

class AcademicApi {
  const AcademicApi(this._api, this._token);

  final TaskLinkApi _api;
  final TokenProvider _token;

  Future<Json> get(String path, {Map<String, String>? query}) async =>
      object(await _api.json('GET', path, _token, query: query));

  Future<List<Json>> list(String path, {Map<String, String>? query}) async =>
      rows(await _api.json('GET', path, _token, query: query));

  Future<Object?> write(String method, String path, [Json? body]) =>
      _api.json(method, path, _token, body: body);

  Future<Object?> updateAdminAccount(
    String uid, {
    required String fullName,
    required String role,
    required bool active,
    required String reason,
  }) => _api.updateAdminAccount(
    uid,
    _token,
    fullName: fullName,
    role: role,
    active: active,
    reason: reason,
  );

  Future<Object?> deleteAdminAccount(String uid, {required String reason}) =>
      _api.deleteAdminAccount(uid, _token, reason: reason);

  Future<Object?> updateAdminCourse(int courseId, {required String name}) =>
      _api.updateAdminCourse(courseId, _token, name: name);

  Future<Object?> deleteAdminCourse(int courseId) =>
      _api.deleteAdminCourse(courseId, _token);

  Future<Object?> replyToGuardianNotice(
    int noticeId, {
    required String guardianReply,
  }) => _api.replyToGuardianNotice(
    noticeId,
    _token,
    guardianReply: guardianReply,
  );

  Future<Object?> upload(
    String path,
    UploadFile file, {
    String part = 'file',
    Map<String, String> fields = const {},
  }) => _api.upload(path, _token, file, part: part, fields: fields);

  Future<Uint8List> download(String path) => _api.download(path, _token);

  Future<List<StudentTask>> studentTasks() => _api.loadStudentTasks(_token);

  Future<AcademicPage> page(
    String path,
    int page, {
    Map<String, String> query = const {},
  }) async => AcademicPage.fromJson(
    await get(path, query: {...query, 'page': '$page', 'size': '20'}),
  );

  Future<List<Json>> accounts([AppRole? role]) async {
    final accounts = <Json>[];
    for (int index = 0; ; index++) {
      final data = await page('admin/accounts', index);
      accounts.addAll(
        role == null
            ? data.items
            : data.items.where(
                (r) => r['active'] == true && r['rol'] == role.apiName,
              ),
      );
      if (index + 1 >= data.totalPages) return accounts;
    }
  }

  Future<List<Json>> allPages(
    String path, {
    Map<String, String> query = const {},
  }) async {
    final result = <Json>[];
    for (int index = 0; ; index++) {
      final data = await page(path, index, query: query);
      result.addAll(data.items);
      if (index + 1 >= data.totalPages) return result;
    }
  }
}

class AcademicPage {
  const AcademicPage(this.items, this.totalPages);
  factory AcademicPage.fromJson(Json row) => AcademicPage(
    rows(row['items'] ?? row['content']),
    row['totalPages'] as int? ?? 0,
  );
  final List<Json> items;
  final int totalPages;
}

Json object(Object? value) {
  if (value is Map<String, dynamic>) return value;
  throw const TaskLinkException('El servidor devolvió datos inesperados.');
}

List<Json> rows(Object? value) {
  if (value is List) return value.map(object).toList();
  throw const TaskLinkException('El servidor devolvió una lista inesperada.');
}

String pathValue(Object? value) => Uri.encodeComponent(value.toString());

String label(Json row, String key, [String fallback = '—']) {
  final value = row[key]?.toString().trim();
  return value == null || value.isEmpty ? fallback : value;
}

String accountName(Json account) => label(
  account,
  'displayName',
  label(account, 'email', label(account, 'studentUid', label(account, 'uid'))),
);

String assignmentName(Json assignment) =>
    '${label(assignment, 'courseName')} · ${label(assignment, 'grade')} ${label(assignment, 'sectionName')}';

String dayIso(DateTime date) =>
    '${date.year}-${date.month.toString().padLeft(2, '0')}-${date.day.toString().padLeft(2, '0')}';

String localTimestamp(Object? value) {
  final date = DateTime.tryParse('${value ?? ''}')?.toLocal();
  if (date == null) return '—';
  return '${dayIso(date)} ${date.hour.toString().padLeft(2, '0')}:${date.minute.toString().padLeft(2, '0')}';
}
