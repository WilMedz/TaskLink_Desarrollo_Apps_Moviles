import 'dart:typed_data';

import 'package:file_picker/file_picker.dart';
import 'package:material_ui/material_ui.dart';

import 'academic_api.dart';
import 'auth_session.dart';
import 'tasklink_api.dart';

import 'design_system/app_theme.dart';
import 'design_system/components.dart';

class DataPanel<T> extends StatefulWidget {
  const DataPanel(this.load, this.builder, {super.key});
  final Future<T> Function() load;
  final Widget Function(BuildContext, T, Future<void> Function()) builder;

  @override
  State<DataPanel<T>> createState() => _DataPanelState<T>();
}

class _DataPanelState<T> extends State<DataPanel<T>> {
  late Future<T> _data = _load();

  Future<T> _load() => Future.sync(widget.load);

  Future<void>? _refreshing;

  Future<void> _reload() => _refreshing ??= _refresh();

  Future<void> _refresh() async {
    final request = _load();
    if (mounted) {
      setState(() {
        _data = request;
      });
    }
    try {
      await request;
    } on Object {
      // The FutureBuilder renders the request error.
    } finally {
      _refreshing = null;
    }
  }

  @override
  Widget build(BuildContext context) => FutureBuilder<T>(
    future: _data,
    builder: (context, snapshot) {
      final pending = snapshot.connectionState != ConnectionState.done;
      if (pending && !snapshot.hasData) {
        return const Center(
          child: CircularProgressIndicator(semanticsLabel: 'Cargando datos'),
        );
      }
      if (!pending && snapshot.hasError) {
        final error = snapshot.error!;
        final denied = error is TaskLinkException && error.accessDenied;
        return PageBody([
          FeedbackPanel(
            authError(error),
            error: true,
            icon: denied ? Icons.lock_outline : Icons.error_outline,
            action: TextButton(
              onPressed: _reload,
              child: const Text('Reintentar'),
            ),
          ),
        ]);
      }
      return Stack(
        children: [
          Positioned.fill(
            child: widget.builder(context, snapshot.requireData, _reload),
          ),
          if (pending)
            const Positioned(
              top: 0,
              left: 0,
              right: 0,
              child: LinearProgressIndicator(
                semanticsLabel: 'Actualizando datos',
              ),
            ),
        ],
      );
    },
  );
}

class PagePanel extends StatefulWidget {
  const PagePanel(
    this.load,
    this.items, {
    this.header = const [],
    this.searchText,
    super.key,
  });
  final Future<AcademicPage> Function(int) load;
  final Iterable<Widget> Function(List<Json>, VoidCallback) items;
  final List<Widget> header;
  final String Function(Json)? searchText;

  @override
  State<PagePanel> createState() => _PagePanelState();
}

class _PagePanelState extends State<PagePanel> {
  int _page = 0;
  String _query = '';

  @override
  Widget build(BuildContext context) => DataPanel(
    key: ValueKey(_page),
    () => widget.load(_page),
    (context, data, reload) {
      final searchText = widget.searchText;
      final visible = searchText == null || _query.isEmpty
          ? data.items
          : data.items
                .where(
                  (item) => searchText(item).toLowerCase().contains(_query),
                )
                .toList();
      return PageBody([
        ...widget.header,
        if (searchText != null)
          TextField(
            decoration: const InputDecoration(
              labelText: 'Buscar en esta página',
              prefixIcon: Icon(Icons.search),
            ),
            onChanged: (value) =>
                setState(() => _query = value.trim().toLowerCase()),
          ),
        if (visible.isEmpty)
          EmptyPanel(
            _query.isEmpty
                ? 'Todavía no hay registros.'
                : 'No hay coincidencias en esta página.',
          ),
        ...widget.items(visible, reload),
        if (_page > 0 || data.totalPages > 1)
          Card(
            child: Padding(
              padding: const EdgeInsets.all(AppSpace.sm),
              child: Row(
                children: [
                  IconButton(
                    tooltip: 'Página anterior',
                    onPressed: _page > 0 ? () => _goTo(_page - 1) : null,
                    icon: const Icon(Icons.chevron_left),
                  ),
                  Expanded(
                    child: Text(
                      data.totalPages == 0
                          ? 'Sin páginas'
                          : '${_page + 1} de ${data.totalPages}',
                      textAlign: TextAlign.center,
                    ),
                  ),
                  IconButton(
                    tooltip: 'Página siguiente',
                    onPressed: _page + 1 < data.totalPages
                        ? () => _goTo(_page + 1)
                        : null,
                    icon: const Icon(Icons.chevron_right),
                  ),
                ],
              ),
            ),
          ),
      ], refresh: reload);
    },
  );

