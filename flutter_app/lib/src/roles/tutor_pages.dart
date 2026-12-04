import 'package:material_ui/material_ui.dart';

import '../academic_api.dart';
import '../academic_widgets.dart';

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
              ? ListTile(title: Text(accountName(child)))
              : DropdownButtonFormField<String>(
                  initialValue: child['studentUid'] as String,
                  isExpanded: true,
                  decoration: const InputDecoration(
                    labelText: 'Selecciona a tu hijo',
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
                RecordCard(
                  'Asistencia y convivencia',
                  lines: [
                    'Tardanzas: ${label(data, 'tardanzas')}',
                    'Faltas: ${label(data, 'faltas')} · Justificadas: ${label(data, 'justificadas')}',
                    'Incidencias: ${label(data, 'incidencias')}',
                  ],
                ),
                RecordCard(
                  'Notas y progreso',
                  lines: [
                    'Promedio: ${label(data, 'promedio', 'Pendiente')}',
                    'Entregas calificadas: ${label(data, 'entregasCalificadas')}',
                    'Tareas entregadas: ${label(progress, 'tareasEntregadas')} de ${label(progress, 'tareasPublicadas')}',
                    'Pendientes: ${label(progress, 'tareasPendientes')}',
                  ],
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
            lines: [
              label(row, 'message'),
              localTimestamp(row['sentAt']),
              if (row['readAt'] != null)
                'Leído: ${localTimestamp(row['readAt'])}',
            ],
            actions: [
              if (row['readAt'] == null)
                TextButton(
                  onPressed: () => runAction(
                    context,
                    () => api.write('PUT', 'tutor/notices/${row['id']}/read'),
                    reload: refresh,
                    success: 'Lectura confirmada.',
                  ),
                  child: const Text('Confirmar lectura'),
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
          const ListTile(title: Text('Avisos del docente')),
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
