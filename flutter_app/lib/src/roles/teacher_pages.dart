import 'package:material_ui/material_ui.dart';

import '../academic_api.dart';
import '../academic_widgets.dart';
import '../design_system/app_theme.dart';
import '../design_system/components.dart';
import '../local/academic_repository.dart';
import '../models.dart';
import '../tasklink_api.dart';
import 'student_pages.dart' show CacheStatusCard;

String _assignmentPath(Json assignment) =>
    'teacher/teaching-assignments/${assignment['assignmentId']}';

class TeacherSection extends StatefulWidget {
  const TeacherSection(this.api, this.profile, this.builder, {super.key});
  final AcademicApi api;
  final AccessProfile profile;
  final Widget Function(Json, String) builder;

  @override
  State<TeacherSection> createState() => _TeacherSectionState();
}

class _TeacherSectionState extends State<TeacherSection> {
  int? _selected;

  @override
  Widget build(BuildContext context) => DataPanel(
    AcademicRepository(
      api: widget.api,
      profile: widget.profile,
    ).loadTeachingAssignments,
    (context, result, reload) {
      final assignments = result.items;
      if (result.fromCache || assignments.isEmpty) {
        return PageBody([
          CacheStatusCard(result, onRefresh: reload),
          if (assignments.isEmpty)
            const EmptyPanel('Todavía no tienes cursos asignados.'),
          for (final assignment in assignments)
            RecordCard(
              assignmentName(assignment),
              lines: ['Periodo: ${label(assignment, 'period')}'],
            ),
        ]);
      }
      final selected =
          assignments
              .where((row) => row['assignmentId'] == _selected)
              .firstOrNull ??
          assignments.first;
      return Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 4),
            child: DropdownButtonFormField<int>(
              initialValue: selected['assignmentId'] as int,
              isExpanded: true,
              decoration: const InputDecoration(labelText: 'Curso y sección'),
              items: [
                for (final row in assignments)
                  DropdownMenuItem(
                    value: row['assignmentId'] as int,
                    child: Text(
                      assignmentName(row),
                      overflow: TextOverflow.ellipsis,
                    ),
                  ),
              ],
              onChanged: (value) => setState(() => _selected = value),
            ),
          ),
          Expanded(
            child: KeyedSubtree(
              key: ValueKey(selected['assignmentId']),
              child: widget.builder(selected, _assignmentPath(selected)),
            ),
          ),
        ],
      );
    },
  );
}

class TeacherHome extends StatelessWidget {
  const TeacherHome(this.api, this.profile, {this.displayName, super.key});
  final AcademicApi api;
  final AccessProfile profile;
  final String? displayName;

  @override
  Widget build(BuildContext context) => TeacherSection(
    api,
    profile,
    (assignment, path) => DataPanel(
      () => (
        api.get('$path/dashboard'),
        api.list('$path/justifications'),
        api.list('notices'),
      ).wait,
      (context, data, reload) {
        final metrics = data.$1;
        final attendance = object(metrics['asistencia']);
        return PageBody([
          WorkspaceHeader(
            (displayName?.trim().isNotEmpty ?? false)
                ? 'Hola, $displayName'
                : assignmentName(assignment),
            subtitle:
                '${assignmentName(assignment)} · ${label(assignment, 'period')}',
            icon: Icons.co_present_outlined,
          ),
          const SectionHeading('Actividad de la sección'),
          MetricGrid([
            (
              'Estudiantes activos',
              label(metrics, 'estudiantesActivos'),
              Icons.groups_outlined,
            ),
            (
              'Tareas publicadas',
              label(metrics, 'tareasPublicadas'),
              Icons.assignment_outlined,
            ),
            (
              'Entregas registradas',
              label(metrics, 'entregasRegistradas'),
              Icons.upload_file_outlined,
            ),
            (
              'Entregas calificadas',
              label(metrics, 'entregasCalificadas'),
              Icons.grading_outlined,
            ),
            (
              'Promedio',
              label(metrics, 'promedio', 'Pendiente'),
              Icons.insights_outlined,
            ),
            ('Materiales', label(metrics, 'materiales'), Icons.folder_outlined),
          ]),
          const SectionHeading('Asistencia y convivencia'),
          MetricGrid([
            (
              'Presentes',
              label(attendance, 'presentes'),
              Icons.check_circle_outline,
            ),
            (
              'Tardanzas',
              label(attendance, 'tardanzas'),
              Icons.schedule_outlined,
            ),
            ('Faltas', label(attendance, 'faltas'), Icons.event_busy_outlined),
            (
              'Justificadas',
              label(attendance, 'justificadas'),
              Icons.verified_outlined,
            ),
            ('Incidencias', label(metrics, 'incidencias'), Icons.flag_outlined),
          ]),
          const SectionHeading('Justificaciones pendientes'),
          if (data.$2.isEmpty)
            const EmptyPanel(
              'No hay justificaciones pendientes en esta sección.',
            ),
          ...data.$2.map(
            (row) => _evidenceCard(context, api, path, row, reload),
          ),
          const SectionHeading('Avisos'),
          if (data.$3.isEmpty) const EmptyPanel('Aún no tienes avisos.'),
          ...data.$3.map(
            (row) => RecordCard(
              label(row, 'title'),
              lines: [label(row, 'message'), localTimestamp(row['createdAt'])],
            ),
          ),
        ], refresh: reload);
      },
    ),
  );
}

