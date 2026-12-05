import 'package:material_ui/material_ui.dart';

import '../auth_session.dart';
import '../academic_api.dart';
import '../academic_widgets.dart';
import '../design_system/components.dart';
import '../models.dart';
import '../tasklink_api.dart';
import 'student_pages.dart';

class AdminDashboard extends StatelessWidget {
  const AdminDashboard(this.api, {required this.adminUid, super.key});
  final AcademicApi api;
  final String adminUid;
  @override
  Widget build(
    BuildContext context,
  ) => DataPanel(() => api.get('admin/dashboard'), (context, data, reload) {
    final accounts = object(data['cuentasActivasPorRol']);
    return PageBody([
      const WorkspaceHeader(
        'Administración',
        subtitle: 'Institución Educativa Rey Josías',
        icon: Icons.admin_panel_settings_outlined,
      ),
      const SectionHeading('Cuentas activas'),
      MetricGrid([
        for (final role in AppRole.values)
          (role.label, label(accounts, role.apiName), Icons.people_outline),
      ]),
      const SectionHeading('Organización académica'),
      MetricGrid([
        ('Cursos', label(data, 'cursos'), Icons.menu_book_outlined),
        ('Secciones', label(data, 'secciones'), Icons.groups_outlined),
        (
          'Asignaciones',
          label(data, 'asignaciones'),
          Icons.assignment_ind_outlined,
        ),
        ('Matrículas', label(data, 'matriculas'), Icons.how_to_reg_outlined),
      ]),
      const SectionHeading('Actividad académica'),
      MetricGrid([
        (
          'Tareas publicadas',
          label(data, 'tareasPublicadas'),
          Icons.assignment_outlined,
        ),
        (
          'Entregas registradas',
          label(data, 'entregasRegistradas'),
          Icons.upload_file_outlined,
        ),
        (
          'Entregas calificadas',
          label(data, 'entregasCalificadas'),
          Icons.grading_outlined,
        ),
      ]),
      const SectionHeading('Gestión'),
      ActionRow(
        'Usuarios',
        icon: Icons.people_outline,
        onTap: () => openScreen(
          context,
          'Usuarios',
          AdminUsers(api, adminUid: adminUid),
        ),
      ),
      ActionRow(
        'Gestión académica',
        icon: Icons.school_outlined,
        onTap: () =>
            openScreen(context, 'Gestión académica', AdminAcademic(api)),
      ),
      FilledButton.tonalIcon(
        onPressed: () => openScreen(
          context,
          'Auditoría',
          PagePanel(
            (page) => api.page('admin/audit-logs', page),
            (items, _) => items.map(
              (row) => RecordCard(
                '${label(row, 'action')} · ${label(row, 'entityType')} #${label(row, 'entityId')}',
                lines: [
                  '${label(row, 'actorRole')} · ${label(row, 'actorUid')}',
                  localTimestamp(row['recordedAt']),
                  'Motivo: ${label(row, 'reason')}',
                ],
              ),
            ),
          ),
        ),
        icon: const Icon(Icons.receipt_long),
        label: const Text('Ver auditoría'),
      ),
    ], refresh: reload);
  });
}

final _roles = AppRole.values
    .map<Option>((role) => (role.apiName, role.label))
    .toList();
const _accountStates = [(true, 'Activa'), (false, 'Suspendida')];

