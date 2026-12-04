import 'package:firebase_auth/firebase_auth.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:flutter/foundation.dart';
import 'package:material_ui/material_ui.dart';
import 'package:http/http.dart' as http;

import 'firebase_options.dart';
import 'src/auth_session.dart';
import 'src/models.dart';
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
    home: FutureBuilder<TaskLinkApi>(
      future: _startup,
      builder: (context, snapshot) {
        final api = snapshot.data;
        if (api != null) {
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
              message: error is FormatException ? error.message : 'Firebase no pudo iniciar. Revisa la configuración de TaskLink.',
            ),
          );
        }
        return const Scaffold(body: Center(child: CircularProgressIndicator()));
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
    return Scaffold(
      appBar: AppBar(
        title: Text(
          session.profile.role == AppRole.student
              ? 'Tareas de mi sección'
              : session.profile.role.label,
        ),
        actions: [
          IconButton(
            tooltip: 'Cerrar sesión',
            onPressed: _working ? null : _signOut,
            icon: const Icon(Icons.logout),
          ),
        ],
      ),
      body: session.profile.role == AppRole.student
          ? _StudentTasks(
              key: ValueKey(session.profile.uid),
              load: () => widget.api.loadStudentTasks(session.token),
              onSessionExpired: (message) => _signOut(message: message),
            )
          : const _StatusPanel(
              message:
                  'Acceso verificado. El módulo de este rol está pendiente.',
            ),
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

class _StudentTasks extends StatefulWidget {
  const _StudentTasks({
    required this.load,
    required this.onSessionExpired,
    super.key,
  });

  final Future<List<StudentTask>> Function() load;
  final Future<void> Function(String) onSessionExpired;

  @override
  State<_StudentTasks> createState() => _StudentTasksState();
}

class _StudentTasksState extends State<_StudentTasks> {
  late Future<List<StudentTask>> _tasks = widget.load();

  Future<void> _refresh() async {
    final next = widget.load();
    setState(() => _tasks = next);
    try {
      await next;
    } on Exception {
      // FutureBuilder renders the error from the same request.
    }
  }

  @override
  Widget build(BuildContext context) => FutureBuilder<List<StudentTask>>(
    future: _tasks,
    builder: (context, snapshot) {
      if (snapshot.connectionState != ConnectionState.done) {
        return const Center(child: CircularProgressIndicator());
      }
      final error = snapshot.error;
      if (error != null) {
        final expired = error is TaskLinkException && error.statusCode == 401;
        return _StatusPanel(
          message: authError(error),
          actionLabel: expired ? 'Volver a iniciar sesión' : 'Reintentar',
          onAction: expired
              ? () => widget.onSessionExpired(authError(error))
              : _refresh,
        );
      }
      final tasks = snapshot.data!;
      return RefreshIndicator(
        onRefresh: _refresh,
        child: ListView.builder(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 24),
          itemCount: tasks.isEmpty ? 1 : tasks.length,
          itemBuilder: (context, index) => tasks.isEmpty
              ? const Padding(
                  padding: EdgeInsets.all(16),
                  child: Text('Todavía no tienes tareas publicadas.'),
                )
              : _TaskCard(task: tasks[index]),
        ),
      );
    },
  );
}

class _TaskCard extends StatelessWidget {
  const _TaskCard({required this.task});

  final StudentTask task;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final state = task.stateOn(DateTime.now());
    final day = task.dueDate.day.toString().padLeft(2, '0');
    final month = task.dueDate.month.toString().padLeft(2, '0');
    final date = '$day/$month/${task.dueDate.year}';
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(task.title, style: theme.textTheme.titleMedium),
            const SizedBox(height: 4),
            Text(task.courseName),
            Text('Entrega · $date'),
            if (task.description.isNotEmpty) ...[
              const SizedBox(height: 6),
              Text(task.description),
            ],
            const SizedBox(height: 8),
            Text(
              state.label,
              style: theme.textTheme.labelLarge?.copyWith(
                color: state == TaskState.overdue
                    ? theme.colorScheme.error
                    : theme.colorScheme.primary,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _StatusPanel extends StatelessWidget {
  const _StatusPanel({required this.message, this.actionLabel, this.onAction});

  final String message;
  final String? actionLabel;
  final VoidCallback? onAction;

  @override
  Widget build(BuildContext context) => Center(
    child: Padding(
      padding: const EdgeInsets.all(24),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Text(message, textAlign: TextAlign.center),
          if (onAction != null) ...[
            const SizedBox(height: 12),
            FilledButton(onPressed: onAction, child: Text(actionLabel!)),
          ],
        ],
      ),
    ),
  );
}