RecordCard _evidenceCard(
  BuildContext context,
  AcademicApi api,
  String path,
  Json row,
  VoidCallback reload,
) {
  final evidencePath = '$path/attendance/${row['attendanceId']}/justification';
  return RecordCard(
    label(row, 'studentName', label(row, 'studentUid', 'Justificación')),
    lines: [
      'Falta: ${label(row, 'date')}',
      'Recibida: ${localTimestamp(row['submittedAt'])}',
      label(row, 'fileName'),
    ],
    actions: [
      TextButton(
        onPressed: () => saveDownload(
          context,
          api,
          '$evidencePath/evidence',
          label(row, 'fileName', 'evidencia'),
        ),
        child: const Text('Descargar evidencia'),
      ),
      TextButton(
        onPressed: () => editRecord(
          context,
          'Aprobar justificación',
          const [reasonInput],
          (values, _) => api.write('PUT', '$evidencePath/approve', values),
          reload: reload,
          submit: 'Aprobar',
        ),
        child: const Text('Aprobar como justificada'),
      ),
    ],
  );
}

class TeacherCourses extends StatelessWidget {
  const TeacherCourses(this.api, this.profile, {super.key});
  final AcademicApi api;
  final AccessProfile profile;

  @override
  Widget build(BuildContext context) => TeacherSection(
    api,
    profile,
    (assignment, path) => Builder(
      builder: (context) => PageBody([
        WorkspaceHeader(
          assignmentName(assignment),
          subtitle: 'Periodo ${label(assignment, 'period')}',
          icon: Icons.menu_book_outlined,
        ),
        const SectionHeading('Herramientas del curso'),
        _courseLink(
          context,
          'Tareas y calificaciones',
          Icons.assignment_outlined,
          _PublishedTasks(api, assignment['assignmentId'] as int),
        ),
        _courseLink(
          context,
          'Material del curso',
          Icons.folder_outlined,
          _TeacherMaterials(api, path),
        ),
        _courseLink(
          context,
          'Enviar aviso al tutor',
          Icons.campaign_outlined,
          _TeacherNotice(api, path),
        ),
      ]),
    ),
  );

  Widget _courseLink(
    BuildContext context,
    String title,
    IconData icon,
    Widget screen,
  ) => ActionRow(
    title,
    icon: icon,
    onTap: () => openScreen(context, title, screen),
  );
}

class _PublishedTasks extends StatelessWidget {
  const _PublishedTasks(this.api, this.assignmentId);
  final AcademicApi api;
  final int assignmentId;

  @override
  Widget build(BuildContext context) => DataPanel(
    () => api.list('teacher/tasks', query: {'assignmentId': '$assignmentId'}),
    (context, tasks, reload) => PageBody([
      FilledButton.icon(
        onPressed: () => editRecord(
          context,
          'Publicar tarea',
          [
            const InputField('title', 'Título'),
            const InputField(
              'description',
              'Descripción',
              required: false,
              max: 2000,
            ),
            InputField(
              'dueDate',
              'Fecha límite · AAAA-MM-DD',
              date: true,
              initial: dayIso(DateTime.now()),
              max: 10,
            ),
          ],
          (values, _) => api.write('POST', 'teacher/tasks', {
            ...values,
            'assignmentId': assignmentId,
          }),
          reload: reload,
          submit: 'Publicar',
        ),
        icon: const Icon(Icons.add),
        label: const Text('Publicar tarea'),
      ),
      if (tasks.isEmpty) const EmptyPanel(),
      for (final task in tasks)
        RecordCard(
          label(task, 'title'),
          lines: [
            label(task, 'description', ''),
            'Entrega: ${label(task, 'dueDate')}',
          ],
          actions: [
            TextButton(
              onPressed: () => openScreen(
                context,
                'Entregas y calificaciones',
                _TaskReview(api, task['id'] as int),
              ),
              child: const Text('Revisar entregas'),
            ),
          ],
        ),
    ], refresh: reload),
  );
}

