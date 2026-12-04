import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import 'models.dart';

typedef TokenProvider = Future<String?> Function(bool forceRefresh);

class TaskLinkException implements Exception {
  const TaskLinkException(this.message, {this.statusCode});

  final String message;
  final int? statusCode;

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

  Future<Object?> _getJson(String path, TokenProvider token) async {
    Future<http.Response> request(bool refresh) async {
      final value = await token(refresh);
      if (value == null || value.isEmpty) {
        throw const TaskLinkException(
          'Vuelve a iniciar sesión.',
          statusCode: 401,
        );
      }
      final uri = _baseUrl.resolve(path);
      final request = http.Request('GET', uri)
        ..followRedirects = false
        ..headers.addAll({
          'Accept': 'application/json',
          'Authorization': 'Bearer $value',
        });
      return http.Response.fromStream(await _client.send(request));
    }

    try {
      final response = await (() async {
        final first = await request(false);
        return first.statusCode == 401 ? await request(true) : first;
      })().timeout(const Duration(seconds: 15));
      switch (response.statusCode) {
        case 200:
          return jsonDecode(utf8.decode(response.bodyBytes));
        case 401:
          throw const TaskLinkException(
            'Vuelve a iniciar sesión.',
            statusCode: 401,
          );
        case 403:
          throw const TaskLinkException(
            'Tu cuenta no tiene permiso para realizar esta consulta.',
            statusCode: 403,
          );
        default:
          throw TaskLinkException(
            'El servidor no pudo completar la consulta.',
            statusCode: response.statusCode,
          );
      }
    } on FormatException {
      throw _invalidResponse;
    } on http.ClientException {
      throw const TaskLinkException('No se pudo conectar con el servidor.');
    } on TimeoutException {
      throw const TaskLinkException(
        'La consulta tardó demasiado. Inténtalo de nuevo.',
      );
    }
  }

  static const _invalidResponse = TaskLinkException(
    'El servidor devolvió datos con un formato inesperado.',
  );
}
