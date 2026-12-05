import 'package:material_ui/material_ui.dart';

import '../academic_api.dart';
import '../academic_widgets.dart';
import '../design_system/app_theme.dart';
import '../design_system/components.dart';
import '../models.dart';
import '../local/academic_repository.dart';

class StudentHome extends StatelessWidget {
  const StudentHome(this.api, this.profile, {this.displayName, super.key});

  final AcademicApi api;
  final AccessProfile profile;
  final String? displayName;

  Future<
    ({
      List<StudentTask> tasks,
      LocalAcademicResult schedule,
      List<Json> notices,
      bool partial,
    })
  >
  _load() async {
    final repository = AcademicRepository(api: api, profile: profile);

    final schedule = await repository.loadSchedule();

    // El horario almacenado puede consultarse sin servidor.
    if (schedule.fromCache) {
      return (
        tasks: <StudentTask>[],
        schedule: schedule,
        notices: <Json>[],
        partial: true,
      );
    }

    final data = await (api.studentTasks(), api.list('notices')).wait;

    return (
      tasks: data.$1,
      schedule: schedule,
      notices: data.$2
          .where(
            (row) =>
                const {'TASK_PUBLISHED', 'TASK_GRADED'}.contains(row['kind']),
          )
          .toList(),
      partial: false,
    );
  }

  @override
  Widget build(BuildContext context) => DataPanel(_load, (
    context,
    data,
    reload,
  ) {
    final today = DateTime.now();

    final updates = data.tasks.where(
      (task) => task.submissionStatus == null || task.graded,
    );

    return PageBody([
      WorkspaceHeader(
        (displayName?.trim().isNotEmpty ?? false)
            ? 'Hola, $displayName'
            : 'Tu jornada académica',
        subtitle: 'Institución Educativa Rey Josías',
        icon: Icons.school_outlined,
      ),
      CacheStatusCard(data.schedule),
      if (!data.partial)
        MetricGrid([
          (
            'Tareas sin entregar',
            '${data.tasks.where((task) => task.submissionStatus == null && !task.graded).length}',
            Icons.pending_actions_outlined,
          ),
          (
            'Tareas calificadas',
            '${data.tasks.where((task) => task.graded).length}',
            Icons.grading_outlined,
          ),
        ]),
      ActionRow(
        'Cursos y materiales',
        icon: Icons.folder_outlined,
        onTap: () => openScreen(
          context,
          'Cursos y materiales',
          StudentMaterial(api, profile),
        ),
      ),

      if (!data.partial) ...[
        FilledButton.tonalIcon(
          onPressed: () =>
              openScreen(context, 'Notas y Tardanzas', StudentRecord(api)),
          icon: const Icon(Icons.school_outlined),
          label: const Text('Notas y Tardanzas'),
        ),

        const SectionHeading('Tareas pendientes y calificadas'),

        if (updates.isEmpty)
          const EmptyPanel('No hay tareas pendientes o calificadas.'),

        for (final task in updates) _taskCard(task, today),
      ],

      SectionHeading(
        'Horario oficial',
        trailing: TextButton(
          onPressed: () => openScreen(
            context,
            'Horario oficial',
            OfficialSchedule(api, profile),
          ),
          child: const Text('Ver semana'),
        ),
      ),

      if (data.schedule.items.isEmpty)
        const EmptyPanel('Todavía no tienes clases programadas.'),

      ...scheduleBlocks(data.schedule.items, today: today),

      if (!data.partial) ...[
        const SectionHeading('Avisos'),

        if (data.notices.isEmpty) const EmptyPanel('Aún no tienes avisos.'),

        for (final notice in data.notices)
          RecordCard(
            label(notice, 'title'),
            lines: [
              label(notice, 'message'),
              localTimestamp(notice['createdAt']),
            ],
          ),
      ],

      if (data.partial)
        const EmptyPanel(
          'Las notas y avisos requieren conexión. Abre Tareas para consultar las actividades guardadas.',
        ),
    ], refresh: reload);
  });
}