class AdminUsers extends StatelessWidget {
  const AdminUsers(this.api, {required this.adminUid, super.key});
  final AcademicApi api;
  final String adminUid;
  @override
  Widget build(
    BuildContext context,
  ) => PagePanel((page) => api.page('admin/accounts', page), (
    accounts,
    reload,
  ) sync* {
    yield FilledButton.icon(
      onPressed: () => editRecord(
        context,
        'Crear cuenta',
        [
          const InputField('email', 'Correo', max: 254),
          const InputField('displayName', 'Nombre completo'),
          const InputField(
            'password',
            'Contraseña inicial (mín. 8 caracteres)',
            secret: true,
            max: 128,
          ),
          InputField('rol', 'Rol', options: _roles),
        ],
        (values, _) {
          final email = values['email'] as String;
          final password = values['password'] as String;
          if (!email.contains('@') || password.length < 8) {
            throw const TaskLinkException(
              'Ingresa un correo válido y una contraseña de al menos 8 caracteres.',
            );
          }
          return api.write('POST', 'admin/accounts', values);
        },
        reload: reload,
        submit: 'Crear cuenta',
      ),
      icon: const Icon(Icons.person_add),
      label: const Text('Crear cuenta'),
    );
    for (final account in accounts) {
      final uid = label(account, 'uid', '');
      final isSelf = uid == adminUid;
      yield RecordCard(
        accountName(account),
        lines: [
          label(account, 'email', ''),
          '${label(account, 'rol')} · ${account['active'] == true ? 'Activa' : 'Suspendida'}',
        ],
        actions: [
          IconButton(
            tooltip: 'Editar usuario',
            onPressed: () => editRecord(
              context,
              'Editar usuario',
              [
                InputField(
                  'displayName',
                  'Nombre completo',
                  initial: account['displayName'],
                ),
                InputField(
                  'rol',
                  'Rol',
                  options: _roles,
                  initial: account['rol'],
                  enabled: !isSelf,
                ),
                InputField(
                  'active',
                  'Estado',
                  options: _accountStates,
                  initial: account['active'],
                  enabled: !isSelf,
                ),
                reasonInput,
              ],
              (values, _) => api.updateAdminAccount(
                uid,
                fullName: values['displayName'] as String,
                role: values['rol'] as String,
                active: values['active'] as bool,
                reason: values['reason'] as String,
              ),
              reload: reload,
            ),
            icon: const Icon(Icons.edit_outlined),
          ),
          if (!isSelf)
            IconButton(
              tooltip: 'Eliminar usuario',
              color: Theme.of(context).colorScheme.error,
              onPressed: () => _deleteAdminAccount(
                context,
                api,
                uid,
                accountName(account),
                reload,
              ),
              icon: const Icon(Icons.delete_outline),
            ),
        ],
      );
    }
  });
}

Future<void> _deleteAdminAccount(
  BuildContext context,
  AcademicApi api,
  String uid,
  String name,
  VoidCallback reload,
) async {
  final reasonController = TextEditingController();
  try {
    final reason = await showDialog<String>(
      context: context,
      builder: (dialogContext) => StatefulBuilder(
        builder: (context, setDialogState) => AlertDialog(
          title: const Text('Eliminar usuario'),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                '¿Eliminar la cuenta de $name? Esta acción no se puede deshacer.',
              ),
              const SizedBox(height: 12),
              TextField(
                controller: reasonController,
                maxLength: 1000,
                decoration: const InputDecoration(labelText: 'Motivo'),
                onChanged: (_) => setDialogState(() {}),
              ),
            ],
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.of(dialogContext).pop(),
              child: const Text('Cancelar'),
            ),
            FilledButton(
              onPressed: reasonController.text.trim().isEmpty
                  ? null
                  : () =>
                        Navigator.of(dialogContext)
                            .pop(reasonController.text.trim()),
              child: const Text('Eliminar'),
            ),
          ],
        ),
      ),
    );
    if (reason == null || !context.mounted) return;
    await runAction(
      context,
      () => api.deleteAdminAccount(uid, reason: reason),
      reload: reload,
      success: 'Usuario eliminado.',
    );
  } finally {
    reasonController.dispose();
  }
}

class AdminAcademic extends StatelessWidget {
  const AdminAcademic(this.api, {super.key});
  final AcademicApi api;
  @override
  Widget build(BuildContext context) => PageBody([
    const WorkspaceHeader('Gestión académica', icon: Icons.school_outlined),
    const SectionHeading('Catálogo académico'),
    _link(context, 'Cursos', Icons.menu_book, _Catalog(api, sections: false)),
    _link(
      context,
      'Periodos, grados y secciones',
      Icons.groups_outlined,
      _Catalog(api, sections: true),
    ),
    const SectionHeading('Organización y matrícula'),
    _link(
      context,
      'Asignaciones y horarios',
      Icons.calendar_month_outlined,
      _Assignments(api),
    ),
    _link(context, 'Matrículas', Icons.school_outlined, _Enrollments(api)),
    _link(
      context,
      'Vínculos Tutor–Alumno',
      Icons.family_restroom,
      _GuardianLinks(api),
    ),
  ]);