class _TaskReview extends StatelessWidget {
  const _TaskReview(this.api, this.task);
  final AcademicApi api;
  final int task;

  @override
  Widget build(BuildContext context) => DataPanel(
    () => api.list('teacher/tasks/$task/submissions'),
    (context, submissions, reload) => PageBody([
      if (submissions.isEmpty) const EmptyPanel('Aún no hay entregas.'),
      for (final row in submissions) _submission(context, row, reload),
    ], refresh: reload),
  );

  Widget _submission(BuildContext context, Json row, VoidCallback reload) {
    final path = 'teacher/tasks/$task/submissions/${row['id']}';
    final hasGrade = row['grade'] != null;
    return RecordCard(
      label(row, 'studentName', 'Estudiante'),
      lines: [
        '${localTimestamp(row['submittedAt'])} · ${label(row, 'status')}',
        label(row, 'comment', ''),
        if (hasGrade) 'Nota: ${row['grade']}/20',
        label(row, 'feedback', ''),
      ],
      actions: [
        if (row['attachmentName'] != null)
          TextButton(
            onPressed: () => saveDownload(
              context,
              api,
              '$path/attachment',
              row['attachmentName'] as String,
            ),
            child: const Text('Descargar adjunto'),
          ),
        TextButton(
          onPressed: () => editRecord(
            context,
            hasGrade ? 'Editar calificación' : 'Calificar entrega',
            [
              InputField(
                'grade',
                'Nota (0 a 20)',
                initial: row['grade'],
                number: true,
                max: 2,
              ),
              InputField(
                'feedback',
                'Retroalimentación',
                initial: row['feedback'],
                max: 1000,
                required: false,
              ),
              if (hasGrade) reasonInput,
            ],
            (values, _) {
              final grade = values['grade'] as int;
              if (grade < 0 || grade > 20) {
                throw const TaskLinkException(
                  'La nota debe estar entre 0 y 20.',
                );
              }
              return api.write('PUT', '$path/grade', values);
            },
            reload: reload,
          ),
          child: Text(hasGrade ? 'Editar nota' : 'Calificar'),
        ),
        if (hasGrade)
          TextButton(
            onPressed: () => editRecord(
              context,
              'Retirar calificación',
              const [reasonInput],
              (values, _) => api.write('DELETE', '$path/grade', values),
              reload: reload,
              submit: 'Retirar',
            ),
            child: const Text('Retirar nota'),
          ),
      ],
    );
  }
}

class _TeacherMaterials extends StatelessWidget {
  const _TeacherMaterials(this.api, this.path);
  final AcademicApi api;
  final String path;

  @override
  Widget build(BuildContext context) => DataPanel(
    () => api.list('$path/materials'),
    (context, items, reload) => PageBody([
      FilledButton.icon(
        onPressed: () => editRecord(
          context,
          'Subir material',
          const [InputField('title', 'Título del material')],
          (values, file) => api.upload(
            '$path/materials',
            file!,
            fields: {'title': label(values, 'title')},
          ),
          reload: reload,
          attach: true,
          attachmentRequired: true,
          submit: 'Subir',
        ),
        icon: const Icon(Icons.upload_file),
        label: const Text('Subir material'),
      ),
      if (items.isEmpty) const EmptyPanel(),
      for (final item in items)
        RecordCard(
          label(item, 'title'),
          lines: [label(item, 'fileName')],
          actions: [
            TextButton(
              onPressed: () => editRecord(
                context,
                'Eliminar material',
                [],
                (_, _) => api.write('DELETE', '$path/materials/${item['id']}'),
                reload: reload,
                submit: 'Eliminar',
              ),
              child: const Text('Eliminar'),
            ),
          ],
        ),
    ], refresh: reload),
  );
}

