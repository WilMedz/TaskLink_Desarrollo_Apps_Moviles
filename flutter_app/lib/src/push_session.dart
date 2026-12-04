import 'dart:async';

import 'package:firebase_messaging/firebase_messaging.dart';

import 'academic_api.dart';

class PushSession {
  PushSession(this.api, this.uid, this.role);

  final AcademicApi api;
  final String uid;
  final String role;
  final _messaging = FirebaseMessaging.instance;
  final _registered = <String>{};
  StreamSubscription<String>? _rotation;
  Future<void> _work = Future.value();
  Future<bool>? _enabling;
  bool _closed = false;

  Future<bool> enable() {
    if (_closed) return Future.value(false);
    return _enabling ??= _enable().whenComplete(() => _enabling = null);
  }

  Future<bool> _enable() async {
    try {
      final permission = await _messaging.requestPermission();
      if (_closed ||
          (permission.authorizationStatus != AuthorizationStatus.authorized &&
              permission.authorizationStatus !=
                  AuthorizationStatus.provisional)) {
        return false;
      }
      // Firebase Admin sends to registration tokens stored as fcmToken.
      // ignore: deprecated_member_use
      _rotation ??= _messaging.onTokenRefresh.listen((token) {
        unawaited(_register(token));
      }, onError: (Object error) {});
      // ignore: deprecated_member_use
      final token = await _messaging.getToken();
      return token != null && await _register(token);
    } on Exception {
      return false;
    }
  }

  Future<bool> _register(String token) {
    if (_closed) return Future.value(false);
    final result = _work.then((_) async {
      if (_closed) return false;
      try {
        if (!_registered.contains(token)) {
          await api.write('PUT', 'devices', {'fcmToken': token});
          _registered.add(token);
        }
        for (final oldToken
            in _registered.where((old) => old != token).toList()) {
          await api.write('DELETE', 'devices', {'fcmToken': oldToken});
          _registered.remove(oldToken);
        }
        return true;
      } on Exception {
        return false;
      }
    });
    _work = result.then((_) {});
    return result;
  }

  bool belongsToSession(RemoteMessage message) =>
      !_closed &&
      message.data['recipientUid'] == uid &&
      message.data['recipientRole'] == role;

  Future<void> close({bool unlink = false}) async {
    _closed = true;
    await _rotation?.cancel();
    if (!unlink) return;
    await _work;

    final tokens = {..._registered};
    try {
      // ignore: deprecated_member_use
      final token = await _messaging.getToken().timeout(
        const Duration(seconds: 5),
      );
      if (token != null) tokens.add(token);
    } on Exception {
      // Already registered tokens can still be revoked.
    }
    var failed = false;
    for (final token in tokens) {
      try {
        await api.write('DELETE', 'devices', {'fcmToken': token});
      } on Exception {
        failed = true;
      }
    }
    if (failed) {
      try {
        // ignore: deprecated_member_use
        await _messaging.deleteToken().timeout(const Duration(seconds: 5));
      } on Exception {
        // Logout must also work when the device is offline.
      }
    }
  }
}
