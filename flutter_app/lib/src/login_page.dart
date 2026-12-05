import 'package:material_ui/material_ui.dart';

import 'design_system/app_theme.dart';
import 'design_system/brand_artwork.dart';
import 'design_system/components.dart';

class LoginPage extends StatefulWidget {
  const LoginPage({
    required this.busy,
    required this.error,
    required this.onSignIn,
    this.onRetrySession,
    this.connectionIssue = false,
    super.key,
  });

  final bool busy;
  final String? error;
  final bool connectionIssue;
  final Future<void> Function(String, String) onSignIn;
  final Future<void> Function()? onRetrySession;

  @override
  State<LoginPage> createState() => _LoginPageState();
}

class _LoginPageState extends State<LoginPage> {
  final _form = GlobalKey<FormState>();
  final _email = TextEditingController();
  final _password = TextEditingController();
  bool _hidePassword = true;

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    super.dispose();
  }

  void _submit() {
    if (!widget.busy && _form.currentState!.validate()) {
      FocusScope.of(context).unfocus();
      widget.onSignIn(_email.text.trim(), _password.text);
    }
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final retry = widget.onRetrySession;
    return Scaffold(
      backgroundColor: AppColors.brandPaper,
      body: SafeArea(
        child: LayoutBuilder(
          builder: (context, viewport) => SingleChildScrollView(
            keyboardDismissBehavior: ScrollViewKeyboardDismissBehavior.onDrag,
            child: ConstrainedBox(
              constraints: BoxConstraints(minHeight: viewport.maxHeight),
              child: Center(
                child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 460),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(
                      horizontal: AppSpace.xl,
                      vertical: AppSpace.lg,
                    ),
                    child: AutofillGroup(
                      child: Form(
                        key: _form,
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.stretch,
                          children: [
                            BrandArtwork.horizontal(
                              height: viewport.maxHeight < 480 ? 116 : 180,
                            ),
                            Text(
                              BrandAssets.institution,
                              textAlign: TextAlign.center,
                              style: theme.textTheme.bodyMedium?.copyWith(
                                color: AppColors.muted,
                              ),
                            ),
                            const SizedBox(height: AppSpace.xxl),
                            Semantics(
                              header: true,
                              child: Text(
                                'Inicia sesión',
                                style: theme.textTheme.headlineMedium,
                              ),
                            ),
                            const SizedBox(height: AppSpace.xs),
                            Text(
                              'Accede con tu cuenta institucional.',
                              style: theme.textTheme.bodyMedium,
                            ),
                            const SizedBox(height: AppSpace.xl),
                            TextFormField(
                              controller: _email,
                              keyboardType: TextInputType.emailAddress,
                              textInputAction: TextInputAction.next,
                              autofillHints: const [AutofillHints.email],
                              enabled: !widget.busy,
                              decoration: const InputDecoration(
                                labelText: 'Correo institucional',
                                prefixIcon: Icon(Icons.alternate_email),
                              ),
                              validator: (value) =>
                                  (value ?? '').trim().contains('@')
                                  ? null
                                  : 'Ingresa tu correo institucional.',
                            ),
                            const SizedBox(height: AppSpace.md),
                            TextFormField(
                              controller: _password,
                              obscureText: _hidePassword,
                              autofillHints: const [AutofillHints.password],
                              textInputAction: TextInputAction.done,
                              onFieldSubmitted: (_) => _submit(),
                              enabled: !widget.busy,
                              decoration: InputDecoration(
                                labelText: 'Contraseña',
                                prefixIcon: const Icon(Icons.lock_outline),
                                suffixIcon: IconButton(
                                  tooltip: _hidePassword
                                      ? 'Mostrar contraseña'
                                      : 'Ocultar contraseña',
                                  onPressed: () => setState(
                                    () => _hidePassword = !_hidePassword,
                                  ),
                                  icon: Icon(
                                    _hidePassword
                                        ? Icons.visibility_outlined
                                        : Icons.visibility_off_outlined,
                                  ),
                                ),
                              ),
                              validator: (value) => (value ?? '').isEmpty
                                  ? 'Ingresa tu contraseña.'
                                  : null,
                            ),
                            if (widget.error case final error?) ...[
                              const SizedBox(height: AppSpace.lg),
                              FeedbackPanel(
                                error,
                                error: true,
                                icon: widget.connectionIssue
                                    ? Icons.cloud_off_outlined
                                    : Icons.error_outline,
                              ),
                            ],
                            const SizedBox(height: AppSpace.xl),
                            FilledButton(
                              onPressed: widget.busy ? null : _submit,
                              child: Text(
                                widget.busy
                                    ? 'Ingresando…'
                                    : (widget.connectionIssue && retry == null
                                          ? 'Reintentar inicio de sesión'
                                          : 'Iniciar sesión'),
                              ),
                            ),
                            if (widget.busy) ...[
                              const SizedBox(height: AppSpace.md),
                              const LinearProgressIndicator(
                                semanticsLabel: 'Autenticando',
                              ),
                            ],
                            if (retry != null)
                              TextButton.icon(
                                onPressed: widget.busy ? null : retry,
                                icon: const Icon(Icons.refresh),
                                label: const Text(
                                  'Reintentar conexión de la sesión',
                                ),
                              ),
                          ],
                        ),
                      ),
                    ),
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
