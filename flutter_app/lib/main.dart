import 'dart:async';

import 'package:firebase_auth/firebase_auth.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:flutter/foundation.dart';
import 'package:material_ui/material_ui.dart';
import 'package:http/http.dart' as http;

import 'firebase_options.dart';
import 'src/auth_session.dart';
import 'src/academic_api.dart';
import 'src/role_shell.dart';
import 'src/tasklink_api.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const TaskLinkApp());
}

class TaskLinkApp extends StatefulWidget {
  const TaskLinkApp({super.key});

  @override
  State<TaskLinkApp> createState() => _TaskLinkAppState();
}

class _TaskLinkAppState extends State<TaskLinkApp> {
  final _client = http.Client();
  late final Future<TaskLinkApi> _startup = _initialize();

  Future<TaskLinkApi> _initialize() async {
    const apiUrl = String.fromEnvironment(
      'API_URL',
      defaultValue: kDebugMode ? 'http://127.0.0.1:8080/api/' : '',
    );
    final baseUrl = TaskLinkApi.parseBaseUrl(apiUrl, allowHttp: kDebugMode);
    await Firebase.initializeApp(
      options: DefaultFirebaseOptions.currentPlatform,
    );
    return TaskLinkApi(_client, baseUrl);
  }

  @override
  void dispose() {
    _client.close();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => MaterialApp(
    title: 'TaskLink',
    theme: ThemeData(colorSchemeSeed: const Color(0xFF164BBD)),
    debugShowCheckedModeBanner: false,
    home: _AnimatedSplashScreen(startup: _startup),
  );
}

class _AnimatedSplashScreen extends StatefulWidget {
  const _AnimatedSplashScreen({required this.startup});

  final Future<TaskLinkApi> startup;

  @override
  State<_AnimatedSplashScreen> createState() => _AnimatedSplashScreenState();
}

class _AnimatedSplashScreenState extends State<_AnimatedSplashScreen> {
  static const _title = 'TaskLink';
  int _revealedCharacters = 0;
  bool _showSubtitle = false;
  Timer? _titleDelay;
  Timer? _letterTimer;
  Timer? _subtitleTimer;
  Timer? _navigationTimer;

  @override
  void initState() {
    super.initState();
    unawaited(
      widget.startup.then<void>((_) {}, onError: (Object _) {}),
    );
    _titleDelay = Timer(const Duration(milliseconds: 350), _startTitle);
    _navigationTimer = Timer(
      const Duration(milliseconds: 2500),
      _openSessionGate,
    );
  }

  void _startTitle() {
    _letterTimer = Timer.periodic(const Duration(milliseconds: 85), (timer) {
      if (!mounted) {
        timer.cancel();
        return;
      }
      setState(() => _revealedCharacters++);
      if (_revealedCharacters == _title.length) {
        timer.cancel();
        _subtitleTimer = Timer(const Duration(milliseconds: 250), () {
          if (mounted) setState(() => _showSubtitle = true);
        });
      }
    });
  }

  Future<void> _openSessionGate() async {
    try {
      final api = await widget.startup;
      if (!mounted) return;
      Navigator.of(context).pushReplacement(
        MaterialPageRoute<void>(
          builder: (_) => _SessionGate(
            auth: AuthSession(FirebaseAuth.instance, api),
            api: api,
          ),
        ),
      );
    } on Exception catch (error) {
      if (!mounted) return;
      Navigator.of(context).pushReplacement(
        MaterialPageRoute<void>(
          builder: (_) => Scaffold(
            appBar: AppBar(title: const Text('TaskLink')),
            body: _StatusPanel(
              message: error is FormatException ? error.message : 'Firebase no pudo iniciar. Revisa la configuración de TaskLink.',
            ),
          ),
        ),
      );
    }
  }

