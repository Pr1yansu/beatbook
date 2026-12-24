import 'package:material_ui/material_ui.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/format.dart';
import '../../core/validation.dart';
import '../../theme.dart';
import '../../widgets/panel.dart';
import '../../widgets/shop_bar.dart';
import '../customers/customer.dart';
import '../orders/order_screen.dart';
import '../session/session.dart';
import '../sync/sync.dart';
import 'locator.dart';
import 'visit.dart';

class VisitScreen extends ConsumerStatefulWidget {
  const VisitScreen({super.key, required this.customer});

  final Customer customer;

  @override
  ConsumerState<VisitScreen> createState() => _VisitScreenState();
}

class _VisitScreenState extends ConsumerState<VisitScreen> {
  late final _visit = VisitDraft();
  final _note = TextEditingController();
  bool _locating = true;
  bool _busy = false;

  @override
  void initState() {
    super.initState();
    _locate();
  }

  @override
  void dispose() {
    _note.dispose();
    super.dispose();
  }

  Future<void> _locate() async {
    final place = await ref.read(locatorProvider)();
    if (mounted) {
      setState(() {
        _visit.place = place;
        _locating = false;
      });
    }
  }

  Future<void> _takeOrder() async {
    _visit.note = orNull(_note.text);
    await Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) => OrderScreen(customer: widget.customer, visit: _visit),
      ),
    );
  }

  Future<void> _save() async {
    setState(() => _busy = true);
    _visit.note = orNull(_note.text);
    final rep = ref.read(sessionProvider).requireValue!;
    await ref.read(syncProvider.notifier).queue([_visit.toOperation(customer: widget.customer, rep: rep)]);
    if (mounted) {
      ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Visit saved')));
      Navigator.of(context).pop();
    }
  }

  @override
  Widget build(BuildContext context) {
    final outcome = _visit.outcome;

    return Scaffold(
      appBar: shopBar(widget.customer.name, 'Checked in at ${clockTime(_visit.checkedInAt)}'),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(16, 4, 16, 24),
        children: [
          _LocationCard(locating: _locating, place: _visit.place),
          Padding(
            padding: const EdgeInsets.fromLTRB(8, 24, 8, 12),
            child: Text('What happened?', style: Theme.of(context).textTheme.titleMedium),
          ),
          Wrap(
            spacing: 8,
            runSpacing: 8,
            children: [
              for (final option in Outcome.values)
                ChoiceChip(
                  label: Text(option.label),
                  selected: outcome == option,
                  onSelected: (_) => setState(() => _visit.outcome = option),
                  labelStyle: textStyle(
                    16,
                    weight: FontWeight.w600,
                    color: outcome == option ? Colors.white : Palette.ink,
                  ),
                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 14),
                  backgroundColor: Colors.white,
                  selectedColor: Palette.primary,
                  checkmarkColor: Colors.white,
                  side: BorderSide.none,
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(outcome == option ? 28 : 16)),
                ),
            ],
          ),
          const SizedBox(height: 20),
          TextField(
            controller: _note,
            minLines: 4,
            maxLines: 8,
            maxLength: 1000,
            textCapitalization: TextCapitalization.sentences,
            decoration: const InputDecoration(
              labelText: 'Note (optional)',
              alignLabelWithHint: true,
              fillColor: Colors.white,
              counterText: '',
            ),
          ),
        ],
      ),
      bottomNavigationBar: SafeArea(
        minimum: const EdgeInsets.all(16),
        child: FilledButton(
          onPressed: outcome == null || _busy ? null : (outcome == Outcome.ordered ? _takeOrder : _save),
          child: Text(outcome == Outcome.ordered ? 'Take order' : 'Save visit'),
        ),
      ),
    );
  }
}

class _LocationCard extends StatelessWidget {
  const _LocationCard({required this.locating, required this.place});

  final bool locating;
  final Place? place;

  @override
  Widget build(BuildContext context) {
    final (color, textColor, icon, text) = switch ((locating, place)) {
      (true, _) => (Colors.white, Palette.ink, Icons.location_searching, 'Finding where you are…'),
      (_, null) => (
        Palette.butter,
        Palette.onButter,
        Icons.location_disabled,
        'No location. You can still save the visit.',
      ),
      (_, final place?) => (
        Palette.mint,
        Palette.onMint,
        Icons.my_location,
        'Location added, accurate to ${place.accuracyMetres.round()} m',
      ),
    };

    return Panel(
      color: color,
      radius: 28,
      padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 16),
      child: Row(
        children: [
          Icon(icon, color: textColor),
          const SizedBox(width: 12),
          Expanded(
            child: Text(
              text,
              style: textStyle(16, weight: FontWeight.w600, color: textColor),
            ),
          ),
        ],
      ),
    );
  }
}