  void _goTo(int page) => setState(() {
    _page = page;
    _query = '';
  });
}

class PageBody extends StatelessWidget {
  const PageBody(this.children, {this.refresh, super.key});
  final List<Widget> children;
  final Future<void> Function()? refresh;

  @override
  Widget build(BuildContext context) {
    final onRefresh = refresh;
    final content = ListView(
      physics: onRefresh == null ? null : const AlwaysScrollableScrollPhysics(),
      padding: const EdgeInsets.fromLTRB(
        AppSpace.lg,
        AppSpace.lg,
        AppSpace.lg,
        AppSpace.xxl,
      ),
      children: [
        if (onRefresh != null)
          Align(
            alignment: AlignmentDirectional.centerEnd,
            child: TextButton.icon(
              onPressed: onRefresh,
              icon: const Icon(Icons.refresh),
              label: const Text('Actualizar'),
            ),
          ),
        for (final child in children)
          Padding(
            padding: const EdgeInsets.only(bottom: AppSpace.md),
            child: child,
          ),
      ],
    );
    return Center(
      child: ConstrainedBox(
        constraints: const BoxConstraints(maxWidth: 920),
        child: onRefresh == null
            ? content
            : RefreshIndicator(onRefresh: onRefresh, child: content),
      ),
    );
  }
}

class EmptyPanel extends StatelessWidget {
  const EmptyPanel([this.message = 'Todavía no hay registros.', Key? key])
    : super(key: key);
  final String message;
  @override
  Widget build(BuildContext context) => FeedbackPanel(message);
}

class RecordCard extends StatelessWidget {
  const RecordCard(
    this.title, {
    this.lines = const [],
    this.actions = const [],
    this.color,
    this.icon,
    this.status,
    super.key,
  });
  final String title;
  final List<String> lines;
  final List<Widget> actions;
  final Color? color;
  final IconData? icon;
  final Widget? status;

  @override
  Widget build(BuildContext context) => Card(
    child: Padding(
      padding: const EdgeInsets.all(AppSpace.lg),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              if (icon != null) ...[
                Icon(icon, color: color ?? AppColors.blue, size: 22),
                const SizedBox(width: AppSpace.md),
              ],
              Expanded(
                child: Text(
                  title,
                  style: Theme.of(context).textTheme.titleMedium,
                ),
              ),
            ],
          ),
          if (status != null)
            Padding(
              padding: const EdgeInsets.only(top: AppSpace.sm),
              child: status!,
            ),
          for (final line in lines.where((line) => line.isNotEmpty))
            Padding(padding: const EdgeInsets.only(top: 4), child: Text(line)),
          if (actions.isNotEmpty) Wrap(spacing: 8, children: actions),
        ],
      ),
    ),
  );
}

void openScreen(BuildContext context, String title, Widget screen) {
  Navigator.of(context).push(
    MaterialPageRoute<void>(
      builder: (_) => Scaffold(
        appBar: AppBar(title: Text(title)),
        body: SafeArea(top: false, child: screen),
      ),
    ),
  );
}

void feedback(BuildContext context, String message) {
  ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(message)));
}