  @override
  void dispose() {
    _titleDelay?.cancel();
    _letterTimer?.cancel();
    _subtitleTimer?.cancel();
    _navigationTimer?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final taskText = _revealedCharacters <= 4
        ? _title.substring(0, _revealedCharacters)
        : 'Task';
    final linkCharacters = _revealedCharacters <= 4
        ? 0
        : _revealedCharacters - 4;
    return Scaffold(
      backgroundColor: Colors.white,
      body: Center(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Image.asset(
              'assets/logo_tasklink.png',
              width: 168,
              height: 168,
              fit: BoxFit.contain,
            ),
            const SizedBox(height: 18),
            Text.rich(
              TextSpan(
                children: [
                  TextSpan(
                    text: taskText,
                    style: const TextStyle(color: Color(0xFF0A2458)),
                  ),
                  TextSpan(
                    text: _title.substring(4, 4 + linkCharacters),
                    style: const TextStyle(color: Color(0xFF0B74E5)),
                  ),
                ],
              ),
              style: const TextStyle(
                fontSize: 42,
                fontWeight: FontWeight.bold,
                height: 1.1,
              ),
            ),
            const SizedBox(height: 12),
            AnimatedOpacity(
              opacity: _showSubtitle ? 1 : 0,
              duration: const Duration(milliseconds: 500),
              curve: Curves.easeInOut,
              child: const Text(
                'APRENDER  •  ENTREGAR  •  AVANZAR',
                textAlign: TextAlign.center,
                style: TextStyle(
                  color: Color(0xFF52627A),
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                  letterSpacing: 1.1,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _SessionGate extends StatefulWidget {
  const _SessionGate({required this.auth, required this.api});

  final AuthSession auth;
  final TaskLinkApi api;

  @override
  State<_SessionGate> createState() => _SessionGateState();
}

class _SessionGateState extends State<_SessionGate> {
  TaskLinkSession? _session;
  String? _error;
  bool _restoring = true;
  bool _working = false;

  @override
  void initState() {
    super.initState();
    _restore();
  }

  Future<void> _restore() async {
    if (_working) return;
    setState(() {
      _restoring = true;
      _working = true;
      _error = null;
    });
    try {
      final session = await widget.auth.restore();
      if (mounted) setState(() => _session = session);
    } on Exception catch (error) {
      if (mounted) setState(() => _error = authError(error));
    } finally {
      if (mounted) {
        setState(() {
          _working = false;
          _restoring = false;
        });
      }
    }
  }

  Future<void> _signIn(String email, String password) async {
    if (_working) return;
    setState(() {
      _working = true;
      _error = null;
    });
    try {
      final session = await widget.auth.signIn(email, password);
      if (mounted) setState(() => _session = session);
    } on Exception catch (error) {
      if (mounted) setState(() => _error = authError(error));
    } finally {
      if (mounted) setState(() => _working = false);
    }
  }

  Future<void> _signOut({String? message}) async {
    if (_working) return;
    setState(() => _working = true);
    try {
      await widget.auth.signOut();
      if (mounted) {
        setState(() {
          _session = null;
          _error = message;
        });
      }
    } on Exception catch (error) {
      if (mounted) {
        ScaffoldMessenger.of(context)
            .showSnackBar(SnackBar(content: Text(authError(error))));
      }
    } finally {
      if (mounted) setState(() => _working = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    if (_restoring) {
      return const Scaffold(body: Center(child: CircularProgressIndicator()));
    }
    final session = _session;
    if (session == null) {
      return _LoginPage(
        busy: _working,
        error: _error,
        onSignIn: _signIn,
        onRetrySession: _error != null && widget.auth.hasStoredSession
            ? _restore
            : null,
      );
    }
    return RoleShell(
      key: ValueKey(session.profile.uid),
      profile: session.profile,
      api: AcademicApi(widget.api, session.token),
      email: FirebaseAuth.instance.currentUser?.email,
      onLogout: _signOut,
    );
  }
}

class _LoginPage extends StatefulWidget {
  const _LoginPage({
    required this.busy,
    required this.error,
    required this.onSignIn,
    required this.onRetrySession,
  });

  final bool busy;
  final String? error;
  final Future<void> Function(String, String) onSignIn;
  final Future<void> Function()? onRetrySession;

  @override
  State<_LoginPage> createState() => _LoginPageState();
}

class _LoginPageState extends State<_LoginPage> {
  final _form = GlobalKey<FormState>();
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _hidePassword = true;

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  void _submit() {
    if (!widget.busy && _form.currentState!.validate()) {
      FocusScope.of(context).unfocus();
      widget.onSignIn(_email.text, _password.text);
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Scaffold(
      body: SafeArea(
        child: Center(
          child: SingleChildScrollView(
            padding: const EdgeInsets.all(24),
            child: ConstrainedBox(
              constraints: const BoxConstraints(maxWidth: 420),
              child: AutofillGroup(
                child: Form(
                  key: _form,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      Text('TaskLink', style: theme.textTheme.headlineLarge),
                      const SizedBox(height: 8),
                      Text('Inicia sesión', style: theme.textTheme.titleLarge),
                      const SizedBox(height: 24),
                      TextFormField(
                        controller: _email,
                        keyboardType: TextInputType.emailAddress,
                        textInputAction: TextInputAction.next,
                        autofillHints: const [AutofillHints.email],
                        enabled: !widget.busy,
                        decoration: const InputDecoration(
                          labelText: 'Correo',
                          border: OutlineInputBorder(),
                        ),
                        validator: (value) => (value ?? '').trim().contains('@')
                            ? null
                            : 'Ingresa tu correo.',
                      ),
                      const SizedBox(height: 12),
                      TextFormField(
                        controller: _password,
                        obscureText: _hidePassword,
                        autofillHints: const [AutofillHints.password],
                        onFieldSubmitted: (_) => _submit(),
                        enabled: !widget.busy,
                        decoration: InputDecoration(
                          labelText: 'Contraseña',
                          border: const OutlineInputBorder(),
                          suffixIcon: IconButton(
                            tooltip: _hidePassword
                                ? 'Mostrar contraseña'
                                : 'Ocultar contraseña',
                            onPressed: () =>
                                setState(() => _hidePassword = !_hidePassword),
                            icon: Icon(
                              _hidePassword
                                  ? Icons.visibility
                                  : Icons.visibility_off,
                            ),
                          ),
                        ),
                        validator: (value) => (value ?? '').isEmpty
                            ? 'Ingresa tu contraseña.'
                            : null,
                      ),
                      if (widget.error case final error?) ...[
                        const SizedBox(height: 12),
                        Text(
                          error,
                          style: TextStyle(color: theme.colorScheme.error),
                        ),
                      ],
                      const SizedBox(height: 20),
                      FilledButton(
                        onPressed: widget.busy ? null : _submit,
                        child: Text(
                          widget.busy ? 'Ingresando…' : 'Iniciar sesión',
                        ),
                      ),
                      if (widget.onRetrySession case final retry?)
                        TextButton(
                          onPressed: widget.busy ? null : retry,
                          child: const Text('Recuperar sesión'),
                        ),
                    ],
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _StatusPanel extends StatelessWidget {
  const _StatusPanel({required this.message});

  final String message;

  @override
  Widget build(BuildContext context) => Center(
    child: Padding(
      padding: const EdgeInsets.all(24),
      child: Text(message, textAlign: TextAlign.center),
    ),
  );
}
