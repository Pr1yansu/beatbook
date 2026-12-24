import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/format.dart';
import '../session/session.dart';
import 'phone_store.dart';
import 'sync.dart';

/// Signing out removes everything from this phone, so unsent work gets one more chance and then a warning.
Future<void> signOutSafely(BuildContext context, WidgetRef ref) async {
  final store = ref.read(phoneStoreProvider);
  final session = ref.read(sessionProvider.notifier);

  if (await store.countWaiting() > 0) {
    await ref.read(syncProvider.notifier).run();
  }
  final waiting = await store.countWaiting();
  if (waiting > 0) {
    if (!context.mounted || !await _confirmLoss(context, waiting)) {
      return;
    }
  }
  await store.eraseEverything();
  await session.signOut();
}

Future<bool> _confirmLoss(BuildContext context, int waiting) async {
  final sure = await showDialog<bool>(
    context: context,
    builder: (context) => AlertDialog(
      title: const Text('Sign out and lose work?'),
      content: Text(
        '${counted(waiting, 'thing has', 'things have')} not reached the office. '
        'Signing out now deletes them. Wait for signal to keep them.',
      ),
      actions: [
        TextButton(onPressed: () => Navigator.of(context).pop(false), child: const Text('Stay signed in')),
        TextButton(onPressed: () => Navigator.of(context).pop(true), child: const Text('Delete and sign out')),
      ],
    ),
  );
  return sure ?? false;
}
