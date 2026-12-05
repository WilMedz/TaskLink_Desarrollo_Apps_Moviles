import 'package:material_ui/material_ui.dart';

import '../academic_api.dart';
import '../academic_widgets.dart';
import '../models.dart';

class StudentHome extends StatelessWidget {
  const StudentHome(this.api, {super.key});
  final AcademicApi api;

  Future<({List<StudentTask> tasks, List<Json> schedule, List<Json> notices})>
  _load() async {
    final data = await (
      api.studentTasks(),
      api.list('student/schedule'),
      api.list('notices'),
    ).wait;
    return (
      tasks: data.$1,
      schedule: data.$2,
      notices: data.$3
          .where(
            (row) =>
                const {'TASK_PUBLISHED', 'TASK_GRADED'}.contains(row['kind']),
          )
          .toList(),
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
          const ListTile(title: Text('Horario oficial')),
          if (data.schedule.isEmpty)
            const EmptyPanel('Todavía no tienes clases programadas.'),
          ...data.schedule.map(scheduleCard),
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
        ], refresh: reload);
      });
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
      '${day ?? label(row, 'dayOfWeek')} · ${label(row, 'startTime')}–${label(row, 'endTime')}',
      'Aula ${label(row, 'room')} · ${label(row, 'grade')} ${label(row, 'sectionName')}',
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
                          if (row['attachmentName'] != null)
                            'Tamaño: ${_fileSize(row['attachmentSizeBytes'])} · Tipo: ${label(row, 'attachmentType', 'Archivo')}',
                          if (row['grade'] != null)
                            'Nota: ${label(row, 'grade')}/20',
                          label(row, 'feedback', ''),
                          'Comentario: ${label(row, 'comment', 'Sin comentario.')}',
                        ],
                        actions: [
                          if (row['attachmentName'] != null)
                            TextButton.icon(
                              onPressed: () => saveDownload(
                                context,
                                api,
                                'student/tasks/${task.id}/submission/attachment',
                                label(row, 'attachmentName', 'entrega'),
                              ),
                              icon: const Icon(Icons.download),
                              label: const Text('Guardar adjunto'),
                            ),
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

String _fileSize(Object? value) {
  if (value is! num) return 'Tamaño desconocido';
  final bytes = value.toInt();
  if (bytes < 1024) return '$bytes B';
  if (bytes < 1024 * 1024) {
    return '${(bytes / 1024).toStringAsFixed(1)} KB';
  }
  return '${(bytes / (1024 * 1024)).toStringAsFixed(1)} MB';
}

int? _integerValue(Object? value) {
  if (value is num) return value.toInt();
  return int.tryParse('$value');
}

class StudentMaterial extends StatefulWidget {
  const StudentMaterial(this.api, {super.key});
  final AcademicApi api;

  @override
  State<StudentMaterial> createState() => _StudentMaterialState();
}

class _StudentMaterialState extends State<StudentMaterial> {
  int? _selectedCourseId;

  Future<(List<Json>, List<Json>)> _load() => (
    widget.api.list('student/assignments'),
    widget.api.list('student/materials'),
  ).wait;

  @override
  Widget build(BuildContext context) => DataPanel(_load, (
    context,
    data,
    reload,
  ) {
    final courses = <int, String>{};
    for (final assignment in data.$1) {
      final courseId = _integerValue(assignment['courseId']);
      if (courseId != null) {
        courses[courseId] = label(assignment, 'courseName');
      }
    }
    final courseOptions = courses.entries.toList()
      ..sort((a, b) => a.value.compareTo(b.value));
    final selectedCourseId = courses.containsKey(_selectedCourseId)
        ? _selectedCourseId
        : null;

    Json? assignmentFor(Json material) {
      final assignmentId = material['assignmentId']?.toString();
      if (assignmentId != null) {
        for (final assignment in data.$1) {
          if (assignment['assignmentId']?.toString() == assignmentId) {
            return assignment;
          }
        }
      }
      final courseName = material['courseName']?.toString();
      if (courseName == null) return null;
      final matches = data.$1
          .where((assignment) => assignment['courseName'] == courseName)
          .toList();
      return matches.length == 1 ? matches.single : null;
    }

    int? courseIdFor(Json material) {
      final assignment = assignmentFor(material);
      final directId = _integerValue(
        assignment?['courseId'] ?? material['courseId'],
      );
      if (directId != null) return directId;
      final courseName = material['courseName']?.toString();
      if (courseName == null) return null;
      final courseIds = data.$1
          .where((assignment) => assignment['courseName'] == courseName)
          .map((assignment) => _integerValue(assignment['courseId']))
          .whereType<int>()
          .toSet();
      return courseIds.length == 1 ? courseIds.single : null;
    }

    final materials = data.$2.where((material) {
      final courseId = courseIdFor(material);
      return selectedCourseId == null || courseId == selectedCourseId;
    });

    return PageBody([
      const ListTile(title: Text('Cursos matriculados')),
      if (data.$1.isEmpty) const EmptyPanel('Aún no tienes cursos asignados.'),
      for (final row in data.$1)
        RecordCard(
          assignmentName(row),
          lines: ['Periodo: ${label(row, 'period')}'],
        ),
      const ListTile(title: Text('Archivos del curso')),
      DropdownButtonFormField<int?>(
        key: ValueKey<int?>(selectedCourseId),
        initialValue: selectedCourseId,
        decoration: const InputDecoration(labelText: 'Filtrar por curso'),
        isExpanded: true,
        items: [
          const DropdownMenuItem<int?>(
            value: null,
            child: Text('Todos los cursos'),
          ),
          for (final course in courseOptions)
            DropdownMenuItem<int?>(
              value: course.key,
              child: Text(course.value, overflow: TextOverflow.ellipsis),
            ),
        ],
        onChanged: (value) => setState(() => _selectedCourseId = value),
      ),
      if (materials.isEmpty)
        const EmptyPanel('Aún no hay materiales disponibles para este curso.'),
      for (final row in materials)
        Builder(
          builder: (context) {
            final assignment = assignmentFor(row);
            final source = assignment ?? row;
            final grade = label(source, 'grade', '');
            final sectionName = label(source, 'sectionName', '');
            final section = [
              grade,
              sectionName,
            ].where((part) => part.isNotEmpty && part != '—').join(' ');
            return RecordCard(
              label(row, 'title'),
              lines: [
                'Curso: ${label(source, 'courseName', 'Curso no identificado')}',
                'Sección: ${section.isEmpty ? 'No identificada' : section}',
                label(row, 'fileName'),
              ],
              actions: [
                TextButton.icon(
                  onPressed: () => saveDownload(
                    context,
                    widget.api,
                    'student/materials/${row['id']}/download',
                    label(row, 'fileName', 'material'),
                  ),
                  icon: const Icon(Icons.download),
                  label: const Text('Descargar'),
                ),
              ],
            );
          },
        ),
    ], refresh: reload);
  });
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
                    '${label(row, 'courseName')} · ${label(row, 'grade')}/20',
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
