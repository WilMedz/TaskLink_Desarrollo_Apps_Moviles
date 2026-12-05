import 'package:material_ui/material_ui.dart';

abstract final class AppColors {
  static const navy = Color(0xFF06234F);
  static const blue = Color(0xFF005BEA);
  static const accent = Color(0xFF1495E8);
  static const brandPaper = Color(0xFFFDFDFE);
  static const canvas = Color(0xFFF1F5F9);
  static const ink = Color(0xFF172033);
  static const muted = Color(0xFF59697F);
  static const line = Color(0xFFE2E8F0);
  static const tint = Color(0xFFEAF3FF);
  static const green = Color(0xFF087451);
  static const amber = Color(0xFF92400E);
  static const red = Color(0xFFB91C1C);
}

abstract final class AppSpace {
  static const xs = 4.0;
  static const sm = 8.0;
  static const md = 12.0;
  static const lg = 16.0;
  static const xl = 24.0;
  static const xxl = 32.0;
}

abstract final class AppRadius {
  static const control = 12.0;
  static const panel = 16.0;
}

ThemeData taskLinkTheme() {
  const scheme = ColorScheme.light(
    primary: AppColors.blue,
    primaryContainer: AppColors.tint,
    onPrimaryContainer: AppColors.navy,
    secondary: AppColors.navy,
    secondaryContainer: AppColors.tint,
    onSecondaryContainer: AppColors.navy,
    tertiary: AppColors.amber,
    tertiaryContainer: Color(0xFFFEF3C7),
    onTertiaryContainer: AppColors.amber,
    surface: Colors.white,
    onSurface: AppColors.ink,
    onSurfaceVariant: AppColors.muted,
    surfaceContainerLow: Color(0xFFF8FAFC),
    surfaceContainerHighest: AppColors.canvas,
    outline: AppColors.muted,
    outlineVariant: AppColors.line,
    error: AppColors.red,
    errorContainer: Color(0xFFFEE2E2),
    onErrorContainer: AppColors.red,
  );
  final theme = ThemeData(
    useMaterial3: true,
    colorScheme: scheme,
    fontFamily: 'Inter',
  );
  final control = RoundedRectangleBorder(
    borderRadius: BorderRadius.circular(AppRadius.control),
  );
  final panel = RoundedRectangleBorder(
    borderRadius: BorderRadius.circular(AppRadius.panel),
    side: const BorderSide(color: AppColors.line),
  );
  OutlineInputBorder field(Color color, [double width = 1]) =>
      OutlineInputBorder(
        borderRadius: BorderRadius.circular(AppRadius.control),
        borderSide: BorderSide(color: color, width: width),
      );
  return theme.copyWith(
    scaffoldBackgroundColor: AppColors.canvas,
    textTheme: theme.textTheme
        .copyWith(
          headlineLarge: const TextStyle(
            fontSize: 32,
            height: 1.14,
            fontWeight: FontWeight.w800,
          ),
          headlineMedium: const TextStyle(
            fontSize: 26,
            height: 1.2,
            fontWeight: FontWeight.w700,
          ),
          titleLarge: const TextStyle(
            fontSize: 20,
            height: 1.25,
            fontWeight: FontWeight.w700,
          ),
          titleMedium: const TextStyle(
            fontSize: 16,
            height: 1.35,
            fontWeight: FontWeight.w700,
          ),
          bodyLarge: const TextStyle(fontSize: 16, height: 1.45),
          bodyMedium: const TextStyle(fontSize: 14, height: 1.45),
          labelLarge: const TextStyle(
            fontSize: 14,
            height: 1.3,
            fontWeight: FontWeight.w700,
          ),
        )
        .apply(
          fontFamily: 'Inter',
          bodyColor: AppColors.ink,
          displayColor: AppColors.ink,
        )
        .copyWith(
          bodySmall: const TextStyle(
            fontFamily: 'Inter',
            fontSize: 12,
            height: 1.4,
            color: AppColors.muted,
          ),
        ),
    appBarTheme: const AppBarTheme(
      backgroundColor: Colors.white,
      foregroundColor: AppColors.navy,
      elevation: 0,
      scrolledUnderElevation: 0,
      centerTitle: false,
    ),
    cardTheme: CardThemeData(
      color: Colors.white,
      elevation: 0,
      margin: EdgeInsets.zero,
      shape: panel,
    ),
    dividerTheme: const DividerThemeData(color: AppColors.line, space: 1),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        minimumSize: const Size(48, 48),
        shape: control,
      ),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: OutlinedButton.styleFrom(
        minimumSize: const Size(48, 48),
        shape: control,
        side: const BorderSide(color: AppColors.line),
      ),
    ),
    textButtonTheme: TextButtonThemeData(
      style: TextButton.styleFrom(
        minimumSize: const Size(48, 48),
        shape: control,
      ),
    ),
    inputDecorationTheme: InputDecorationTheme(
      filled: true,
      fillColor: Colors.white,
      contentPadding: const EdgeInsets.symmetric(
        horizontal: AppSpace.lg,
        vertical: AppSpace.lg,
      ),
      border: field(AppColors.line),
      enabledBorder: field(AppColors.muted),
      focusedBorder: field(AppColors.blue, 2),
      errorBorder: field(AppColors.red),
      focusedErrorBorder: field(AppColors.red, 2),
    ),
    dialogTheme: DialogThemeData(
      backgroundColor: Colors.white,
      elevation: 0,
      shape: panel,
    ),
    snackBarTheme: const SnackBarThemeData(
      behavior: SnackBarBehavior.floating,
      backgroundColor: AppColors.navy,
      contentTextStyle: TextStyle(color: Colors.white),
      actionTextColor: Color(0xFFBFDBFE),
    ),
    navigationBarTheme: const NavigationBarThemeData(
      backgroundColor: Colors.white,
      indicatorColor: AppColors.tint,
      height: 72,
      elevation: 0,
    ),
    navigationRailTheme: const NavigationRailThemeData(
      backgroundColor: Colors.white,
      indicatorColor: AppColors.tint,
    ),
    chipTheme: theme.chipTheme.copyWith(
      shape: control,
      side: const BorderSide(color: AppColors.line),
    ),
  );
}
