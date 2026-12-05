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
import 'src/design_system/app_theme.dart';
import 'src/design_system/components.dart';
import 'src/design_system/brand_artwork.dart';
import 'src/login_page.dart';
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
  late Future<TaskLinkApi> _startup = _initialize();
  bool _splashAnimationComplete = false;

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

  void _completeSplashAnimation() {
    if (!mounted || _splashAnimationComplete) return;
    setState(() => _splashAnimationComplete = true);
  }

  @override
  Widget build(BuildContext context) => MaterialApp(
    title: 'TaskLink',
    theme: taskLinkTheme(),
    locale: const Locale('es', 'PE'),
    supportedLocales: const [Locale('es', 'PE')],
    localizationsDelegates: GlobalMaterialLocalizations.delegates,
    debugShowCheckedModeBanner: false,
    home: FutureBuilder<TaskLinkApi>(
      future: _startup,
      builder: (context, snapshot) {
        final api = snapshot.data;
        if (api != null && _splashAnimationComplete) {
          return _SessionGate(
            auth: AuthSession(FirebaseAuth.instance, api),
            api: api,
          );
        }
        if (snapshot.hasError) {
          final error = snapshot.error;
          return Scaffold(
            appBar: AppBar(title: const Text('TaskLink')),
            body: _StatusPanel(
              message: error is FormatException
                  ? error.message
                  : 'No se pudieron iniciar los servicios de TaskLink.',
              retry: error is FormatException
                  ? null
                  : () {
                      setState(() {
                        _startup = _initialize();
                      });
                    },
            ),
          );
        }
        return _BrandStartup(
          'Iniciando TaskLink…',
          onAnimationComplete: _completeSplashAnimation,
        );
      },
    ),
  );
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
  bool _connectionIssue = false;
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
      _connectionIssue = false;
    });
    try {
      final session = await widget.auth.restore();
      if (mounted) setState(() => _session = session);
    } on Exception catch (error) {
      if (mounted) {
        setState(() {
          _error = authError(error);
          _connectionIssue = switch (error) {
            TaskLinkException(:final connectionFailure) => connectionFailure,
            FirebaseAuthException(code: 'network-request-failed') => true,
            _ => false,
          };
        });
      }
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
      _connectionIssue = false;
    });
    try {
      final session = await widget.auth.signIn(email, password);
      if (mounted) setState(() => _session = session);
    } on Exception catch (error) {
      if (mounted) {
        setState(() {
          _error = authError(error);
          _connectionIssue = switch (error) {
            TaskLinkException(:final connectionFailure) => connectionFailure,
            FirebaseAuthException(code: 'network-request-failed') => true,
            _ => false,
          };
        });
      }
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
      return const _BrandStartup('Comprobando tu sesión…', animate: false);
    }
    final session = _session;
    if (session == null) {
      return LoginPage(
        busy: _working,
        error: _error,
        connectionIssue: _connectionIssue,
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
      displayName: FirebaseAuth.instance.currentUser?.displayName,
      onLogout: _signOut,
    );
  }
}

class _BrandStartup extends StatefulWidget {
  const _BrandStartup(
    this.message, {
    this.animate = true,
    this.onAnimationComplete,
  });

  final String message;
  final bool animate;
  final VoidCallback? onAnimationComplete;

  @override
  State<_BrandStartup> createState() => _BrandStartupState();
}

class _BrandStartupState extends State<_BrandStartup> {
  static const _brandName = 'TaskLink';
  static const _typingInterval = Duration(milliseconds: 85);
  static const _splashDuration = Duration(milliseconds: 1800);
  static const _subtitleFadeDuration = Duration(milliseconds: 350);

  Timer? _typingTimer;
  Timer? _completionTimer;
  int _visibleCharacters = 0;
  bool _showSubtitle = false;

  @override
  void initState() {
    super.initState();
    if (widget.animate) {
      _typingTimer = Timer.periodic(_typingInterval, _revealNextCharacter);
      _completionTimer = Timer(_splashDuration, () {
        if (!mounted) return;
        widget.onAnimationComplete?.call();
      });
    } else {
      _visibleCharacters = _brandName.length;
      _showSubtitle = true;
    }
  }

  void _revealNextCharacter(Timer timer) {
    if (!mounted) {
      timer.cancel();
      return;
    }
    setState(() {
      _visibleCharacters++;
      if (_visibleCharacters == _brandName.length) {
        _showSubtitle = true;
        timer.cancel();
        _typingTimer = null;
      }
    });
  }

  @override
  void dispose() {
    _typingTimer?.cancel();
    _completionTimer?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final visibleName = _brandName.substring(0, _visibleCharacters);
    final taskEnd = visibleName.length < 4 ? visibleName.length : 4;
    final heading = Theme.of(context).textTheme.headlineMedium;
    return Scaffold(
      backgroundColor: AppColors.brandPaper,
      body: SafeArea(
        child: Center(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              const BrandArtwork.icon(height: 124),
              const SizedBox(height: AppSpace.xl),
              Text.rich(
                TextSpan(
                  children: [
                    TextSpan(
                      text: visibleName.substring(0, taskEnd),
                      style: const TextStyle(
                        color: AppColors.navy,
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                    TextSpan(
                      text: visibleName.substring(taskEnd),
                      style: const TextStyle(
                        color: AppColors.blue,
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                  ],
                ),
                style: heading,
              ),
              const SizedBox(height: AppSpace.sm),
              AnimatedOpacity(
                opacity: _showSubtitle ? 1 : 0,
                duration: _subtitleFadeDuration,
                child: Text(
                  'APRENDER  •  ENTREGAR  •  AVANZAR',
                  style: Theme.of(context).textTheme.labelSmall?.copyWith(
                    color: AppColors.muted,
                    fontWeight: FontWeight.w600,
                    letterSpacing: 0.6,
                  ),
                ),
              ),
              const SizedBox(height: AppSpace.xl),
              Text(
                widget.message,
                style: Theme.of(context).textTheme.bodyMedium,
              ),
              const SizedBox(height: AppSpace.lg),
              const SizedBox(width: 120, child: LinearProgressIndicator()),
            ],
          ),
        ),
      ),
    );
  }
}

class _StatusPanel extends StatelessWidget {
  const _StatusPanel({required this.message, this.retry});

  final String message;
  final VoidCallback? retry;

  @override
  Widget build(BuildContext context) => Center(
    child: Padding(
      padding: const EdgeInsets.all(AppSpace.xl),
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 460),
        child: FeedbackPanel(
          message,
          error: true,
          icon: Icons.error_outline,
          action: retry == null
              ? null
              : TextButton(onPressed: retry, child: const Text('Reintentar')),
        ),
      ),
    ),
  );
}
