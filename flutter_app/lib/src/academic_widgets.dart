import 'dart:typed_data';

import 'package:file_picker/file_picker.dart';
import 'package:material_ui/material_ui.dart';

import 'academic_api.dart';
import 'auth_session.dart';
import 'tasklink_api.dart';

import 'package:flutter/foundation.dart';

class DataPanel<T> extends StatefulWidget {
  const DataPanel(this.load, this.builder, {super.key});
  final Future<T> Function() load;
  final Widget Function(BuildContext, T, VoidCallback) builder;

  @override
  State<DataPanel<T>> createState() => _DataPanelState<T>();
}

class _DataPanelState<T> extends State<DataPanel<T>> {
  late Future<T> _data = _load();

  Future<T> _load() => Future.sync(widget.load);

  void _reload() {
    if (mounted) setState(() => _data = _load());
  }

  @override
  Widget build(BuildContext context) => FutureBuilder<T>(
    future: _data,
    builder: (context, snapshot) {
      if (snapshot.connectionState != ConnectionState.done) {
        return const Center(child: CircularProgressIndicator());
      }
      final error = snapshot.error;
      if (error != null) {
        if (kDebugMode) {
          debugPrint('TASKLINK ERROR: $error');
          debugPrint('STACK TRACE: ${snapshot.stackTrace}');
        }
        return Center(
          child: Padding(
            padding: const EdgeInsets.all(20),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  kDebugMode
                      ? '${error.runtimeType}: ${authError(error)}'
                      : authError(error),
                ),
                TextButton(onPressed: _reload, child: const Text('Reintentar')),
              ],
            ),
          ),
        );
      }
      return widget.builder(context, snapshot.requireData, _reload);
    },
  );
}

class PagePanel extends StatefulWidget {
  const PagePanel(this.load, this.items, {this.header = const [], super.key});
  final Future<AcademicPage> Function(int) load;
  final Iterable<Widget> Function(List<Json>, VoidCallback) items;
  final List<Widget> header;

  @override
  State<PagePanel> createState() => _PagePanelState();
}

class _PagePanelState extends State<PagePanel> {
  int _page = 0;

  @override
  Widget build(BuildContext context) => DataPanel(
    key: ValueKey(_page),
    () => widget.load(_page),
    (context, data, reload) => PageBody([
      ...widget.header,
      if (data.items.isEmpty) const EmptyPanel(),
      ...widget.items(data.items, reload),
      if (_page > 0 || data.totalPages > 1)
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            TextButton(
              onPressed: _page > 0 ? () => setState(() => _page--) : null,
              child: const Text('Anterior'),
            ),
            Text('Página ${_page + 1} de ${data.totalPages}'),
            TextButton(
              onPressed: _page + 1 < data.totalPages
                  ? () => setState(() => _page++)
                  : null,
              child: const Text('Siguiente'),
            ),
          ],
        ),
    ]),
  );
}

class PageBody extends StatelessWidget {
  const PageBody(this.children, {this.refresh, super.key});
  final List<Widget> children;
  final VoidCallback? refresh;

  @override
  Widget build(BuildContext context) {
    final onRefresh = refresh;
    final content = ListView(
      physics: onRefresh == null ? null : const AlwaysScrollableScrollPhysics(),
      padding: const EdgeInsets.fromLTRB(16, 12, 16, 30),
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
        ...children,
      ],
    );
    if (onRefresh == null) return content;
    return RefreshIndicator(onRefresh: () async => onRefresh(), child: content);
  }
}

class EmptyPanel extends StatelessWidget {
  const EmptyPanel([this.message = 'Todavía no hay registros.', Key? key])
    : super(key: key);
  final String message;
  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.symmetric(vertical: 16),
    child: Text(message),
  );
}

class RecordCard extends StatelessWidget {
  const RecordCard(
    this.title, {
    this.lines = const [],
    this.actions = const [],
    this.color,
    super.key,
  });
  final String title;
  final List<String> lines;
  final List<Widget> actions;
  final Color? color;

  @override
  Widget build(BuildContext context) => Card(
    child: Padding(
      padding: const EdgeInsets.all(14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            title,
            style: Theme.of(context).textTheme.titleMedium
                ?.copyWith(color: color),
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
        body: screen,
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
    this.number = false,
  });
  final String name;
  final String title;
  final Object? initial;
  final List<Option> options;
  final int max;
  final bool required;
  final bool secret;
  final bool date;
  final bool number;
}

const reasonInput = InputField('reason', 'Motivo obligatorio', max: 1000);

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
  final saved = await showDialog<bool>(
    context: context,
    barrierDismissible: false,
    builder: (_) =>
        _RecordDialog(title, fields, save, attach, attachmentRequired, submit),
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
        onChanged: _working ? null : (value) => _values[field.name] = value,
        validator: (value) =>
            field.required && value == null ? 'Selecciona una opción.' : null,
      );
    }
    return TextFormField(
      initialValue: _values[field.name]?.toString(),
      enabled: !_working,
      obscureText: field.secret,
      decoration: InputDecoration(labelText: field.title),
      keyboardType: field.number ? TextInputType.number : TextInputType.text,
      maxLength: field.max,
      onChanged: (value) => _values[field.name] = field.number
          ? int.tryParse(value)
          : (field.secret ? value : value.trim()),
      validator: (value) {
        final text = value?.trim() ?? '';
        if (field.required && text.isEmpty) return 'Campo obligatorio.';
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
  Widget build(BuildContext context) => PopScope(
    canPop: !_working,
    child: AlertDialog(
      title: Text(widget.title),
      scrollable: true,
      content: Form(
        key: _form,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            for (final field in widget.fields) _input(field),
            if (widget.attach)
              Wrap(
                children: [
                  TextButton.icon(
                    onPressed: _working ? null : () => _selectFile(false),
                    icon: const Icon(Icons.attach_file),
                    label: const Text('Archivo'),
                  ),
                  TextButton.icon(
                    onPressed: _working ? null : () => _selectFile(true),
                    icon: const Icon(Icons.photo),
                    label: const Text('Foto'),
                  ),
                  if (_file != null && !widget.attachmentRequired)
                    TextButton(
                      onPressed: _working
                          ? null
                          : () => setState(() => _file = null),
                      child: const Text('Quitar'),
                    ),
                ],
              ),
            if (_file != null) Text(_file!.name),
            if (_error != null)
              Text(
                _error!,
                style: TextStyle(color: Theme.of(context).colorScheme.error),
              ),
          ],
        ),
      ),
      actions: [
        TextButton(
          onPressed: _working ? null : () => Navigator.of(context).pop(),
          child: const Text('Cancelar'),
        ),
        FilledButton(
          onPressed: _working ? null : _save,
          child: Text(_working ? 'Enviando…' : widget.submit),
        ),
      ],
    ),
  );
}

Option option(Json row, String key, String name) => (row[key] as Object, name);

List<Option> accountOptions(List<Json> items, [String id = 'uid']) =>
    items.map((row) => option(row, id, accountName(row))).toList();
