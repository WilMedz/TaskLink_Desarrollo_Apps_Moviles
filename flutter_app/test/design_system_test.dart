import 'dart:async';

import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:tasklink_flutter/src/academic_widgets.dart';
import 'package:tasklink_flutter/src/academic_api.dart';
import 'package:tasklink_flutter/src/design_system/app_theme.dart';
import 'package:tasklink_flutter/src/design_system/components.dart';
import 'package:tasklink_flutter/src/design_system/brand_artwork.dart';
import 'package:tasklink_flutter/src/login_page.dart';
import 'package:tasklink_flutter/src/tasklink_api.dart';

Widget app(Widget body) => MaterialApp(
  theme: taskLinkTheme(),
  home: Scaffold(body: body),
);

Widget dashboard({double scale = 1}) => MediaQuery(
  data: MediaQueryData(textScaler: TextScaler.linear(scale)),
  child: const PageBody([
    WorkspaceHeader(
      'Administración',
      subtitle: 'Institución Educativa Rey Josías',
      icon: Icons.admin_panel_settings_outlined,
    ),
    SectionHeading('Organización académica'),
    MetricGrid([
      ('Cursos', '12', Icons.menu_book_outlined),
      ('Asignaciones docentes', '23', Icons.assignment_ind_outlined),
      ('Matrículas', '124', Icons.school_outlined),
      ('Secciones', '8', Icons.groups_outlined),
    ]),
    RecordCard(
      'Cuenta de demostración',
      icon: Icons.person_outline,
      status: StatusLabel('Activa', color: AppColors.green),
      lines: ['Docente'],
    ),
  ]),
);

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  setUpAll(() async {
    final inter = FontLoader('Inter')
      ..addFont(rootBundle.load('assets/fonts/Inter.ttf'));
    await inter.load();
    final icons = FontLoader('MaterialIcons')
      ..addFont(rootBundle.load('fonts/MaterialIcons-Regular.otf'));
    await icons.load();
  });
  testWidgets('acceso con marca original a 393 dp', (tester) async {
    await tester.binding.setSurfaceSize(const Size(393, 780));
    addTearDown(() => tester.binding.setSurfaceSize(null));
    await tester.pumpWidget(
      MaterialApp(
        theme: taskLinkTheme(),
        home: LoginPage(busy: false, error: null, onSignIn: (_, _) async {}),
      ),
    );
    await tester.runAsync(
      () => precacheImage(
        ResizeImage.resizeIfNeeded(
          1440,
          null,
          const AssetImage(BrandAssets.horizontal),
        ),
        tester.element(find.byType(LoginPage)),
      ),
    );
    await tester.pumpAndSettle();
    expect(tester.testTextInput.isVisible, isFalse);
    await expectLater(
      find.byType(Scaffold),
      matchesGoldenFile('goldens/login_393.png'),
    );
  });

  testWidgets(
    'el formulario se desplaza con teclado abierto y puede reintentar',
    (tester) async {
      await tester.binding.setSurfaceSize(const Size(320, 650));
      addTearDown(() => tester.binding.setSurfaceSize(null));
      var retries = 0;
      await tester.pumpWidget(
        MaterialApp(
          theme: taskLinkTheme(),
          home: LoginPage(
            busy: false,
            error: 'No pudimos conectar con el servidor de TaskLink.',
            connectionIssue: true,
            onSignIn: (_, _) async {},
            onRetrySession: () async {
              retries++;
            },
          ),
        ),
      );
      expect(tester.testTextInput.isVisible, isFalse);
      await tester.ensureVisible(find.byType(TextFormField).first);
      await tester.tap(find.byType(TextFormField).first);
      await tester.pump();
      expect(tester.testTextInput.isVisible, isTrue);
      tester.view.viewInsets = const FakeViewPadding(bottom: 300);
      addTearDown(tester.view.resetViewInsets);
      await tester.pumpAndSettle();
      final retry = find.text('Reintentar conexión de la sesión');
      await tester.ensureVisible(retry);
      await tester.tap(retry);
      await tester.pumpAndSettle();
      expect(retries, 1);
      expect(tester.takeException(), isNull);
    },
  );

  for (final width in [320.0, 360.0, 393.0, 430.0, 600.0, 840.0]) {
    testWidgets('panel legible a ${width.toInt()} dp y texto al 150 %', (
      tester,
    ) async {
      await tester.binding.setSurfaceSize(Size(width, 740));
      addTearDown(() => tester.binding.setSurfaceSize(null));
      await tester.pumpWidget(app(dashboard(scale: 1.5)));
      expect(find.text('Administración'), findsOneWidget);
      expect(find.text('Asignaciones docentes'), findsOneWidget);
      expect(tester.takeException(), isNull);
    });
  }

  testWidgets('panel institucional a 840 dp', (tester) async {
    await tester.binding.setSurfaceSize(const Size(840, 740));
    addTearDown(() => tester.binding.setSurfaceSize(null));
    await tester.pumpWidget(app(dashboard()));
    await expectLater(
      find.byType(Scaffold),
      matchesGoldenFile('goldens/dashboard_840.png'),
    );
  });

  testWidgets('la búsqueda local conserva la paginación remota', (
    tester,
  ) async {
    await tester.pumpWidget(
      app(
        PagePanel(
          (page) async => AcademicPage([
            {'name': page == 0 ? 'Ana' : 'Luis'},
          ], 2),
          (items, _) => items.map((row) => Text(row['name'] as String)),
          searchText: (row) => row['name'] as String,
        ),
      ),
    );
    await tester.pumpAndSettle();
    await tester.enterText(find.byType(TextField), 'Luis');
    await tester.pumpAndSettle();
    expect(find.text('No hay coincidencias en esta página.'), findsOneWidget);
    await tester.tap(find.byTooltip('Página siguiente'));
    await tester.pumpAndSettle();
    expect(find.text('Luis'), findsOneWidget);
    expect(find.text('2 de 2'), findsOneWidget);
  });

  testWidgets('panel institucional a 393 dp', (tester) async {
    await tester.binding.setSurfaceSize(const Size(393, 740));
    addTearDown(() => tester.binding.setSurfaceSize(null));
    await tester.pumpWidget(app(dashboard()));
    await expectLater(
      find.byType(Scaffold),
      matchesGoldenFile('goldens/dashboard_393.png'),
    );
  });

  testWidgets('las subpantallas permiten volver al módulo de origen', (
    tester,
  ) async {
    await tester.pumpWidget(
      app(
        Builder(
          builder: (context) => PageBody([
            ActionRow(
              'Abrir detalle',
              icon: Icons.receipt_long_outlined,
              onTap: () => openScreen(
                context,
                'Detalle',
                const PageBody([Text('Entrega registrada')]),
              ),
            ),
          ]),
        ),
      ),
    );
    await tester.tap(find.text('Abrir detalle'));
    await tester.pumpAndSettle();
    expect(find.text('Entrega registrada'), findsOneWidget);
    await tester.pageBack();
    await tester.pumpAndSettle();
    expect(find.text('Abrir detalle'), findsOneWidget);
  });

  testWidgets('el formulario valida campos y espera al servidor', (
    tester,
  ) async {
    final pending = Completer<Object?>();
    var submissions = 0;
    await tester.pumpWidget(
      app(
        Builder(
          builder: (context) => TextButton(
            onPressed: () => editRecord(
              context,
              'Editar curso',
              [const InputField('name', 'Nombre')],
              (values, file) {
                submissions++;
                expect(values['name'], 'Matemática');
                return pending.future;
              },
            ),
            child: const Text('Editar'),
          ),
        ),
      ),
    );
    await tester.tap(find.text('Editar'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Guardar'));
    await tester.pumpAndSettle();
    expect(find.text('Campo obligatorio.'), findsOneWidget);
    await tester.enterText(find.byType(TextFormField), 'Matemática');
    await tester.tap(find.text('Guardar'));
    await tester.pump();
    expect(find.text('Enviando…'), findsOneWidget);
    expect(find.text('Operación completada.'), findsNothing);
    expect(submissions, 1);
    pending.complete(null);
    await tester.pumpAndSettle();
    expect(find.text('Operación completada.'), findsOneWidget);
  });

  testWidgets('la actualización espera y un 403 retira los datos', (
    tester,
  ) async {
    final pending = Completer<String>();
    var calls = 0;
    await tester.pumpWidget(
      app(
        DataPanel(
          () => calls++ == 0
              ? Future.value('Registro académico')
              : pending.future,
          (context, data, reload) => PageBody([Text(data)], refresh: reload),
        ),
      ),
    );
    await tester.pumpAndSettle();
    final indicator = tester.state<RefreshIndicatorState>(
      find.byType(RefreshIndicator),
    );
    unawaited(indicator.show());
    await tester.pump();
    await tester.pump(const Duration(milliseconds: 400));
    expect(calls, 2);
    expect(find.byType(LinearProgressIndicator), findsOneWidget);
    pending.completeError(
      const TaskLinkException('Acceso denegado', statusCode: 403),
    );
    await tester.pumpAndSettle();
    expect(find.text('Registro académico'), findsNothing);
    expect(find.text('Acceso denegado'), findsOneWidget);
  });
}
