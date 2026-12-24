import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/api_problem.dart';
import '../../core/database.dart';
import '../../core/format.dart';
import '../../theme.dart';
import '../../widgets/panel.dart';
import '../customers/customer_screen.dart';
import 'conflict.dart';
import 'phone_store.dart';
import 'sync.dart';

class SyncScreen extends ConsumerWidget {
  const SyncScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final operations = ref.watch(operationsProvider).value ?? const [];
    final conflicts = ref.watch(conflictsProvider).value ?? const [];
    final refused = operations.where((operation) => operation.status == OperationStatus.refused).toList();
    final others = operations.where((operation) => operation.status != OperationStatus.refused).toList();

    return RefreshIndicator(
      onRefresh: ref.read(syncProvider.notifier).run,
      child: ListView(
        padding: const EdgeInsets.fromLTRB(16, 20, 16, 24),
        children: [
          _Summary(waiting: others.where((operation) => operation.status == OperationStatus.waiting).length),
          for (final operation in refused) ...[const SizedBox(height: 12), _RefusedCard(operation)],
          for (final conflict in conflicts) ...[const SizedBox(height: 12), _ConflictCard(conflict)],
          if (others.isNotEmpty) ...[
            Padding(
              padding: const EdgeInsets.fromLTRB(8, 24, 8, 12),
              child: Text('Your work', style: Theme.of(context).textTheme.titleMedium),
            ),
            RowGroup(children: [for (final operation in others) _OperationRow(operation)]),
          ],
        ],
      ),
    );
  }
}

class _Summary extends ConsumerWidget {
  const _Summary({required this.waiting});

  final int waiting;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final sync = ref.watch(syncProvider);
    final syncedAt = ref.watch(syncedAtProvider).value;
    final allSent = waiting == 0;
    final (color, textColor) = allSent ? (Palette.mint, Palette.onMint) : (Palette.butter, Palette.onButter);

    return Panel(
      color: color,
      radius: 36,
      padding: const EdgeInsets.fromLTRB(24, 12, 24, 24),
      child: Column(
        children: [
          Image.asset(
            allSent ? 'assets/art/cloudok.png' : 'assets/art/cloudwait.png',
            height: 170,
            excludeFromSemantics: true,
          ),
          const SizedBox(height: 8),
          Text(
            allSent ? 'Everything is sent' : '$waiting waiting to send',
            textAlign: TextAlign.center,
            style: textStyle(26, weight: FontWeight.w700, color: textColor),
          ),
          const SizedBox(height: 4),
          Text(
            [
              if (!allSent) 'Safe on this phone.',
              if (sync.problem != null) _explain(sync.problem!),
              if (syncedAt != null) 'Last synced ${_moment(syncedAt)}.',
            ].join(' '),
            textAlign: TextAlign.center,
            style: textStyle(15, color: textColor),
          ),
          const SizedBox(height: 18),
          FilledButton(
            onPressed: sync.busy ? null : ref.read(syncProvider.notifier).run,
            child: Text(sync.busy ? 'Syncing…' : 'Sync now'),
          ),
        ],
      ),
    );
  }

  static String _explain(ApiProblem problem) =>
      problem.status == null ? 'It goes out by itself when signal returns.' : problem.message;

  static String _moment(DateTime at) =>
      DateUtils.isSameDay(at, DateTime.now()) ? 'at ${clockTime(at)}' : 'on ${shortDate(at)}';
}

/// The server said no, so the rep has to do something about it, usually while still near the shop.
class _RefusedCard extends ConsumerWidget {
  const _RefusedCard(this.operation);

  final Operation operation;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final customerId = operation.customerId;
    return Panel(
      color: Palette.peach,
      radius: 28,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            '${operation.title}: not saved',
            style: textStyle(17, weight: FontWeight.w700, color: Palette.onPeach),
          ),
          const SizedBox(height: 4),
          Text(operation.message ?? 'The server refused it.', style: textStyle(15, color: Palette.onPeach)),
          const SizedBox(height: 8),
          Wrap(
            spacing: 8,
            children: [
              if (customerId != null)
                TextButton(
                  onPressed: () =>
                      Navigator.of(context)
                          .push(MaterialPageRoute<void>(builder: (_) => CustomerScreen(id: customerId))),
                  child: const Text('Open customer'),
                ),
              TextButton(onPressed: () => ref.read(phoneStoreProvider).dismiss(operation), child: const Text('Remove')),
            ],
          ),
        ],
      ),
    );
  }
}

class _ConflictCard extends ConsumerWidget {
  const _ConflictCard(this.conflict);

  final Conflict conflict;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final name = ref.watch(recordNamesProvider)[conflict.recordId] ?? 'one of your shops';
    return Panel(
      color: Palette.sky,
      radius: 28,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Two versions of the ${conflict.fieldName}',
            style: textStyle(17, weight: FontWeight.w700, color: Palette.onSky),
          ),
          const SizedBox(height: 4),
          Text(
            'You entered ${conflict.shownValue} for $name, but the office had changed it too. '
            'Your manager picks one.',
            style: textStyle(15, color: Palette.onSky),
          ),
        ],
      ),
    );
  }
}

class _OperationRow extends StatelessWidget {
  const _OperationRow(this.operation);

  final Operation operation;

  @override
  Widget build(BuildContext context) {
    final (icon, color, textColor, label) = switch (operation.status) {
      OperationStatus.waiting => (Icons.schedule, Palette.butter, Palette.onButter, 'Waiting'),
      OperationStatus.sent => (Icons.check, Palette.mint, Palette.onMint, 'Sent'),
      OperationStatus.needsOffice => (Icons.call_split, Palette.sky, Palette.onSky, 'With manager'),
      OperationStatus.refused => (Icons.close, Palette.peach, Palette.onPeach, 'Not saved'),
    };
    return InfoRow(
      leading: RoundMark.icon(icon, color: color, iconColor: textColor),
      title: operation.title,
      subtitle: operation.message ?? clockTime(operation.madeAt),
      trailing: Tag(label, color: color, textColor: textColor),
    );
  }
}
