import 'package:material_ui/material_ui.dart';

import '../academic_api.dart';
import '../academic_widgets.dart';
import '../models.dart';
import '../local/academic_repository.dart';

class StudentHome extends StatelessWidget {
  const StudentHome(this.api, this.profile, {super.key});

  final AcademicApi api;
  final AccessProfile profile;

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
  Widget build(BuildContext context) =>
      DataPanel(_load, (context, data, reload) {
        final today = DateTime.now();

        final updates = data.tasks.where(
          (task) => task.submissionStatus == null || task.graded,
        );

        return PageBody([
          CacheStatusCard(data.schedule),

          if (!data.partial) ...[
            FilledButton.tonalIcon(
              onPressed: () =>
                  openScreen(context, 'Notas y Tardanzas', StudentRecord(api)),
              icon: const Icon(Icons.school_outlined),
              label: const Text('Notas y Tardanzas'),
            ),

            const ListTile(title: Text('Tareas pendientes y calificadas')),

            if (updates.isEmpty)
              const EmptyPanel('No hay tareas pendientes o calificadas.'),

            for (final task in updates) _taskCard(context, task, today),
          ],

          const ListTile(title: Text('Horario oficial')),

          if (data.schedule.items.isEmpty)
            const EmptyPanel('Todavía no tienes clases programadas.'),

          ...data.schedule.items.map(scheduleCard),

          if (!data.partial) ...[
            const ListTile(title: Text('Avisos')),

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
            const EmptyPanel('Las tareas, notas y avisos requieren conexión.'),
        ], refresh: reload);
      });
}

class StudentTasks extends StatelessWidget {
  const StudentTasks(this.api, {super.key});
  final AcademicApi api;

  @override
  Widget build(BuildContext context) => DataPanel(
    api.studentTasks,
    (context, tasks, reload) => PageBody([
      if (tasks.isEmpty)
        const EmptyPanel('Todavía no tienes tareas publicadas.'),
      for (final task in tasks)
        _taskCard(
          context,
          task,
          DateTime.now(),
          actions: [
            if (task.submissionStatus == null && !task.graded)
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
    ], refresh: reload),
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
      CacheStatusCard(data.$1),

      const ListTile(title: Text('Cursos matriculados')),

      if (data.$1.items.isEmpty)
        const EmptyPanel('Aún no tienes cursos asignados.'),

      for (final row in data.$1.items)
        RecordCard(
          assignmentName(row),
          lines: ['Periodo: ${label(row, 'period')}'],
        ),

      const ListTile(title: Text('Archivos del curso')),

      if (data.$1.fromCache)
        const EmptyPanel('Conéctate a Internet para consultar los materiales.')
      else ...[
        if (data.$2.isEmpty)
          const EmptyPanel('Aún no hay materiales disponibles.'),

        for (final row in data.$2)
          RecordCard(
            label(row, 'title'),
            lines: [label(row, 'courseName'), label(row, 'fileName')],
            actions: [
              TextButton.icon(
                onPressed: () => saveDownload(
                  context,
                  api,
                  'student/materials/${row['id']}/download',
                  label(row, 'fileName', 'material'),
                ),
                icon: const Icon(Icons.download),
                label: const Text('Descargar'),
              ),
            ],
          ),
      ],
    ], refresh: reload),
  );
}

class CacheStatusCard extends StatelessWidget {
  const CacheStatusCard(this.result, {super.key});

  final LocalAcademicResult result;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);

    return Card(
      color: result.fromCache
          ? theme.colorScheme.tertiaryContainer
          : theme.colorScheme.secondaryContainer,
      child: ListTile(
        leading: Icon(
          result.fromCache
              ? Icons.cloud_off_outlined
              : Icons.cloud_done_outlined,
        ),
        title: Text(
          result.fromCache
              ? 'Datos guardados sin conexión'
              : 'Datos sincronizados',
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

Widget scheduleCard(Json row, {List<Widget> actions = const []}) {
  final day = weekdays.where((d) => d.$1 == row['dayOfWeek']).firstOrNull?.$2;

  return RecordCard(
    label(row, 'courseName', 'Horario de clases'),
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
  BuildContext context,
  StudentTask task,
  DateTime today, {
  List<Widget> actions = const [],
}) {
  final state = task.stateOn(today);

  return RecordCard(
    task.title,
    lines: [
      task.courseName,
      task.description,
      'Entrega: ${dayIso(task.dueDate)} · ${state.label}',
    ],
    color: state == TaskState.overdue
        ? Theme.of(context).colorScheme.error
        : null,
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