class StudentTasks extends StatefulWidget {
  const StudentTasks(this.api, this.profile, {super.key});
  final AcademicApi api;
  final AccessProfile profile;

  @override
  State<StudentTasks> createState() => _StudentTasksState();
}

class _StudentTasksState extends State<StudentTasks> {
  final _search = TextEditingController();
  TaskState? _filter;

  AcademicApi get api => widget.api;

  @override
  void dispose() {
    _search.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => DataPanel(
    AcademicRepository(api: api, profile: widget.profile).loadTasks,
    (context, data, reload) {
      final today = DateTime.now();
      final query = _search.text.trim().toLowerCase();
      final tasks = data.items.map(StudentTask.fromJson).where((task) {
        return (_filter == null || task.stateOn(today) == _filter) &&
            (task.title.toLowerCase().contains(query) ||
                task.courseName.toLowerCase().contains(query));
      }).toList()..sort((a, b) => a.dueDate.compareTo(b.dueDate));
      return PageBody([
        CacheStatusCard(data, onRefresh: reload),
        TextField(
          controller: _search,
          decoration: const InputDecoration(
            labelText: 'Buscar por tarea o curso',
            prefixIcon: Icon(Icons.search),
          ),
          onChanged: (_) => setState(() {}),
        ),
        Wrap(
          spacing: 8,
          children: [
            ChoiceChip(
              label: const Text('Todas'),
              selected: _filter == null,
              onSelected: (_) => setState(() => _filter = null),
            ),
            for (final state in TaskState.values)
              ChoiceChip(
                label: Text(state.label),
                selected: _filter == state,
                onSelected: (_) => setState(() => _filter = state),
              ),
          ],
        ),
        if (tasks.isEmpty)
          const EmptyPanel('No hay tareas que coincidan con la consulta.'),
        for (final task in tasks)
          _taskCard(
            task,
            DateTime.now(),
            actions: [
              if (data.fromCache)
                const Text('Consulta sin conexión')
              else if (task.submissionStatus == null && !task.graded)
                TextButton(
                  onPressed: () => editRecord(
                    context,
                    'Entregar tarea',
                    const [
                      InputField(
                        'comment',
                        'Comentario de entrega',
                        max: 1000,
                        required: false,
                      ),
                    ],
                    (values, file) {
                      final comment = values['comment'] as String? ?? '';
                      final path = 'student/tasks/${task.id}/submissions';
                      return file == null
                          ? api.write('POST', path, {'comment': comment})
                          : api.upload(
                              path,
                              file,
                              part: 'attachment',
                              fields: {'comment': comment},
                            );
                    },
                    reload: reload,
                    attach: true,
                    submit: 'Entregar',
                  ),
                  child: const Text('Entregar'),
                )
              else
                TextButton(
                  onPressed: () => openScreen(
                    context,
                    'Detalle de entrega',
                    DataPanel(
                      () => api.get('student/tasks/${task.id}/submission'),
                      (context, row, reload) => PageBody([
                        RecordCard(
                          task.title,
                          lines: [
                            'Enviada: ${localTimestamp(row['submittedAt'])}',
                            if (row['attachmentName'] != null)
                              'Adjunto: ${label(row, 'attachmentName')}',
                            if (row['grade'] != null)
                              'Nota: ${label(row, 'grade')}/20',
                            label(row, 'feedback', ''),
                            label(row, 'comment', ''),
                          ],
                        ),
                      ], refresh: reload),
                    ),
                  ),
                  child: const Text('Ver entrega'),
                ),
            ],
          ),
      ], refresh: reload);
    },
  );
}

class StudentMaterial extends StatelessWidget {
  const StudentMaterial(this.api, this.profile, {super.key});

  final AcademicApi api;
  final AccessProfile profile;

  Future<(LocalAcademicResult, List<Json>)> _load() async {
    final repository = AcademicRepository(api: api, profile: profile);

    final courses = await repository.loadCourses();

    if (courses.fromCache) {
      return (courses, <Json>[]);
    }

    final materials = await api.list('student/materials');

    return (courses, materials);
  }