  Widget _link(
    BuildContext context,
    String title,
    IconData icon,
    Widget page,
  ) => ActionRow(
    title,
    icon: icon,
    onTap: () => openScreen(context, title, page),
  );
}

String _sectionName(Json row) =>
    '${label(row, 'grade')} ${label(row, 'name')} · ${label(row, 'period')}';

class _Catalog extends StatelessWidget {
  const _Catalog(this.api, {required this.sections});
  final AcademicApi api;
  final bool sections;
  @override
  Widget build(BuildContext context) {
    final path = sections ? 'admin/sections' : 'admin/courses';
    final action = sections ? 'Crear sección' : 'Crear curso';
    return DataPanel(
      () => api.list(path),
      (context, items, reload) => PageBody([
        FilledButton.icon(
          onPressed: () => editRecord(
            context,
            action,
            [
              if (sections) ...[
                InputField(
                  'schoolYear',
                  'Año escolar',
                  number: true,
                  max: 4,
                  initial: DateTime.now().year,
                ),
                const InputField(
                  'period',
                  'Periodo escolar (ej. 2026-1)',
                  max: 32,
                ),
                const InputField('grade', 'Grado', max: 60),
              ],
              InputField('name', sections ? 'Sección' : 'Nombre del curso'),
            ],
            (values, _) => api.write('POST', path, values),
            reload: reload,
            submit: 'Crear',
          ),
          icon: const Icon(Icons.add),
          label: Text(action),
        ),
        if (items.isEmpty) const EmptyPanel(),
        for (final row in items)
          RecordCard(
            sections ? _sectionName(row) : label(row, 'name'),
            actions: sections
                ? const []
                : [
                    IconButton(
                      tooltip: 'Editar curso',
                      onPressed: () => editRecord(
                        context,
                        'Editar curso',
                        [
                          InputField(
                            'name',
                            'Nombre del curso',
                            initial: row['name'],
                          ),
                        ],
                        (values, _) => api.updateAdminCourse(
                          row['id'] as int,
                          name: values['name'] as String,
                        ),
                        reload: reload,
                      ),
                      icon: const Icon(Icons.edit_outlined),
                    ),
                    IconButton(
                      tooltip: 'Eliminar curso',
                      color: Theme.of(context).colorScheme.error,
                      onPressed: () => _deleteCourse(
                        context,
                        api,
                        row['id'] as int,
                        label(row, 'name'),
                        reload,
                      ),
                      icon: const Icon(Icons.delete_outline),
                    ),
                  ],
          ),
      ], refresh: reload),
    );
  }
}

Future<void> _deleteCourse(
  BuildContext context,
  AcademicApi api,
  int courseId,
  String name,
  VoidCallback reload,
) async {
  final confirmed = await showDialog<bool>(
    context: context,
    builder: (context) => AlertDialog(
      title: const Text('Eliminar curso'),
      content: Text(
        '¿Eliminar "$name"? No se puede eliminar un curso vinculado a una asignación docente.',
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(context, false),
          child: const Text('Cancelar'),
        ),
        FilledButton(
          onPressed: () => Navigator.pop(context, true),
          child: const Text('Eliminar'),
        ),
      ],
    ),
  );
  if (confirmed != true) return;
  try {
    await api.deleteAdminCourse(courseId);
    reload();
    if (context.mounted) feedback(context, 'Curso eliminado.');
  } on Exception catch (error) {
    if (context.mounted) feedback(context, authError(error));
  }
}

