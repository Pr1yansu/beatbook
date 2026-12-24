import 'package:material_ui/material_ui.dart';

/// The same colours as the web app. Each pale fill has a text colour that is readable on it.
abstract final class Palette {
  static const ink = Color(0xFF1F1F1F);
  static const muted = Color(0xFF4A5058);
  static const surface = Color(0xFFF0F4F9);
  static const quiet = Color(0xFFE3EAF4);
  static const selected = Color(0xFFC2E7FF);
  static const primary = Color(0xFF0B57D0);
  static const danger = Color(0xFFB3261E);

  static const sky = Color(0xFFD3E3FD);
  static const onSky = Color(0xFF041E49);
  static const violet = Color(0xFFE9DDFF);
  static const onViolet = Color(0xFF25005A);
  static const butter = Color(0xFFFFE9A6);
  static const onButter = Color(0xFF4A3300);
  static const mint = Color(0xFFC4EED0);
  static const onMint = Color(0xFF0A3818);
  static const peach = Color(0xFFFFDFD8);
  static const onPeach = Color(0xFF5C1A10);
}

/// Google Sans Flex is one file covering every weight, so the weight is set on the font itself as well.
TextStyle textStyle(double size, {FontWeight weight = FontWeight.w400, Color color = Palette.ink, double? height}) {
  return TextStyle(
    fontFamily: 'GoogleSansFlex',
    // Holds the characters outside basic Latin, the rupee sign among them.
    fontFamilyFallback: const ['GoogleSansFlexExt'],
    fontSize: size,
    fontWeight: weight,
    fontVariations: [FontVariation.weight(weight.value.toDouble())],
    color: color,
    height: height,
  );
}

ThemeData beatbookTheme() {
  final buttonText = textStyle(17, weight: FontWeight.w600);

  return ThemeData(
    colorScheme: ColorScheme.fromSeed(
      seedColor: Palette.primary,
      primary: Palette.primary,
      surface: Palette.surface,
      onSurface: Palette.ink,
      error: Palette.danger,
    ),
    scaffoldBackgroundColor: Palette.surface,
    textTheme: TextTheme(
      headlineMedium: textStyle(28, weight: FontWeight.w700, height: 1.2),
      titleLarge: textStyle(24, weight: FontWeight.w700),
      titleMedium: textStyle(18, weight: FontWeight.w600),
      bodyLarge: textStyle(16),
      bodyMedium: textStyle(15),
      labelLarge: buttonText,
      labelMedium: textStyle(13, weight: FontWeight.w500),
    ),
    appBarTheme: AppBarTheme(
      backgroundColor: Palette.surface,
      scrolledUnderElevation: 0,
      centerTitle: false,
      titleTextStyle: textStyle(22, weight: FontWeight.w700),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        minimumSize: const Size.fromHeight(60),
        padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 14),
        shape: const StadiumBorder(),
        textStyle: buttonText,
      ),
    ),
    textButtonTheme: TextButtonThemeData(style: TextButton.styleFrom(textStyle: buttonText)),
    inputDecorationTheme: InputDecorationTheme(
      filled: true,
      fillColor: Palette.surface,
      contentPadding: const EdgeInsets.symmetric(horizontal: 20, vertical: 10),
      labelStyle: textStyle(16, color: Palette.muted),
      errorMaxLines: 3,
      // An underline border keeps the small label inside the box, where an outline would put it on the edge.
      border: UnderlineInputBorder(borderRadius: BorderRadius.circular(24), borderSide: BorderSide.none),
    ),
    navigationBarTheme: NavigationBarThemeData(
      backgroundColor: Colors.white,
      indicatorColor: Palette.selected,
      labelTextStyle: WidgetStatePropertyAll(textStyle(13, weight: FontWeight.w500)),
    ),
    snackBarTheme: SnackBarThemeData(
      behavior: SnackBarBehavior.floating,
      contentTextStyle: textStyle(15, color: Colors.white),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
    ),
  );
}
