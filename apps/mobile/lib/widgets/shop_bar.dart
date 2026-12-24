import 'package:material_ui/material_ui.dart';

import '../theme.dart';

/// The top bar while working at a shop: its name, and what is going on there.
AppBar shopBar(String shop, String subtitle) {
  return AppBar(
    toolbarHeight: 72,
    title: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(shop),
        Text(subtitle, style: textStyle(14, color: Palette.muted)),
      ],
    ),
  );
}