class _Assignments extends StatelessWidget {
  const _Assignments(this.api);
  final AcademicApi api;
  @override
  Widget build(BuildContext context) => DataPanel(
    () async {
      final assignments = await api.list('admin/teaching-assignments');

      final teachers = await api.accounts(AppRole.teacher);

      final courses = await api.list('admin/courses');

      final sections = await api.list('admin/sections');

      return (assignments, teachers, courses, sections);
    },
    (context, data, reload) => PageBody([
      FilledButton.icon(
        onPressed: data.$2.isEmpty || data.$3.isEmpty || data.$4.isEmpty
            ? null
            : () => editRecord(
                context,
                'Asignar docente',
                [
                  InputField(
                    'teacherUid',
                    'Docente',
                    options: accountOptions(data.$2),
                  ),
                  InputField(
                    'courseId',
                    'Curso',
                    options: data.$3
                        .map(
                          (course) =>
                              option(course, 'id', label(course, 'name')),
                        )
                        .toList(),
                  ),
                  InputField(
                    'sectionId',
                    'Sección y periodo',
                    options: data.$4
                        .map(
                          (section) =>
                              option(section, 'id', _sectionName(section)),
                        )
                        .toList(),
                  ),
                ],
                (values, _) =>
                    api.write('POST', 'admin/teaching-assignments', values),
                reload: reload,
              ),
        icon: const Icon(Icons.add),
        label: const Text('Crear asignación'),
      ),
      if (data.$2.isEmpty || data.$3.isEmpty || data.$4.isEmpty)
        const EmptyPanel(
          'Registra un docente activo, un curso y una sección para crear una asignación.',
        ),
      for (final assignment in data.$1)
        RecordCard(
          assignmentName(assignment),
          lines: [
            label(assignment, 'teacherName'),
            'Periodo: ${label(assignment, 'period')}',
          ],
          actions: [
            TextButton(
              onPressed: () => openScreen(
                context,
                'Horario · ${label(assignment, 'courseName')}',
                _Schedule(api, assignment['assignmentId'] as int),
              ),
              child: const Text('Gestionar horario'),
            ),
          ],
        ),
    ], refresh: reload),
  );
}

class _Schedule extends StatelessWidget {
  const _Schedule(this.api, this.assignmentId);
  final AcademicApi api;
  final int assignmentId;
  String get path => 'admin/teaching-assignments/$assignmentId/schedule';

  @override
  Widget build(BuildContext context) => DataPanel(
    () => api.list(path),
    (context, slots, reload) => PageBody([
      FilledButton.icon(
        onPressed: () => _edit(context, null, reload),
        icon: const Icon(Icons.add),
        label: const Text('Agregar bloque'),
      ),
      if (slots.isEmpty)
        const EmptyPanel('Esta asignación todavía no tiene horario.'),
      for (final row in slots)
        scheduleCard(
          row,
          actions: [
            TextButton(
              onPressed: () => _edit(context, row, reload),
              child: const Text('Editar'),
            ),
            TextButton(
              onPressed: () => editRecord(
                context,
                'Eliminar bloque de horario',
                [],
                (_, _) => api.write('DELETE', '$path/${row['id']}'),
                reload: reload,
                submit: 'Eliminar',
              ),
              child: const Text('Eliminar'),
            ),
          ],
        ),
    ], refresh: reload),
  );

  void _edit(BuildContext context, Json? row, VoidCallback reload) {
    final start = label(row ?? {}, 'startTime', '08:00');
    final end = label(row ?? {}, 'endTime', '09:00');
    editRecord(
      context,
      row == null ? 'Agregar bloque' : 'Editar bloque',
      [
        InputField(
          'dayOfWeek',
          'Día',
          options: weekdays,
          initial: row?['dayOfWeek'],
        ),
        InputField(
          'startTime',
          'Hora de inicio · HH:MM',
          time: true,
          initial: start.substring(0, 5),
          max: 5,
        ),
        InputField(
          'endTime',
          'Hora de término · HH:MM',
          time: true,
          initial: end.substring(0, 5),
          max: 5,
        ),
        InputField('room', 'Aula', initial: row?['room'], max: 80),
      ],
      (values, _) {
        final pattern = RegExp(r'^(?:[01]\d|2[0-3]):[0-5]\d$');
        final from = values['startTime'] as String;
        final until = values['endTime'] as String;
        if (!pattern.hasMatch(from) ||
            !pattern.hasMatch(until) ||
            from.compareTo(until) >= 0) {
          throw const TaskLinkException(
            'Usa horas HH:MM y una hora de término posterior al inicio.',
          );
        }
        return row == null
            ? api.write('POST', path, values)
            : api.write('PUT', '$path/${row['id']}', values);
      },
      reload: reload,
    );
  }
}

