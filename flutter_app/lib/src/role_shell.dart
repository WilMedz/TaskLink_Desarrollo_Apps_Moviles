import 'dart:async';

import 'package:firebase_messaging/firebase_messaging.dart';
import 'package:material_ui/material_ui.dart';

import 'academic_api.dart';
import 'academic_widgets.dart';
import 'map_page.dart';
import 'models.dart';
import 'push_session.dart';
import 'roles/admin_pages.dart';
import 'roles/student_pages.dart';
import 'roles/teacher_pages.dart';
import 'roles/tutor_pages.dart';

class RoleShell extends StatefulWidget {
  const RoleShell({
    required this.profile,
    required this.api,
    required this.onLogout,
    this.email,
    super.key,
  });
  final AccessProfile profile;
  final AcademicApi api;
  final Future<void> Function() onLogout;
  final String? email;

  @override
  State<RoleShell> createState() => _RoleShellState();
}

typedef _Tab = (String, IconData, Widget Function());

class _RoleShellState extends State<RoleShell> {
  late final _push = PushSession(
    widget.api,
    widget.profile.uid,
    widget.profile.role.apiName,
  );
  StreamSubscription<RemoteMessage>? _foregroundMessages;
  StreamSubscription<RemoteMessage>? _openedMessages;
  int _tab = 0;
  int _revision = 0;
  bool _leaving = false;

  @override
  void initState() {
    super.initState();
    _foregroundMessages = FirebaseMessaging.onMessage.listen((message) {
      if (!mounted || !_push.belongsToSession(message)) return;
      final notification = message.notification;
      if (notification == null) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            notification.body ??
                notification.title ??
                'Nuevo aviso de TaskLink',
          ),
          action: SnackBarAction(label: 'Ver', onPressed: () => _open(message)),
        ),
      );
    });
    _openedMessages = FirebaseMessaging.onMessageOpenedApp.listen(_open);
    unawaited(_configurePush());
  }

  Future<void> _configurePush() async {
    try {
      final initial = await FirebaseMessaging.instance.getInitialMessage();
      if (initial != null) _open(initial);
    } on Exception {
      // The session remains usable when messaging is unavailable.
    }
    await _push.enable();
  }

  void _open(RemoteMessage message) {
    if (!mounted || !_push.belongsToSession(message)) return;
    final kind = message.data['kind'];
    final destination = switch (widget.profile.role) {
      AppRole.student when kind == 'TASK_PUBLISHED' || kind == 'TASK_GRADED' =>
        1,
      AppRole.tutor when kind == 'GUARDIAN_NOTICE' => 1,
      _ => 0,
    };
    if (Navigator.of(context).canPop()) {
      Navigator.of(context).popUntil((route) => route.isFirst);
    }
    setState(() {
      _tab = destination;
      _revision++;
    });
  }

  Future<void> _signOut() async {
    if (_leaving) return;
    setState(() => _leaving = true);
    try {
      await _push.close(unlink: true);
      await widget.onLogout();
    } finally {
      if (mounted) setState(() => _leaving = false);
    }
  }

  @override
  void dispose() {
    unawaited(_foregroundMessages?.cancel());
    unawaited(_openedMessages?.cancel());
    unawaited(_push.close());
    super.dispose();
  }

  List<_Tab> _tabs() {
    final api = widget.api;
    return [
      ...switch (widget.profile.role) {
        AppRole.student => <_Tab>[
          (
            'Inicio',
            Icons.home_outlined,
            () => StudentHome(api, widget.profile),
          ),
          (
            'Tareas',
            Icons.assignment_outlined,
            () => StudentTasks(api, widget.profile),
          ),
          (
            'Cursos y Material',
            Icons.folder_outlined,
            () => StudentMaterial(api, widget.profile),
          ),
        ],
        AppRole.teacher => <_Tab>[
          (
            'Inicio',
            Icons.home_outlined,
            () => TeacherHome(api, widget.profile),
          ),
          (
            'Mis Cursos',
            Icons.menu_book_outlined,
            () => TeacherCourses(api, widget.profile),
          ),
          (
            'Asistencia',
            Icons.fact_check_outlined,
            () => TeacherAttendance(api, widget.profile),
          ),
          (
            'Horario',
            Icons.calendar_today_outlined,
            () => OfficialSchedule(api, widget.profile),
          ),
        ],
        AppRole.tutor => <_Tab>[
          ('Dashboard', Icons.dashboard_outlined, () => TutorDashboard(api)),
          ('Avisos', Icons.notifications_outlined, () => TutorNotices(api)),
          (
            'Justificaciones',
            Icons.description_outlined,
            () => TutorJustifications(api),
          ),
        ],
        AppRole.admin => <_Tab>[
          ('Dashboard', Icons.dashboard_outlined, () => AdminDashboard(api)),
          ('Usuarios', Icons.manage_accounts_outlined, () => AdminUsers(api)),
          ('Académico', Icons.school_outlined, () => AdminAcademic(api)),
        ],
      },
      ('Mapa', Icons.map_outlined, () => MapPage(widget.profile.uid)),
      ('Perfil', Icons.person_outline, _profile),
    ];
  }

  Widget _profile() => PageBody([
    RecordCard(widget.profile.role.label, lines: [widget.email ?? '']),
    OutlinedButton.icon(
      onPressed: _leaving
          ? null
          : () async {
              final enabled = await _push.enable();
              if (mounted) {
                feedback(
                  context,
                  enabled ? 'Notificaciones activadas.' : 'No se pudieron activar las notificaciones. Revisa los permisos.',
                );
              }
            },
      icon: const Icon(Icons.notifications_outlined),
      label: const Text('Activar notificaciones'),
    ),
    TextButton.icon(
      onPressed: _leaving ? null : _signOut,
      icon: const Icon(Icons.logout),
      label: const Text('Cerrar sesión'),
    ),
  ]);

  @override
  Widget build(BuildContext context) {
    final tabs = _tabs();
    return Scaffold(
      appBar: AppBar(
        title: Text(tabs[_tab].$1),
        actions: [
          IconButton(
            tooltip: 'Cerrar sesión',
            onPressed: _leaving ? null : _signOut,
            icon: const Icon(Icons.logout),
          ),
        ],
      ),
      body: SafeArea(
        child: KeyedSubtree(
          key: ValueKey((_tab, _revision)),
          child: tabs[_tab].$3(),
        ),
      ),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _tab,
        height: 86,
        labelBehavior: NavigationDestinationLabelBehavior.alwaysShow,
        labelTextStyle: const WidgetStatePropertyAll(
          TextStyle(fontSize: 11, fontWeight: FontWeight.w600),
        ),
        onDestinationSelected: (value) => setState(() => _tab = value),
        destinations: [
          for (final tab in tabs)
            NavigationDestination(icon: Icon(tab.$2), label: tab.$1),
        ],
      ),
    );
  }
}
