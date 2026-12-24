import 'package:material_ui/material_ui.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/format.dart';
import '../../theme.dart';
import '../../widgets/panel.dart';
import '../../widgets/problem_view.dart';
import '../sync/sync.dart';
import 'add_lead_screen.dart';
import 'lead.dart';
import 'lead_sheet.dart';

class LeadsScreen extends ConsumerWidget {
  const LeadsScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return Scaffold(
      body: switch (ref.watch(leadsProvider)) {
        AsyncValue(:final value?) => RefreshIndicator(
          onRefresh: ref.read(syncProvider.notifier).run,
          child: _list(context, value),
        ),
        AsyncError(:final error) => ProblemView(error: error, onRetry: () => ref.invalidate(leadsProvider)),
        _ => const Center(child: CircularProgressIndicator()),
      },
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => Navigator.of(context).push(MaterialPageRoute<void>(builder: (_) => const AddLeadScreen())),
        backgroundColor: Palette.primary,
        foregroundColor: Colors.white,
        icon: const Icon(Icons.add),
        label: Text(
          'Add lead',
          style: textStyle(17, weight: FontWeight.w600, color: Colors.white),
        ),
      ),
    );
  }

  Widget _list(BuildContext context, List<Lead> leads) {
    final open = leads.where((lead) => lead.stage.isOpen).toList();
    final won = leads.where((lead) => lead.stage == Stage.won).toList();
    final value = open.fold(0, (total, lead) => total + lead.valueRupees);
    final figures = textStyle(24, weight: FontWeight.w700, color: Palette.onViolet);

    return ListView(
      // Leaves room to scroll the last lead clear of the button.
      padding: const EdgeInsets.fromLTRB(16, 20, 16, 100),
      children: [
        Text('Leads', style: Theme.of(context).textTheme.headlineMedium),
        const SizedBox(height: 16),
        Panel(
          color: Palette.violet,
          radius: 36,
          padding: const EdgeInsets.fromLTRB(24, 8, 24, 20),
          child: Column(
            children: [
              Image.asset('assets/art/shops.png', height: 170, excludeFromSemantics: true),
              Row(
                children: [
                  Expanded(child: Text('${open.length} open', style: figures)),
                  Text(rupees(value), style: figures),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(height: 12),
        if (leads.isEmpty)
          Text('No leads yet. Add the next shop you meet.', style: textStyle(15, color: Palette.muted)),
        RowGroup(
          children: [
            for (final lead in [...open, ...won]) _row(context, lead),
          ],
        ),
      ],
    );
  }

  Widget _row(BuildContext context, Lead lead) {
    return InfoRow(
      leading: RoundMark(
        color: lead.stage.color,
        child: Text(
          lead.name[0],
          style: textStyle(17, weight: FontWeight.w700, color: lead.stage.textColor),
        ),
      ),
      title: lead.name,
      subtitle: lead.note,
      trailing: Column(
        crossAxisAlignment: CrossAxisAlignment.end,
        children: [
          Text(rupees(lead.valueRupees), style: textStyle(16, weight: FontWeight.w700)),
          const SizedBox(height: 4),
          Tag(lead.stage.label, color: lead.stage.color, textColor: lead.stage.textColor),
        ],
      ),
      onTap: () => showModalBottomSheet<void>(
        context: context,
        showDragHandle: true,
        isScrollControlled: true,
        builder: (_) => LeadSheet(lead: lead),
      ),
    );
  }
}
