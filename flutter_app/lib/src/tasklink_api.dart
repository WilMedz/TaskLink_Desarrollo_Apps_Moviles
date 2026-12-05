import 'dart:async';
import 'dart:convert';
import 'dart:typed_data';

import 'package:http/http.dart' as http;

import 'models.dart';

typedef TokenProvider = Future<String?> Function(bool forceRefresh);

class TaskLinkException implements Exception {
  const TaskLinkException(
    this.message, {
    this.statusCode,
    this.connectionFailure = false,
  });

  final String message;
  final int? statusCode;
  final bool connectionFailure;

  bool get accessDenied => statusCode == 401 || statusCode == 403;
}

class TaskLinkApi {
  TaskLinkApi(this._client, this._baseUrl);

  final http.Client _client;
  final Uri _baseUrl;

  static Uri parseBaseUrl(String input, {required bool allowHttp}) {
    final uri = Uri.tryParse(input.trim());
    if (uri == null ||
        uri.host.isEmpty ||
        uri.hasQuery ||
        uri.hasFragment ||
        uri.userInfo.isNotEmpty ||
        (uri.scheme != 'https' && !(allowHttp && uri.scheme == 'http'))) {
      throw const FormatException(
        'Configura API_URL con la dirección del backend de TaskLink.',
      );
    }
    return uri.path.endsWith('/') ? uri : uri.replace(path: '${uri.path}/');
  }

  Future<AccessProfile> loadAccess(
    String expectedUid,
    TokenProvider token,
  ) async {
    final json = await _getJson('access', token);
    try {
      final profile = AccessProfile.fromJson(json as Map<String, dynamic>);
      if (profile.uid != expectedUid) {
        throw const TaskLinkException(
          'El servidor devolvió un usuario diferente al de la sesión.',
          statusCode: 403,
        );
      }
      return profile;
    } on FormatException {
      throw _invalidResponse;
    } on TypeError {
      throw _invalidResponse;
    }
  }

  Future<List<StudentTask>> loadStudentTasks(TokenProvider token) async {
    final json = await _getJson('student/tasks', token);
    try {
      final tasks = (json as List<dynamic>)
          .map((row) => StudentTask.fromJson(row as Map<String, dynamic>))
          .toList();
      tasks.sort((a, b) => a.dueDate.compareTo(b.dueDate));
      return tasks;
    } on FormatException {
      throw _invalidResponse;
    } on TypeError {
      throw _invalidResponse;
    }
  }

  Future<Object?> _getJson(String path, TokenProvider token) =>
      json('GET', path, token);

  Future<Object?> json(
    String method,
    String path,
    TokenProvider token, {
    Map<String, Object?>? body,
    Map<String, String>? query,
  }) async {
    final response = await _request(path, token, (uri) {
      final request = http.Request(method, uri);
      if (body != null) {
        request.headers['Content-Type'] = 'application/json; charset=utf-8';
        request.body = jsonEncode(body);
      }
      return request;
    }, query: query);
    return _decode(response);
  }

  Future<Object?> updateAdminAccount(
    String uid,
    TokenProvider token, {
    required String fullName,
    required String role,
    required bool active,
    required String reason,
  }) => json(
    'PUT',
    'admin/accounts/${Uri.encodeComponent(uid)}',
    token,
    body: {
      'fullName': fullName,
      'role': role,
      'active': active,
      'reason': reason,
    },
  );

  Future<Object?> deleteAdminAccount(
    String uid,
    TokenProvider token, {
    required String reason,
  }) => json(
    'DELETE',
    'admin/accounts/${Uri.encodeComponent(uid)}',
    token,
    body: {'reason': reason},
  );

  Future<Object?> updateAdminCourse(
    int courseId,
    TokenProvider token, {
    required String name,
  }) => json('PUT', 'admin/courses/$courseId', token, body: {'name': name});

  Future<Object?> deleteAdminCourse(int courseId, TokenProvider token) =>
      json('DELETE', 'admin/courses/$courseId', token);

  Future<Object?> replyToGuardianNotice(
    int noticeId,
    TokenProvider token, {
    required String guardianReply,
  }) => json(
    'PUT',
    'tutor/notices/$noticeId/read',
    token,
    body: {'guardianReply': guardianReply},
  );