Future<void> runAction(
  BuildContext context,
  Future<Object?> Function() action, {
  VoidCallback? reload,
  String success = 'Cambios guardados.',
}) async {
  try {
    await action();
    if (!context.mounted) return;
    reload?.call();
    feedback(context, success);
  } on Exception catch (error) {
    if (context.mounted) feedback(context, authError(error));
  }
}

Future<UploadFile?> chooseFile({bool photo = false}) async {
  final file = await FilePicker.pickFile(
    type: photo ? FileType.image : FileType.any,
  );
  if (file == null) return null;
  const maxBytes = 10 * 1024 * 1024;
  if ((await file.length() ?? 0) > maxBytes) {
    throw const TaskLinkException('El archivo debe pesar como máximo 10 MB.');
  }
  final data = BytesBuilder(copy: false);
  await for (final chunk in file.readAsByteStream()) {
    if (data.length + chunk.length > maxBytes) {
      throw const TaskLinkException('El archivo debe pesar como máximo 10 MB.');
    }
    data.add(chunk);
  }
  if (data.isEmpty) {
    throw const TaskLinkException('Selecciona un archivo que se pueda leer.');
  }
  return UploadFile(file.name, data.takeBytes());
}

Future<void> saveDownload(
  BuildContext context,
  AcademicApi api,
  String path,
  String name,
) async {
  try {
    final bytes = await api.download(path);
    if (!context.mounted) return;
    final destination = await FilePicker.saveFile(
      dialogTitle: 'Guardar archivo',
      fileName: name.split(RegExp(r'[/\\]')).last,
      bytes: bytes,
    );
    if (destination != null && context.mounted) {
      feedback(context, 'Archivo guardado.');
    }
  } on Exception catch (error) {
    if (context.mounted) feedback(context, authError(error));
  }
}

typedef Option = (Object value, String name);

class InputField {
  const InputField(
    this.name,
    this.title, {
    this.required = true,
    this.initial,
    this.options = const [],
    this.max = 120,
    this.secret = false,
    this.date = false,
    this.time = false,
    this.number = false,
    this.enabled = true,
    this.multiline = false,
  });
  final String name;
  final String title;
  final Object? initial;
  final List<Option> options;
  final int max;
  final bool required;
  final bool secret;
  final bool date;
  final bool time;
  final bool number;
  final bool enabled;
  final bool multiline;
}

const reasonInput = InputField(
  'reason',
  'Motivo obligatorio (1–1000 caracteres)',
  max: 1000,
);

Future<void> editRecord(
  BuildContext context,
  String title,
  List<InputField> fields,
  Future<Object?> Function(Json, UploadFile?) save, {
  VoidCallback? reload,
  bool attach = false,
  bool attachmentRequired = false,
  String submit = 'Guardar',
}) async {
  final form = _RecordDialog(
    title,
    fields,
    save,
    attach,
    attachmentRequired,
    submit,
  );
  final saved = fields.length >= 4
      ? await showModalBottomSheet<bool>(
          context: context,
          isScrollControlled: true,
          useSafeArea: true,
          isDismissible: false,
          enableDrag: false,
          builder: (_) => form,
        )
      : await showDialog<bool>(
          context: context,
          barrierDismissible: false,
          builder: (_) => form,
        );
  if (saved == true && context.mounted) {
    reload?.call();
    feedback(context, 'Operación completada.');
  }
}

class _RecordDialog extends StatefulWidget {
  const _RecordDialog(
    this.title,
    this.fields,
    this.save,
    this.attach,
    this.attachmentRequired,
    this.submit,
  );
  final String title;
  final List<InputField> fields;
  final Future<Object?> Function(Json, UploadFile?) save;
  final bool attach;
  final bool attachmentRequired;
  final String submit;

  @override
  State<_RecordDialog> createState() => _RecordDialogState();
}

class _RecordDialogState extends State<_RecordDialog> {
  final _form = GlobalKey<FormState>();
  late final Json _values = {for (final f in widget.fields) f.name: f.initial};
  UploadFile? _file;
  String? _error;
  bool _working = false;