class _TeacherNotice extends StatelessWidget {
  const _TeacherNotice(this.api, this.path);
  final AcademicApi api;
  final String path;
  @override
  Widget build(BuildContext context) => DataPanel(
    () => (api.list('$path/students'), api.list('$path/guardian-notices')).wait,
    (context, data, reload) => PageBody([
      if (data.$1.isEmpty) const EmptyPanel('No hay estudiantes matriculados.'),
      if (data.$1.isNotEmpty)
        FilledButton(
          onPressed: () => editRecord(
            context,
            'Nuevo aviso',
            [
              InputField(
                'studentUid',
                'Estudiante',
                options: accountOptions(data.$1, 'studentUid'),
              ),
              const InputField('message', 'Mensaje para su tutor', max: 1000),
            ],
            (values, _) => api.write('POST', '$path/guardian-notices', values),
            submit: 'Enviar',
          ),
          child: const Text('Redactar aviso'),
        ),
      const SectionHeading('Avisos enviados'),
      if (data.$2.isEmpty)
        const EmptyPanel('Aún no se han enviado avisos a los tutores.'),
      for (final row in data.$2)
        RecordCard(
          accountName(
            data.$1
                    .where(
                      (student) => student['studentUid'] == row['studentUid'],
                    )
                    .firstOrNull ??
                {'studentUid': row['studentUid']},
          ),
          status: StatusLabel(
            row['guardianReply'] != null
                ? 'Respondido por tutor'
                : row['readAt'] != null
                ? 'Leído, sin respuesta'
                : 'Pendiente',
            color: row['guardianReply'] != null
                ? AppColors.green
                : row['readAt'] != null
                ? AppColors.amber
                : AppColors.blue,
          ),
          lines: [
            'Tutor: ${label(row, 'guardianUid')}',
            label(row, 'message'),
            'Enviado: ${localTimestamp(row['sentAt'])}',
            if (row['guardianReply'] != null)
              'Respuesta: ${label(row, 'guardianReply')}',
            if (row['repliedAt'] != null)
              'Respondido: ${localTimestamp(row['repliedAt'])}',
          ],
        ),
    ], refresh: reload),
  );
}

const _attendanceOptions = [
  ('PRESENTE', 'Presente'),
  ('TARDANZA', 'Tardanza'),
  ('FALTA', 'Falta'),
];

class TeacherAttendance extends StatelessWidget {
  const TeacherAttendance(this.api, this.profile, {super.key});
  final AcademicApi api;
  final AccessProfile profile;

  @override
  Widget build(BuildContext context) =>
      TeacherSection(api, profile, (_, path) => _DailyAttendance(api, path));
}

class _DailyAttendance extends StatefulWidget {
  const _DailyAttendance(this.api, this.path);
  final AcademicApi api;
  final String path;

  @override
  State<_DailyAttendance> createState() => _DailyAttendanceState();
}

class _DailyAttendanceState extends State<_DailyAttendance> {
  DateTime _date = DateTime.now();

  Future<(List<Json>, List<Json>, List<Json>, List<Json>)> _load() {
    final api = widget.api;
    final path = widget.path;
    final day = {'date': dayIso(_date)};
    return api.list('$path/students').then((students) async {
      if (students.isEmpty) return (students, <Json>[], <Json>[], <Json>[]);
      return (
        students,
        await api.list('$path/attendance', query: day),
        await api.list('$path/incidents', query: day),
        await api.list('$path/justifications'),
      );
    });
  }

  Future<void> _chooseDate() async {
    final date = await showDatePicker(
      context: context,
      initialDate: _date,
      firstDate: DateTime(2000),
      lastDate: DateTime(2100),
    );
    if (date != null && mounted) setState(() => _date = date);
  }

