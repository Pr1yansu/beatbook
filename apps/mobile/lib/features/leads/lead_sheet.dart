import 'package:material_ui/material_ui.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/format.dart';
import '../../theme.dart';
import '../../widgets/panel.dart';
import '../sync/sync.dart';
import 'lead.dart';

/// One lead, with buttons for the moves it can make.
class LeadSheet extends ConsumerWidget {
  const LeadSheet({super.key, required this.lead});

  final Lead lead;

  Future<void> _move(BuildContext context, WidgetRef ref, Stage to) async {
    if (to == Stage.won && !await _confirmWon(context)) {
      return;
    }
    await ref.read(syncProvider.notifier).queue([moveLead(lead, to)]);
    if (context.mounted) {
      Navigator.of(context).pop();
    }
  }

  Future<bool> _confirmWon(BuildContext context) async {
    final sure = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text('Mark ${lead.name} as won?'),
        content: const Text('It becomes a customer on the next sync, and this cannot be undone.'),
        actions: [
          TextButton(onPressed: () => Navigator.of(context).pop(false), child: const Text('Not yet')),
          TextButton(onPressed: () => Navigator.of(context).pop(true), child: const Text('Mark as won')),
        ],
      ),
    );
    return sure ?? false;
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return SafeArea(
      child: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(24, 0, 24, 24),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(lead.name, style: Theme.of(context).textTheme.titleLarge),
            const SizedBox(height: 8),
            Row(
              children: [
                Expanded(
                  child: Text(rupees(lead.valueRupees), style: textStyle(20, weight: FontWeight.w600)),
                ),
                Tag(lead.stage.label, color: lead.stage.color, textColor: lead.stage.textColor),
              ],
            ),
            if (lead.phone != null) Text(phoneNumber(lead.phone!), style: textStyle(16)),
            if (lead.note != null) ...[const SizedBox(height: 8), Text(lead.note!, style: textStyle(16))],
            if (lead.stage.next.isNotEmpty) ...[
              const SizedBox(height: 24),
              Text('Move to', style: Theme.of(context).textTheme.titleMedium),
              const SizedBox(height: 12),
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: [
                  for (final stage in lead.stage.next)
                    FilledButton(
                      onPressed: () => _move(context, ref, stage),
                      style: FilledButton.styleFrom(
                        minimumSize: const Size(0, 50),
                        backgroundColor: stage.color,
                        foregroundColor: stage.textColor,
                      ),
                      child: Text(stage.label),
                    ),
                ],
              ),
            ],
          ],
        ),
      ),
    );
  }
}