  @override
  Widget build(BuildContext context) => DataPanel(
    _load,
    (context, data, reload) => PageBody([
      CacheStatusCard(data.$1, onRefresh: reload),

      const SectionHeading('Cursos matriculados'),

      if (data.$1.items.isEmpty)
        const EmptyPanel('Aún no tienes cursos asignados.'),

      for (final row in data.$1.items)
        RecordCard(
          assignmentName(row),
          icon: Icons.menu_book_outlined,
          lines: ['Periodo: ${label(row, 'period')}'],
        ),

      const SectionHeading('Archivos del curso'),

      if (data.$1.fromCache)
        const EmptyPanel('Conéctate a Internet para consultar los materiales.')
      else ...[
        if (data.$2.isEmpty)
          const EmptyPanel('Aún no hay materiales disponibles.'),

        ..._materialsByCourse(context, data.$2, api),
      ],
    ], refresh: reload),
  );
}

Iterable<Widget> _materialsByCourse(
  BuildContext context,
  List<Json> materials,
  AcademicApi api,
) sync* {
  final groups = <String, List<Json>>{};
  for (final material in materials) {
    final course = label(material, 'courseName', 'Curso');
    (groups[course] ??= []).add(material);
  }
  final courses = groups.keys.toList()..sort();
  for (final course in courses) {
    yield SectionHeading(course);
    for (final material in groups[course]!) {
      final name = label(material, 'fileName', 'material');
      yield RecordCard(
        label(material, 'title'),
        icon: _fileIcon(name),
        lines: [name],
        actions: [
          TextButton.icon(
            onPressed: () => saveDownload(
              context,
              api,
              'student/materials/${material['id']}/download',
              name,
            ),
            icon: const Icon(Icons.download_outlined),
            label: const Text('Descargar'),
          ),
        ],
      );
    }
  }
}

IconData _fileIcon(String name) => switch (name.split('.').last.toLowerCase()) {
  'pdf' => Icons.picture_as_pdf_outlined,
  'png' || 'jpg' || 'jpeg' || 'webp' => Icons.image_outlined,
  'xls' || 'xlsx' || 'csv' => Icons.table_chart_outlined,
  'ppt' || 'pptx' => Icons.slideshow_outlined,
  _ => Icons.insert_drive_file_outlined,
};

class OfficialSchedule extends StatelessWidget {
  const OfficialSchedule(this.api, this.profile, {super.key});

  final AcademicApi api;
  final AccessProfile profile;

  @override
  Widget build(BuildContext context) => DataPanel(
    AcademicRepository(api: api, profile: profile).loadSchedule,
    (context, result, reload) => PageBody([
      CacheStatusCard(result, onRefresh: reload),
      if (result.items.isEmpty)
        const EmptyPanel('Todavía no tienes clases programadas.'),
      ...scheduleBlocks(result.items),
    ], refresh: reload),
  );
}

class CacheStatusCard extends StatelessWidget {
  const CacheStatusCard(this.result, {this.onRefresh, super.key});

  final LocalAcademicResult result;
  final VoidCallback? onRefresh;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Card(
      color: result.fromCache
          ? theme.colorScheme.tertiaryContainer
          : theme.colorScheme.secondaryContainer,
      child: ListTile(
        trailing: IconButton(
          onPressed: onRefresh,
          tooltip: 'Actualizar',
          icon: const Icon(Icons.refresh),
        ),
        leading: Icon(
          result.fromCache
              ? Icons.cloud_off_outlined
              : Icons.cloud_done_outlined,
        ),
        title: Text(
          result.fromCache
              ? 'Datos guardados sin conexión'
              : result.savedLocally
              ? 'Datos sincronizados'
              : 'Datos en línea · almacenamiento local no disponible',
        ),
        subtitle: Text(
          'Última actualización: '
          '${localTimestamp(result.updatedAt)}',
        ),
      ),
    );
  }
}

