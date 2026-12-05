import 'dart:async';

import 'package:firebase_messaging/firebase_messaging.dart';
import 'package:material_ui/material_ui.dart';

import 'academic_api.dart';
import 'academic_widgets.dart';
import 'map_page.dart';
import 'design_system/app_theme.dart';
import 'design_system/components.dart';
import 'design_system/brand_artwork.dart';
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
    this.displayName,
    super.key,
  });
  final AccessProfile profile;
  final AcademicApi api;
  final Future<void> Function() onLogout;
  final String? email;
  final String? displayName;

  @override
  State<RoleShell> createState() => _RoleShellState();
}

enum _Destination {
  home,
  tasks,
  courses,
  attendance,
  schedule,
  notices,
  justifications,
  people,
  academics,
  more,
}

typedef _Tab = (_Destination, String, IconData, Widget Function());

class _RoleShellState extends State<RoleShell> {
  late final _push = PushSession(
    widget.api,
    widget.profile.uid,
    widget.profile.role.apiName,
  );
  StreamSubscription<RemoteMessage>? _foregroundMessages;
  StreamSubscription<RemoteMessage>? _openedMessages;
  _Destination _destination = _Destination.home;
  final _pageKey = GlobalKey();
  final _visited = {_Destination.home};
  final _revisions = <_Destination, int>{};
  bool _leaving = false;

  String get _welcomeName {
    final fullName = widget.profile.fullName.trim();
    if (fullName.isNotEmpty) return fullName;

    final emailName = widget.email?.trim().split('@').first.trim() ?? '';
    if (emailName.isNotEmpty) return emailName;

    return widget.profile.role.label;
  }

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          behavior: SnackBarBehavior.floating,
          backgroundColor: AppColors.navy,
          margin: const EdgeInsets.all(AppSpace.lg),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(AppRadius.control),
          ),
          content: Row(
            children: [
              const Icon(Icons.check_circle_outline, color: Colors.white),
              const SizedBox(width: AppSpace.sm),
              Expanded(
                child: Text(
                  'Bienvenido: $_welcomeName',
                  style: const TextStyle(
                    color: Colors.white,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
            ],
          ),
        ),
      );
    });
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
        _Destination.tasks,
      AppRole.tutor when kind == 'GUARDIAN_NOTICE' || kind == 'INCIDENT' =>
        _Destination.notices,
      _ => _Destination.home,
    };
    if (Navigator.of(context).canPop()) {
      Navigator.of(context).popUntil((route) => route.isFirst);
    }
    setState(() {
      _destination = destination;
      _visited.add(destination);
      _revisions.update(destination, (value) => value + 1, ifAbsent: () => 1);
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
            _Destination.home,
            'Inicio',
            Icons.home_outlined,
            () => StudentHome(
              api,
              widget.profile,
              displayName: widget.displayName,
            ),
          ),
          (
            _Destination.tasks,
            'Tareas',
            Icons.assignment_outlined,
            () => StudentTasks(api, widget.profile),
          ),
          (
            _Destination.courses,
            'Cursos',
            Icons.folder_outlined,
            () => StudentMaterial(api, widget.profile),
          ),
        ],
        AppRole.teacher => <_Tab>[
          (
            _Destination.home,
            'Inicio',
            Icons.home_outlined,
            () => TeacherHome(
              api,
              widget.profile,
              displayName: widget.displayName,
            ),
          ),
          (
            _Destination.courses,
            'Cursos',
            Icons.menu_book_outlined,
            () => TeacherCourses(api, widget.profile),
          ),
          (
            _Destination.attendance,
            'Asistencia',
            Icons.fact_check_outlined,
            () => TeacherAttendance(api, widget.profile),
          ),
          (
            _Destination.schedule,
            'Horario',
            Icons.calendar_today_outlined,
            () => OfficialSchedule(api, widget.profile),
          ),
        ],
        AppRole.tutor => <_Tab>[
          (
            _Destination.home,
            'Inicio',
            Icons.dashboard_outlined,
            () => TutorDashboard(api),
          ),
          (
            _Destination.notices,
            'Avisos',
            Icons.notifications_outlined,
            () => TutorNotices(api),
          ),
          (
            _Destination.justifications,
            'Solicitudes',
            Icons.description_outlined,
            () => TutorJustifications(api),
          ),
        ],
        AppRole.admin => <_Tab>[
          (
            _Destination.home,
            'Inicio',
            Icons.dashboard_outlined,
            () => AdminDashboard(api, adminUid: widget.profile.uid),
          ),
          (
            _Destination.people,
            'Usuarios',
            Icons.manage_accounts_outlined,
            () => AdminUsers(api, adminUid: widget.profile.uid),
          ),
          (
            _Destination.academics,
            'Académico',
            Icons.school_outlined,
            () => AdminAcademic(api),
          ),
        ],
      },
      (_Destination.more, 'Más', Icons.more_horiz, _more),
    ];
  }

  void _select(_Destination destination) {
    setState(() {
      _destination = destination;
      _visited.add(destination);
    });
  }

  Widget _more() => PageBody([
    const SectionHeading('Cuenta y servicios'),
    ActionRow('Mi perfil', icon: Icons.person_outline, onTap: _openProfile),
    ActionRow('Mapa institucional', icon: Icons.map_outlined, onTap: _openMap),
  ]);

  void _openProfile() {
    final navigator = Navigator.of(context);
    openScreen(
      context,
      'Mi perfil',
      _ProfilePage(
        email: widget.email,
        displayName: widget.displayName,
        role: widget.profile.role,
        enableNotifications: _push.enable,
        logout: () async {
          await _signOut();
          if (navigator.mounted) navigator.popUntil((route) => route.isFirst);
        },
      ),
    );
  }

  void _openMap() =>
      openScreen(context, 'Mapa institucional', MapPage(widget.profile.uid));

  @override
  Widget build(BuildContext context) {
    final tabs = _tabs();
    final index = tabs.indexWhere((tab) => tab.$1 == _destination);
    final wide = MediaQuery.sizeOf(context).width >= 720;
    final page = IndexedStack(
      key: _pageKey,
      index: index,
      children: [
        for (final tab in tabs)
          TickerMode(
            key: ValueKey(tab.$1),
            enabled: tab.$1 == _destination,
            child: _visited.contains(tab.$1)
                ? KeyedSubtree(
                    key: ValueKey((tab.$1, _revisions[tab.$1])),
                    child: tab.$4(),
                  )
                : const SizedBox.shrink(),
          ),
      ],
    );
    return PopScope(
      canPop: _destination == _Destination.home,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop) _select(_Destination.home);
      },
      child: Scaffold(
        appBar: AppBar(
          title: Row(
            children: [
              const BrandMark(),
              const SizedBox(width: AppSpace.md),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      tabs[index].$2,
                      style: Theme.of(context).textTheme.titleMedium,
                    ),
                    Text(
                      widget.profile.role.label,
                      style: Theme.of(context).textTheme.bodySmall,
                    ),
                  ],
                ),
              ),
            ],
          ),
          actions: [
            IconButton(
              tooltip: 'Mi perfil y notificaciones',
              onPressed: _leaving ? null : _openProfile,
              icon: const Icon(Icons.account_circle_outlined),
            ),
            const SizedBox(width: AppSpace.sm),
          ],
        ),
        body: SafeArea(
          top: false,
          child: wide
              ? Row(
                  children: [
                    NavigationRail(
                      selectedIndex: index,
                      labelType: NavigationRailLabelType.all,
                      onDestinationSelected: (value) => _select(tabs[value].$1),
                      destinations: [
                        for (final tab in tabs)
                          NavigationRailDestination(
                            icon: Icon(tab.$3),
                            label: Text(tab.$2),
                          ),
                      ],
                    ),
                    const VerticalDivider(width: 1),
                    Expanded(child: page),
                  ],
                )
              : page,
        ),
        bottomNavigationBar: wide
            ? null
            : NavigationBar(
                selectedIndex: index,
                labelBehavior:
                    NavigationDestinationLabelBehavior.onlyShowSelected,
                onDestinationSelected: (value) => _select(tabs[value].$1),
                destinations: [
                  for (final tab in tabs)
                    NavigationDestination(
                      icon: Icon(tab.$3),
                      label: tab.$2,
                      tooltip: tab.$2,
                    ),
                ],
              ),
      ),
    );
  }
}

