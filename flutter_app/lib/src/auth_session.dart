import 'package:firebase_auth/firebase_auth.dart';

import 'models.dart';
import 'tasklink_api.dart';
import 'local/local_database.dart';

class TaskLinkSession {
  const TaskLinkSession({required this.profile, required this.token});

  final AccessProfile profile;
  final TokenProvider token;
}

class AuthSession {
  AuthSession(this._firebase, this._api);

  final FirebaseAuth _firebase;
  final TaskLinkApi _api;

  bool get hasStoredSession => _firebase.currentUser != null;

  Future<TaskLinkSession?> restore() async {
    final user = await _firebase.authStateChanges().first;
    if (user == null) return null;
    try {
      return await _verify(user);
    } on TaskLinkException catch (error) {
      if (!error.accessDenied) rethrow;
      await signOut();
      return null;
    }
  }

  Future<TaskLinkSession> signIn(String email, String password) async {
    final credential = await _firebase.signInWithEmailAndPassword(
      email: email.trim(),
      password: password,
    );
    final user = credential.user;
    if (user == null) {
      throw const TaskLinkException('Firebase no pudo iniciar la sesión.');
    }
    try {
      return await _verify(user, offerVerification: true);
    } on Exception {
      await signOut();
      rethrow;
    }
  }

  Future<TaskLinkSession> _verify(
    User user, {
    bool offerVerification = false,
  }) async {
    await user.reload();
    final current = _firebase.currentUser;
    if (current == null || current.uid != user.uid) {
      throw const TaskLinkException(
        'Vuelve a iniciar sesión.',
        statusCode: 401,
      );
    }
    if (!current.emailVerified) {
      if (offerVerification) {
        await current.sendEmailVerification();
        throw const TaskLinkException(
          'Te enviamos un correo de verificación. Ábrelo y vuelve a iniciar sesión.',
          statusCode: 403,
        );
      }
      throw const TaskLinkException(
        'Verifica tu correo y vuelve a iniciar sesión.',
        statusCode: 403,
      );
    }

    Future<String?> token(bool refresh) {
      final signedIn = _firebase.currentUser;
      if (signedIn == null || signedIn.uid != user.uid) {
        return Future.value(null);
      }
      return signedIn.getIdToken(refresh);
    }

    // Refresh the email_verified claim before authorizing a restored session.
    final accessProfile = await _api.loadAccess(user.uid, (_) => token(true));
    final firebaseName = current.displayName?.trim();
    final fullName = accessProfile.fullName.isNotEmpty
        ? accessProfile.fullName
        : firebaseName ?? '';
    final profile = AccessProfile(
      uid: accessProfile.uid,
      role: accessProfile.role,
      fullName: fullName,
    );
    return TaskLinkSession(profile: profile, token: token);
  }

  Future<void> signOut() async {
    final uid = _firebase.currentUser?.uid;

    await _firebase.signOut();

    if (uid != null) {
      await LocalDatabase.instance.clearUser(uid);
    }
  }
}

String authError(Object error) => switch (error) {
  TaskLinkException(:final message) => message,
  FirebaseAuthException(code: 'invalid-email') => 'Ingresa un correo válido.',
  FirebaseAuthException(
    code: 'invalid-credential' || 'wrong-password' || 'user-not-found',
  ) =>
    'Revisa tu correo y contraseña.',
  FirebaseAuthException(code: 'user-disabled') => 'La cuenta está desactivada.',
  FirebaseAuthException(code: 'too-many-requests') =>
    'Hubo demasiados intentos. Espera e inténtalo de nuevo.',
  FirebaseAuthException(code: 'network-request-failed') =>
    'Revisa tu conexión e inténtalo de nuevo.',
  _ => 'No se pudo completar la operación. Inténtalo de nuevo.',
};