class _Enrollments extends StatelessWidget {
  const _Enrollments(this.api);
  final AcademicApi api;
  static const _path = 'admin/student-enrollments';
  @override
  Widget build(BuildContext context) => DataPanel(
    () => (api.accounts(AppRole.student), api.list('admin/sections')).wait,
    (context, data, _) {
      final students = {
        for (final row in data.$1) row['uid']: accountName(row),
      };
      final sections = {
        for (final row in data.$2) row['id']: _sectionName(row),
      };
      return PagePanel((p) => api.page(_path, p), (items, reload) sync* {
        yield FilledButton(
          onPressed: data.$1.isEmpty || data.$2.isEmpty
              ? null
              : () => editRecord(
                  context,
                  'Matricular estudiante',
                  [
                    InputField(
                      'studentUid',
                      'Estudiante',
                      options: accountOptions(data.$1),
                    ),
                    InputField(
                      'sectionId',
                      'Sección y periodo',
                      options: data.$2
                          .map((r) => option(r, 'id', _sectionName(r)))
                          .toList(),
                    ),
                  ],
                  (values, _) => api.write('POST', _path, values),
                  reload: reload,
                  submit: 'Matricular',
                ),
          child: const Text('Matricular estudiante'),
        );
        if (data.$1.isEmpty || data.$2.isEmpty) {
          yield const EmptyPanel(
            'Registra un estudiante activo y una sección para matricular.',
          );
        }
        for (final row in items) {
          yield RecordCard(
            students[row['studentUid']] ?? label(row, 'studentUid'),
            lines: [
              sections[row['sectionId']] ??
                  'Sección ${label(row, 'sectionId')}',
            ],
          );
        }
      });
    },
  );
}

class _GuardianLinks extends StatelessWidget {
  const _GuardianLinks(this.api);
  final AcademicApi api;
  static const _path = 'admin/guardian-links';

  @override
  Widget build(BuildContext context) => DataPanel(
    () => (api.accounts(AppRole.tutor), api.accounts(AppRole.student)).wait,
    (context, data, _) {
      final names = {
        for (final row in [...data.$1, ...data.$2])
          row['uid']: accountName(row),
      };
      return PagePanel((page) => api.page(_path, page), (items, reload) sync* {
        yield FilledButton(
          onPressed: data.$1.isEmpty || data.$2.isEmpty
              ? null
              : () => editRecord(
                  context,
                  'Vincular tutor y estudiante',
                  [
                    InputField(
                      'guardianUid',
                      'Tutor',
                      options: accountOptions(data.$1),
                    ),
                    InputField(
                      'studentUid',
                      'Estudiante',
                      options: accountOptions(data.$2),
                    ),
                  ],
                  (values, _) => api.write('POST', _path, values),
                  reload: reload,
                  submit: 'Vincular',
                ),
          child: const Text('Vincular Tutor–Alumno'),
        );
        if (data.$1.isEmpty || data.$2.isEmpty) {
          yield const EmptyPanel(
            'Activa una cuenta de tutor y una de estudiante para crear un vínculo.',
          );
        }
        for (final row in items) {
          yield RecordCard(
            names[row['studentUid']] ?? label(row, 'studentUid'),
            lines: [
              'Tutor: ${names[row['guardianUid']] ?? label(row, 'guardianUid')}',
            ],
            actions: [
              TextButton(
                onPressed: () => editRecord(
                  context,
                  'Desvincular tutor',
                  [],
                  (_, _) => api.write('DELETE', '$_path/${row['id']}'),
                  reload: reload,
                  submit: 'Desvincular',
                ),
                child: const Text('Desvincular'),
              ),
            ],
          );
        }
      });
    },
  );
}