const weekdays = [
  ('MONDAY', 'Lunes'),
  ('TUESDAY', 'Martes'),
  ('WEDNESDAY', 'Miércoles'),
  ('THURSDAY', 'Jueves'),
  ('FRIDAY', 'Viernes'),
  ('SATURDAY', 'Sábado'),
  ('SUNDAY', 'Domingo'),
];

Iterable<Widget> scheduleBlocks(List<Json> rows, {DateTime? today}) sync* {
  for (final (day, label) in weekdays) {
    if (today != null && weekdays[today.weekday - 1].$1 != day) continue;
    final blocks = rows.where((row) => row['dayOfWeek'] == day).toList()
      ..sort(
        (a, b) => (a['startTime'] as String? ?? '').compareTo(
          b['startTime'] as String? ?? '',
        ),
      );
    if (blocks.isEmpty) continue;
    yield SectionHeading(today == null ? label : 'Hoy · $label');
    yield* blocks.map(scheduleCard);
  }
  if (today != null &&
      rows.isNotEmpty &&
      !rows.any((row) => row['dayOfWeek'] == weekdays[today.weekday - 1].$1)) {
    yield const EmptyPanel('Hoy no tienes clases programadas.');
  }
}

Widget scheduleCard(Json row, {List<Widget> actions = const []}) {
  final day = weekdays.where((d) => d.$1 == row['dayOfWeek']).firstOrNull?.$2;

  return RecordCard(
    label(row, 'courseName', 'Horario de clases'),
    icon: Icons.schedule_outlined,
    lines: [
      '${day ?? label(row, 'dayOfWeek')} · '
          '${label(row, 'startTime')}–'
          '${label(row, 'endTime')}',
      'Aula ${label(row, 'room')} · '
          '${label(row, 'grade')} '
          '${label(row, 'sectionName')}',
    ],
    actions: actions,
  );
}

RecordCard _taskCard(
  StudentTask task,
  DateTime today, {
  List<Widget> actions = const [],
}) {
  final state = task.stateOn(today);

  return RecordCard(
    task.title,
    icon: Icons.assignment_outlined,
    status: StatusLabel(
      state.label,
      color: switch (state) {
        TaskState.overdue => AppColors.red,
        TaskState.submittedLate => AppColors.amber,
        TaskState.submitted || TaskState.graded => AppColors.green,
        _ => AppColors.blue,
      },
    ),
    lines: [
      'Fecha límite · ${dayIso(task.dueDate)}',
      task.courseName,
      task.description,
    ],
    actions: actions,
  );
}

class StudentRecord extends StatelessWidget {
  const StudentRecord(this.api, {super.key});

  final AcademicApi api;

  @override
  Widget build(BuildContext context) => PageBody([
    RecordCard(
      'Notas',
      actions: [
        TextButton(
          onPressed: () => openScreen(
            context,
            'Notas',
            PagePanel(
              (page) => api.page('student/grades', page),
              (items, _) => items.map(
                (row) => RecordCard(
                  label(row, 'title'),
                  lines: [
                    '${label(row, 'courseName')} · '
                        '${label(row, 'grade')}/20',
                    label(row, 'feedback', ''),
                  ],
                ),
              ),
            ),
          ),
          child: const Text('Consultar notas'),
        ),
      ],
    ),
    RecordCard(
      'Tardanzas',
      actions: [
        TextButton(
          onPressed: () => openScreen(
            context,
            'Tardanzas',
            PagePanel(
              (page) => api.page(
                'student/attendance',
                page,
                query: {'status': 'TARDANZA'},
              ),
              (items, _) => items
                  .where((row) => row['status'] == 'TARDANZA')
                  .map(
                    (row) => RecordCard(
                      label(row, 'courseName'),
                      lines: [label(row, 'date')],
                    ),
                  ),
            ),
          ),
          child: const Text('Consultar tardanzas'),
        ),
      ],
    ),
  ]);
}
