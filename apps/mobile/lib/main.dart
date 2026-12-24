import 'package:material_ui/material_ui.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'app.dart';

void main() {
  // Screens offer "Try again" themselves, so nothing retries behind the rep's back.
  runApp(ProviderScope(retry: (_, _) => null, child: const BeatbookApp()));
}