  Future<Object?> upload(
    String path,
    TokenProvider token,
    UploadFile file, {
    required String part,
    Map<String, String> fields = const {},
  }) async {
    final response = await _request(
      path,
      token,
      (uri) => http.MultipartRequest('POST', uri)
        ..fields.addAll(fields)
        ..files.add(
          http.MultipartFile.fromBytes(part, file.bytes, filename: file.name),
        ),
      timeout: const Duration(seconds: 90),
    );
    return _decode(response);
  }

  Future<Uint8List> download(String path, TokenProvider token) async {
    final response = await _request(
      path,
      token,
      (uri) => http.Request('GET', uri),
      accept: '*/*',
      timeout: const Duration(seconds: 60),
    );
    return response.bodyBytes;
  }

  Future<http.Response> _request(
    String path,
    TokenProvider token,
    http.BaseRequest Function(Uri) create, {
    Map<String, String>? query,
    String accept = 'application/json',
    Duration timeout = const Duration(seconds: 15),
  }) async {
    final relative = Uri.parse(path);
    if (relative.hasAuthority ||
        relative.hasScheme ||
        path.startsWith('/') ||
        relative.pathSegments.any((segment) => segment == '..')) {
      throw const TaskLinkException('Ruta de TaskLink inválida.');
    }
    final resolved = _baseUrl.resolveUri(relative);
    final uri = query == null
        ? resolved
        : resolved.replace(queryParameters: query);
    Future<http.Response> send(bool refresh) async {
      final value = await token(refresh);
      if (value == null || value.isEmpty) {
        throw const TaskLinkException(
          'Vuelve a iniciar sesión.',
          statusCode: 401,
        );
      }
      final request = create(uri)
        ..followRedirects = false
        ..headers['Accept'] = accept
        ..headers['Authorization'] = 'Bearer $value';
      return http.Response.fromStream(await _client.send(request));
    }

    try {
      final response = await (() async {
        final first = await send(false);
        return first.statusCode == 401 ? await send(true) : first;
      })().timeout(timeout);
      if (response.statusCode >= 200 && response.statusCode < 300) {
        return response;
      }
      final message =
          _serverError(response) ??
          switch (response.statusCode) {
            401 => 'Vuelve a iniciar sesión.',
            403 => 'Tu cuenta no tiene permiso para realizar esta operación.',
            404 => 'El registro solicitado ya no está disponible.',
            409 => 'Ya existe un registro o su estado cambió. Actualiza la pantalla.',
            413 => 'El archivo supera el tamaño permitido.',
            503 => 'El servicio todavía no está configurado o está temporalmente indisponible.',
            _ => 'El servidor no pudo completar la operación.',
          };
      throw TaskLinkException(message, statusCode: response.statusCode);
    } on http.ClientException {
      throw const TaskLinkException(
        'No pudimos conectar con el servidor de TaskLink. Revisa tu conexión e inténtalo de nuevo.',
        connectionFailure: true,
      );
    } on TimeoutException {
      throw const TaskLinkException(
        'El servidor de TaskLink tardó en responder. Inténtalo de nuevo.',
        connectionFailure: true,
      );
    }
  }

  Object? _decode(http.Response response) {
    if (response.bodyBytes.isEmpty) return null;
    try {
      return jsonDecode(utf8.decode(response.bodyBytes));
    } on FormatException {
      throw _invalidResponse;
    }
  }

  String? _serverError(http.Response response) {
    if (response.bodyBytes.isEmpty) return null;
    try {
      final decoded = jsonDecode(utf8.decode(response.bodyBytes));
      if (decoded is Map<String, dynamic>) {
        final detail = decoded['detail'] ?? decoded['message'];
        if (detail is String && detail.trim().isNotEmpty) {
          return detail.trim();
        }
      }
    } on FormatException {
      return null;
    }
    return null;
  }

  static const _invalidResponse = TaskLinkException(
    'El servidor devolvió datos con un formato inesperado.',
  );
}

class UploadFile {
  const UploadFile(this.name, this.bytes);

  final String name;
  final Uint8List bytes;
}