  @override
  Widget build(BuildContext context) => DataPanel(
    key: ValueKey(dayIso(_date)),
    _load,
    (context, data, reload) => PageBody([
      OutlinedButton.icon(
        onPressed: _chooseDate,
        icon: const Icon(Icons.event),
        label: Text('Fecha de asistencia · ${dayIso(_date)}'),
      ),
      const SectionHeading('Pasar lista'),
      if (data.$1.isEmpty)
        const EmptyPanel(
          'No hay estudiantes matriculados en esta sección todavía.',
        ),
      if (data.$1.isNotEmpty && data.$2.isEmpty)
        const EmptyPanel(
          'No hay registros de asistencia para esta fecha. Puedes pasar lista.',
        ),
      for (final student in data.$1)
        _attendanceCard(
          context,
          student,
          data.$2
              .where((row) => row['studentUid'] == student['studentUid'])
              .firstOrNull,
          reload,
        ),
      const SectionHeading('Incidencias'),
      if (data.$1.isNotEmpty)
        OutlinedButton(
          onPressed: () => _incidentForm(context, data.$1, null, reload),
          child: const Text('Registrar incidencia'),
        ),
      if (data.$3.isEmpty)
        const EmptyPanel('No hay incidencias para esta fecha.'),
      for (final incident in data.$3)
        RecordCard(
          accountName(
            data.$1
                    .where((row) => row['studentUid'] == incident['studentUid'])
                    .firstOrNull ??
                incident,
          ),
          lines: [label(incident, 'description')],
          actions: [
            TextButton(
              onPressed: () =>
                  _incidentForm(context, data.$1, incident, reload),
              child: const Text('Editar'),
            ),
            TextButton(
              onPressed: () => _delete(
                context,
                'incidencia',
                '${widget.path}/incidents/${incident['id']}',
                reload,
              ),
              child: const Text('Eliminar'),
            ),
          ],
        ),
      const SectionHeading('Justificaciones pendientes'),
      if (data.$4.isEmpty) const EmptyPanel('No hay evidencias por revisar.'),
      ...data.$4.map(
        (row) => _evidenceCard(context, widget.api, widget.path, row, reload),
      ),
    ], refresh: reload),
  );

  Widget _attendanceCard(
    BuildContext context,
    Json student,
    Json? record,
    VoidCallback reload,
  ) {
    final path = '${widget.path}/attendance';
    final uid = student['studentUid'];
    return RecordCard(
      accountName(student),
      icon: Icons.person_outline,
      status: StatusLabel(
        switch (record?['status']) {
          'PRESENTE' => 'Presente',
          'TARDANZA' => 'Tardanza',
          'FALTA' => 'Falta',
          'JUSTIFICADA' => 'Justificada',
          _ => 'Sin registrar',
        },
        color: switch (record?['status']) {
          'PRESENTE' || 'JUSTIFICADA' => AppColors.green,
          'TARDANZA' => AppColors.amber,
          'FALTA' => AppColors.red,
          _ => AppColors.muted,
        },
      ),
      actions: [
        TextButton(
          onPressed: () => editRecord(
            context,
            record == null ? 'Registrar asistencia' : 'Editar asistencia',
            [
              InputField(
                'status',
                'Estado',
                initial: record?['status'],
                options: _attendanceOptions,
              ),
              if (record != null) reasonInput,
            ],
            (values, _) => record == null
                ? widget.api.write('POST', path, {
                    ...values,
                    'studentUid': uid,
                    'date': dayIso(_date),
                  })
                : widget.api.write('PUT', '$path/${record['id']}', values),
            reload: reload,
          ),
          child: Text(record == null ? 'Pasar lista' : 'Editar'),
        ),
        if (record != null)
          TextButton(
            onPressed: () =>
                _delete(context, 'asistencia', '$path/${record['id']}', reload),
            child: const Text('Eliminar'),
          ),
      ],
    );
  }

  void _incidentForm(
    BuildContext context,
    List<Json> students,
    Json? current,
    VoidCallback reload,
  ) {
    final path = '${widget.path}/incidents';
    editRecord(
      context,
      current == null ? 'Registrar incidencia' : 'Editar incidencia',
      [
        if (current == null)
          InputField(
            'studentUid',
            'Estudiante',
            options: accountOptions(students, 'studentUid'),
          ),
        InputField(
          'date',
          'Fecha · AAAA-MM-DD',
          date: true,
          max: 10,
          initial: current?['date'] ?? dayIso(_date),
        ),
        InputField(
          'description',
          'Descripción',
          initial: current?['description'],
          max: 2000,
        ),
        if (current != null) reasonInput,
      ],
      (values, _) => current == null
          ? widget.api.write('POST', path, values)
          : widget.api.write('PUT', '$path/${current['id']}', values),
      reload: reload,
    );
  }

  void _delete(
    BuildContext context,
    String entity,
    String path,
    VoidCallback reload,
  ) {
    editRecord(
      context,
      'Eliminar $entity',
      const [reasonInput],
      (values, _) => widget.api.write('DELETE', path, values),
      reload: reload,
      submit: 'Eliminar',
    );
  }
}