class _ProfilePage extends StatefulWidget {
  const _ProfilePage({
    required this.email,
    required this.displayName,
    required this.role,
    required this.enableNotifications,
    required this.logout,
  });
  final String? email;
  final String? displayName;
  final AppRole role;
  final Future<bool> Function() enableNotifications;
  final Future<void> Function() logout;

  @override
  State<_ProfilePage> createState() => _ProfilePageState();
}

class _ProfilePageState extends State<_ProfilePage> {
  bool _working = false;

  Future<void> _enable() async {
    setState(() => _working = true);
    final enabled = await widget.enableNotifications();
    if (!mounted) return;
    setState(() => _working = false);
    feedback(
      context,
      enabled
          ? 'Notificaciones activadas.'
          : 'Revisa los permisos de notificaciones en Ajustes.',
    );
  }

  Future<void> _logout() async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Cerrar sesión'),
        content: const Text(
          'Se borrarán las consultas guardadas en este dispositivo.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Cancelar'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text('Cerrar sesión'),
          ),
        ],
      ),
    );
    if (confirmed != true || !mounted) return;
    setState(() => _working = true);
    try {
      await widget.logout();
    } finally {
      if (mounted) setState(() => _working = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final email = widget.email;
    final name = widget.displayName?.trim() ?? '';
    final identity = name.isEmpty ? (email ?? '') : name;
    return PageBody([
      WorkspaceHeader(
        widget.role.label,
        subtitle: email,
        icon: Icons.account_circle_outlined,
      ),
      if (identity.isNotEmpty)
        ListTile(
          leading: CircleAvatar(
            child: Text(
              String.fromCharCode(identity.runes.first).toUpperCase(),
            ),
          ),
          title: Text(name.isEmpty ? identity : name),
          subtitle: name.isNotEmpty && email != null ? Text(email) : null,
        ),
      const SectionHeading('Notificaciones'),
      OutlinedButton.icon(
        onPressed: _working ? null : _enable,
        icon: const Icon(Icons.notifications_outlined),
        label: const Text('Activar notificaciones'),
      ),
      const SectionHeading('Sesión y aplicación'),
      ActionRow(
        'Acerca de TaskLink',
        icon: Icons.info_outline,
        onTap: () => openScreen(
          context,
          'Acerca de TaskLink',
          const ColoredBox(
            color: AppColors.brandPaper,
            child: PageBody([
              Center(child: BrandArtwork.vertical(height: 280)),
              Center(
                child: Text(
                  BrandAssets.institution,
                  textAlign: TextAlign.center,
                ),
              ),
            ]),
          ),
        ),
      ),
      if (_working) const LinearProgressIndicator(),
      TextButton.icon(
        style: TextButton.styleFrom(foregroundColor: AppColors.red),
        onPressed: _working ? null : _logout,
        icon: const Icon(Icons.logout),
        label: const Text('Cerrar sesión'),
      ),
    ]);
  }
}
