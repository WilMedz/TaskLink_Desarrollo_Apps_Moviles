import 'package:material_ui/material_ui.dart';

import '../academic_api.dart';
import '../academic_widgets.dart';
import '../design_system/app_theme.dart';
import '../design_system/components.dart';

class ChildPanel extends StatefulWidget {
  const ChildPanel(this.api, this.builder, {super.key});
  final AcademicApi api;
  final Widget Function(Json child, Widget selection) builder;

  @override
  State<ChildPanel> createState() => _ChildPanelState();
}

class _ChildPanelState extends State<ChildPanel> {
  String? _selected;
  @override
  Widget build(BuildContext context) => DataPanel(
    () => widget.api.list('tutor/students'),
    (context, children, reload) {
      if (children.isEmpty) {
        return const PageBody([
          EmptyPanel('Todavía no tienes estudiantes vinculados.'),
        ]);
      }
      final child =
          children.where((row) => row['studentUid'] == _selected).firstOrNull ??
          children.first;
      return widget.builder(
        child,
        Padding(
          padding: const EdgeInsets.only(bottom: 12),
          child: children.length == 1
              ? RecordCard(
                  accountName(child),
                  icon: Icons.school_outlined,
                  lines: const ['Estudiante vinculado'],
                )
              : DropdownButtonFormField<String>(
                  initialValue: child['studentUid'] as String,
                  isExpanded: true,
                  decoration: const InputDecoration(
                    labelText: 'Estudiante vinculado',
                    prefixIcon: Icon(Icons.school_outlined),
                  ),
                  items: [
                    for (final row in children)
                      DropdownMenuItem(
                        value: row['studentUid'] as String,
                        child: Text(accountName(row)),
                      ),
                  ],
                  onChanged: (value) => setState(() => _selected = value),
                ),
        ),
      );
    },
  );
}

class TutorDashboard extends StatelessWidget {
  const TutorDashboard(this.api, {super.key});
  final AcademicApi api;
  @override
  Widget build(BuildContext context) => ChildPanel(
    api,
    (child, selector) => Column(
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 14, 16, 0),
          child: selector,
        ),
        Expanded(
          child: DataPanel(
            key: ValueKey(child['studentUid']),
            () => api.get(
              'tutor/students/${pathValue(child['studentUid'])}/dashboard',
            ),
            (context, data, reload) {
              final progress = object(data['progresoEntregas']);
              return PageBody([
                const WorkspaceHeader(
                  'Seguimiento académico',
                  icon: Icons.family_restroom_outlined,
                ),
                const SectionHeading('Asistencia y convivencia'),
                MetricGrid([
                  (
                    'Tardanzas',
                    label(data, 'tardanzas'),
                    Icons.schedule_outlined,
                  ),
                  ('Faltas', label(data, 'faltas'), Icons.event_busy_outlined),
                  (
                    'Justificadas',
                    label(data, 'justificadas'),
                    Icons.verified_outlined,
                  ),
                  (
                    'Incidencias',
                    label(data, 'incidencias'),
                    Icons.flag_outlined,
                  ),
                ]),
                const SectionHeading('Calificaciones y tareas'),
                MetricGrid([
                  (
                    'Promedio',
                    label(data, 'promedio', 'Pendiente'),
                    Icons.insights_outlined,
                  ),
                  (
                    'Calificadas',
                    label(data, 'entregasCalificadas'),
                    Icons.grading_outlined,
                  ),
                  (
                    'Tareas entregadas',
                    '${label(progress, 'tareasEntregadas')} / ${label(progress, 'tareasPublicadas')}',
                    Icons.assignment_turned_in_outlined,
                  ),
                  (
                    'Pendientes',
                    label(progress, 'tareasPendientes'),
                    Icons.pending_actions_outlined,
                  ),
                ]),
                ActionRow(
                  'Avisos del docente',
                  icon: Icons.notifications_outlined,
                  onTap: () => openScreen(context, 'Avisos', TutorNotices(api)),
                ),
                ActionRow(
                  'Justificaciones',
                  icon: Icons.description_outlined,
                  onTap: () => openScreen(
                    context,
                    'Justificaciones',
                    TutorJustifications(api),
                  ),
                ),
              ], refresh: reload);
            },
          ),
        ),
      ],
    ),
  );
}

class TutorNotices extends StatelessWidget {
  const TutorNotices(this.api, {super.key});
  final AcademicApi api;