  Future<void> _selectFile(bool photo) async {
    try {
      final file = await chooseFile(photo: photo);
      if (mounted && file != null) {
        setState(() {
          _file = file;
          _error = null;
        });
      }
    } on Exception catch (error) {
      if (mounted) setState(() => _error = authError(error));
    }
  }

  Future<void> _save() async {
    if (_working || !_form.currentState!.validate()) return;
    if (widget.attachmentRequired && _file == null) {
      setState(() => _error = 'Adjunta una foto o un archivo.');
      return;
    }
    setState(() {
      _working = true;
      _error = null;
    });
    try {
      await widget.save(Map<String, dynamic>.of(_values), _file);
      if (mounted) Navigator.of(context).pop(true);
    } on Exception catch (error) {
      if (mounted) {
        setState(() {
          _working = false;
          _error = authError(error);
        });
      }
    }
  }

  Future<void> _pickDate(InputField field) async {
    final now = DateTime.now();
    final current = DateTime.tryParse(_values[field.name]?.toString() ?? '');
    final first = DateTime(1900);
    final last = DateTime(2200);
    final date = await showDatePicker(
      context: context,
      firstDate: first,
      lastDate: last,
      initialDate:
          current != null && !current.isBefore(first) && !current.isAfter(last)
          ? current
          : now,
    );
    if (mounted && date != null) {
      setState(() => _values[field.name] = dayIso(date));
    }
  }

  Future<void> _pickTime(InputField field) async {
    final parts = (_values[field.name]?.toString() ?? '').split(':');
    final hour = parts.isEmpty ? null : int.tryParse(parts.first);
    final minute = parts.length < 2 ? null : int.tryParse(parts[1]);
    final time = await showTimePicker(
      context: context,
      initialTime:
          hour != null &&
              minute != null &&
              hour >= 0 &&
              hour < 24 &&
              minute >= 0 &&
              minute < 60
          ? TimeOfDay(hour: hour, minute: minute)
          : TimeOfDay.now(),
    );
    if (mounted && time != null) {
      setState(
        () => _values[field.name] =
            '${time.hour.toString().padLeft(2, '0')}:${time.minute.toString().padLeft(2, '0')}',
      );
    }
  }

