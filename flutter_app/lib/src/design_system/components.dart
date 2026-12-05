import 'package:material_ui/material_ui.dart';

import 'app_theme.dart';

class BrandMark extends StatelessWidget {
  const BrandMark({super.key});

  @override
  Widget build(BuildContext context) => Container(
    width: 44,
    height: 44,
    decoration: BoxDecoration(
      color: AppColors.blue,
      borderRadius: BorderRadius.circular(AppRadius.control),
    ),
    child: const Icon(
      Icons.auto_stories_outlined,
      color: Colors.white,
      size: 24,
    ),
  );
}

class SectionHeading extends StatelessWidget {
  const SectionHeading(this.title, {this.trailing, super.key});

  final String title;
  final Widget? trailing;

  @override
  Widget build(BuildContext context) => Padding(
    padding: const EdgeInsets.only(top: AppSpace.md),
    child: Row(
      children: [
        Expanded(
          child: Text(title, style: Theme.of(context).textTheme.titleLarge),
        ),
        ?trailing,
      ],
    ),
  );
}

class WorkspaceHeader extends StatelessWidget {
  const WorkspaceHeader(
    this.title, {
    this.subtitle,
    required this.icon,
    super.key,
  });

  final String title;
  final String? subtitle;
  final IconData icon;

  @override
  Widget build(BuildContext context) => DecoratedBox(
    decoration: BoxDecoration(
      color: AppColors.navy,
      borderRadius: BorderRadius.circular(AppRadius.panel),
    ),
    child: Padding(
      padding: const EdgeInsets.all(AppSpace.xl),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: Theme.of(context).textTheme.headlineMedium
                      ?.copyWith(color: Colors.white),
                ),
                if (subtitle != null) ...[
                  const SizedBox(height: AppSpace.sm),
                  Text(
                    subtitle!,
                    style: const TextStyle(color: Color(0xFFDBEAFE)),
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(width: AppSpace.lg),
          Icon(icon, size: 28, color: const Color(0xFFBFDBFE)),
        ],
      ),
    ),
  );
}

typedef Metric = (String, String, IconData);

class MetricGrid extends StatelessWidget {
  const MetricGrid(this.items, {super.key});
  final List<Metric> items;

  @override
  Widget build(BuildContext context) => LayoutBuilder(
    builder: (context, constraints) {
      final columns = constraints.maxWidth >= 720
          ? 4
          : constraints.maxWidth >= 300
          ? 2
          : 1;
      final width =
          (constraints.maxWidth - AppSpace.md * (columns - 1)) / columns;
      return Wrap(
        spacing: AppSpace.md,
        runSpacing: AppSpace.md,
        children: [
          for (final (title, value, icon) in items)
            SizedBox(
              width: width,
              child: Card(
                child: Padding(
                  padding: const EdgeInsets.all(AppSpace.lg),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Icon(icon, size: 20, color: AppColors.blue),
                      const SizedBox(height: AppSpace.sm),
                      Text(
                        value,
                        style: Theme.of(context).textTheme.headlineMedium,
                      ),
                      Text(title, style: Theme.of(context).textTheme.bodySmall),
                    ],
                  ),
                ),
              ),
            ),
        ],
      );
    },
  );
}

class StatusLabel extends StatelessWidget {
  const StatusLabel(this.label, {this.color = AppColors.blue, super.key});

  final String label;
  final Color color;

  @override
  Widget build(BuildContext context) => Container(
    padding: const EdgeInsets.symmetric(
      horizontal: AppSpace.sm,
      vertical: AppSpace.xs,
    ),
    decoration: BoxDecoration(
      color: color.withValues(alpha: .08),
      borderRadius: BorderRadius.circular(AppRadius.control),
    ),
    child: Text(
      label,
      style: TextStyle(color: color, fontWeight: FontWeight.w700, fontSize: 12),
    ),
  );
}

class ActionRow extends StatelessWidget {
  const ActionRow(
    this.title, {
    required this.icon,
    required this.onTap,
    this.subtitle,
    super.key,
  });

  final String title;
  final String? subtitle;
  final IconData icon;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) => Card(
    clipBehavior: Clip.antiAlias,
    child: ListTile(
      leading: Icon(icon, color: AppColors.blue),
      title: Text(title, style: Theme.of(context).textTheme.titleMedium),
      subtitle: subtitle == null ? null : Text(subtitle!),
      trailing: const Icon(Icons.chevron_right),
      onTap: onTap,
    ),
  );
}

class FeedbackPanel extends StatelessWidget {
  const FeedbackPanel(
    this.message, {
    this.icon = Icons.inbox_outlined,
    this.action,
    this.error = false,
    super.key,
  });

  final String message;
  final IconData icon;
  final Widget? action;
  final bool error;

  @override
  Widget build(BuildContext context) => Semantics(
    liveRegion: true,
    child: DecoratedBox(
      decoration: BoxDecoration(
        color: error
            ? Theme.of(context).colorScheme.errorContainer
            : Colors.white,
        borderRadius: BorderRadius.circular(AppRadius.control),
        border: Border.all(color: AppColors.line),
      ),
      child: Padding(
        padding: const EdgeInsets.all(AppSpace.lg),
        child: Row(
          children: [
            Icon(icon, color: error ? AppColors.red : AppColors.blue),
            const SizedBox(width: AppSpace.md),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    message,
                    style: TextStyle(
                      color: error ? AppColors.red : AppColors.ink,
                    ),
                  ),
                  ?action,
                ],
              ),
            ),
          ],
        ),
      ),
    ),
  );
}