  @override
  Widget build(BuildContext context) => DataPanel(
    () => (api.list('tutor/students'), api.list('notices')).wait,
    (context, data, _) {
      final childNames = {
        for (final child in data.$1) child['studentUid']: accountName(child),
      };
      return PagePanel(
        (page) => api.page('tutor/notices', page),
        (items, refresh) => items.map(
          (row) => RecordCard(
            childNames[row['studentUid']] ?? 'Estudiante vinculado',
            icon: Icons.mail_outline,
            status: StatusLabel(
              row['guardianReply'] != null
                  ? 'Respondido por tutor'
                  : row['readAt'] == null
                  ? 'Pendiente'
                  : 'Leído, falta respuesta',
              color: row['guardianReply'] != null
                  ? AppColors.green
                  : AppColors.blue,
            ),
            lines: [
              label(row, 'message'),
              localTimestamp(row['sentAt']),
              if (row['readAt'] != null)
                'Confirmado: ${localTimestamp(row['readAt'])}',
              if (row['guardianReply'] != null)
                'Tu respuesta: ${label(row, 'guardianReply')}',
              if (row['repliedAt'] != null)
                'Respondido: ${localTimestamp(row['repliedAt'])}',
            ],
            actions: [
              if (row['guardianReply'] == null)
                TextButton(
                  onPressed: () => editRecord(
                    context,
                    'Responder aviso',
                    [
                      const InputField(
                        'guardianReply',
                        'Escribe tu respuesta o comentario para el docente',
                        max: 2000,
                        multiline: true,
                      ),
                    ],
                    (values, _) => api.replyToGuardianNotice(
                      row['id'] as int,
                      guardianReply: values['guardianReply'] as String,
                    ),
                    reload: refresh,
                    submit: 'Responder y confirmar',
                  ),
                  child: Text(
                    row['readAt'] == null
                        ? 'Responder y confirmar'
                        : 'Responder',
                  ),
                ),
            ],
          ),
        ),
        header: [
          for (final row in data.$2.where((row) => row['kind'] == 'INCIDENT'))
            RecordCard(
              label(row, 'title'),
              lines: [label(row, 'message'), localTimestamp(row['createdAt'])],
            ),
          const SectionHeading('Avisos del docente'),
        ],
      );
    },
  );
}

class TutorJustifications extends StatelessWidget {
  const TutorJustifications(this.api, {super.key});
  final AcademicApi api;
  @override
  Widget build(BuildContext context) => ChildPanel(
    api,
    (child, selector) => Column(
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 14, 16, 0),
          child: selector,
        ),
        Expanded(
          child: PagePanel(
            key: ValueKey(child['studentUid']),
            (page) => api.page(
              'tutor/students/${pathValue(child['studentUid'])}/attendance',
              page,
              query: {'status': 'FALTA,JUSTIFICADA'},
            ),
            (items, refresh) => items
                .where(
                  (row) =>
                      const {'FALTA', 'JUSTIFICADA'}.contains(row['status']),
                )
                .map(
                  (row) => RecordCard(
                    label(row, 'courseName'),
                    icon: Icons.description_outlined,
                    status: StatusLabel(
                      row['status'] == 'JUSTIFICADA'
                          ? 'Justificada'
                          : row['justificationSubmittedAt'] != null
                          ? 'Evidencia enviada'
                          : 'Falta sin justificar',
                      color: row['status'] == 'JUSTIFICADA'
                          ? AppColors.green
                          : AppColors.amber,
                    ),
                    lines: [
                      '${label(row, 'date')} · ${label(row, 'status')}',
                      if (row['justificationSubmittedAt'] != null)
                        'Evidencia enviada: ${localTimestamp(row['justificationSubmittedAt'])}',
                    ],
                    actions: [
                      if (row['status'] == 'FALTA' &&
                          row['justificationSubmittedAt'] == null)
                        TextButton(
                          onPressed: () => editRecord(
                            context,
                            'Justificar falta',
                            [],
                            (_, file) => api.upload(
                              'tutor/attendance/${row['id']}/justification',
                              file!,
                            ),
                            reload: refresh,
                            attach: true,
                            attachmentRequired: true,
                            submit: 'Enviar evidencia',
                          ),
                          child: const Text('Adjuntar evidencia'),
                        ),
                    ],
                  ),
                ),
          ),
        ),
      ],
    ),
  );
}