  Widget _input(InputField field) {
    if (field.options.isNotEmpty) {
      return DropdownButtonFormField<Object>(
        initialValue: field.options.any((o) => o.$1 == _values[field.name])
            ? _values[field.name]
            : null,
        isExpanded: true,
        decoration: InputDecoration(labelText: field.title),
        items: field.options
            .map(
              (o) => DropdownMenuItem(
                value: o.$1,
                child: Text(o.$2, overflow: TextOverflow.ellipsis),
              ),
            )
            .toList(),
        onChanged: _working || !field.enabled
            ? null
            : (value) => _values[field.name] = value,
        validator: (value) =>
            field.required && value == null ? 'Selecciona una opción.' : null,
      );
    }
    return TextFormField(
      key: field.date || field.time
          ? ValueKey((field.name, _values[field.name]))
          : null,
      initialValue: _values[field.name]?.toString(),
      readOnly: field.date || field.time,
      enabled: !_working && field.enabled,
      obscureText: field.secret,
      onTap: _working || !field.enabled
          ? null
          : field.date
          ? () => _pickDate(field)
          : field.time
          ? () => _pickTime(field)
          : null,
      decoration: InputDecoration(
        labelText: field.title,
        suffixIcon: field.date
            ? const Icon(Icons.calendar_today_outlined)
            : field.time
            ? const Icon(Icons.schedule_outlined)
            : null,
      ),
      keyboardType: field.number ? TextInputType.number : TextInputType.text,
      minLines: field.multiline ? 2 : 1,
      maxLines: field.multiline ? 4 : 1,
      maxLength: field.max,
      onChanged: (value) => _values[field.name] = field.number
          ? int.tryParse(value)
          : (field.secret ? value : value.trim()),
      validator: (value) {
        final text = value?.trim() ?? '';
        if (field.required && text.isEmpty) {
          return field.name == 'reason'
              ? 'El motivo es obligatorio (1–1000 caracteres).'
              : field.name == 'guardianReply'
              ? 'Escribe tu respuesta o comentario para el docente.'
              : 'Campo obligatorio.';
        }
        if (field.number && text.isNotEmpty && int.tryParse(text) == null) {
          return 'Escribe un número entero.';
        }
        if (field.date && text.isNotEmpty) {
          final date = DateTime.tryParse(text);
          if (date == null || dayIso(date) != text) return 'Usa AAAA-MM-DD.';
        }
        return null;
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final content = Form(
      key: _form,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        mainAxisSize: MainAxisSize.min,
        children: [
          for (final field in widget.fields)
            Padding(
              padding: const EdgeInsets.only(bottom: AppSpace.md),
              child: _input(field),
            ),
          if (widget.attach) ...[
            SectionHeading(
              widget.attachmentRequired
                  ? 'Archivo obligatorio'
                  : 'Adjunto opcional',
            ),
            Wrap(
              spacing: AppSpace.sm,
              children: [
                OutlinedButton.icon(
                  onPressed: _working ? null : () => _selectFile(false),
                  icon: const Icon(Icons.attach_file),
                  label: const Text('Archivo'),
                ),
                OutlinedButton.icon(
                  onPressed: _working ? null : () => _selectFile(true),
                  icon: const Icon(Icons.photo_outlined),
                  label: const Text('Foto'),
                ),
              ],
            ),
            if (_file case final file?)
              Padding(
                padding: const EdgeInsets.only(top: AppSpace.md),
                child: FeedbackPanel(
                  file.name,
                  icon: Icons.description_outlined,
                  action: TextButton(
                    onPressed: _working
                        ? null
                        : () => setState(() => _file = null),
                    child: const Text('Quitar archivo'),
                  ),
                ),
              ),
          ],
          if (_error case final error?)
            FeedbackPanel(error, error: true, icon: Icons.error_outline),
          if (_working)
            const LinearProgressIndicator(semanticsLabel: 'Guardando'),
        ],
      ),
    );
    final actions = [
      TextButton(
        onPressed: _working ? null : () => Navigator.of(context).pop(),
        child: const Text('Cancelar'),
      ),
      FilledButton(
        onPressed: _working ? null : _save,
        style: widget.submit == 'Eliminar'
            ? FilledButton.styleFrom(
                backgroundColor: AppColors.red,
                foregroundColor: Colors.white,
              )
            : null,
        child: Text(_working ? 'Enviando…' : widget.submit),
      ),
    ];
    final title = Text(widget.title, style: theme.textTheme.titleLarge);
    return PopScope(
      canPop: !_working,
      child: widget.fields.length < 4
          ? AlertDialog(
              insetPadding: const EdgeInsets.all(AppSpace.lg),
              title: title,
              scrollable: true,
              content: content,
              actions: actions,
            )
          : Padding(
              padding: EdgeInsets.only(
                bottom: MediaQuery.viewInsetsOf(context).bottom,
              ),
              child: SafeArea(
                top: false,
                child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 600),
                  child: SingleChildScrollView(
                    padding: const EdgeInsets.all(AppSpace.xl),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        title,
                        const SizedBox(height: AppSpace.xl),
                        content,
                        const SizedBox(height: AppSpace.lg),
                        Wrap(
                          alignment: WrapAlignment.end,
                          spacing: AppSpace.sm,
                          children: actions,
                        ),
                      ],
                    ),
                  ),
                ),
              ),
            ),
    );
  }
}

Option option(Json row, String key, String name) => (row[key] as Object, name);

List<Option> accountOptions(List<Json> items, [String id = 'uid']) =>
    items.map((row) => option(row, id, accountName(row))).toList();
