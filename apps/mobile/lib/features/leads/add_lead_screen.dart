import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/validation.dart';
import '../sync/sync.dart';
import 'lead.dart';

class AddLeadScreen extends ConsumerStatefulWidget {
  const AddLeadScreen({super.key});

  @override
  ConsumerState<AddLeadScreen> createState() => _AddLeadScreenState();
}

class _AddLeadScreenState extends ConsumerState<AddLeadScreen> {
  final _form = GlobalKey<FormState>();
  final _name = TextEditingController();
  final _phone = TextEditingController();
  final _value = TextEditingController();
  final _note = TextEditingController();
  bool _busy = false;

  @override
  void dispose() {
    for (final field in [_name, _phone, _value, _note]) {
      field.dispose();
    }
    super.dispose();
  }

  Future<void> _save() async {
    if (!_form.currentState!.validate()) {
      return;
    }
    setState(() => _busy = true);
    await ref.read(syncProvider.notifier).queue([
      newLead(
        name: _name.text.trim(),
        phone: tenDigits(_phone.text),
        valueRupees: int.parse(_value.text),
        note: orNull(_note.text),
      ),
    ]);
    if (mounted) {
      Navigator.of(context).pop();
    }
  }

  @override
  Widget build(BuildContext context) {
    InputDecoration look(String label) => InputDecoration(labelText: label, fillColor: Colors.white, counterText: '');

    return Scaffold(
      appBar: AppBar(title: const Text('Add a lead')),
      body: Form(
        key: _form,
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            TextFormField(
              controller: _name,
              maxLength: 200,
              textCapitalization: TextCapitalization.words,
              decoration: look('Shop name'),
              validator: (value) => requireText(value, 'Enter the shop name'),
            ),
            const SizedBox(height: 12),
            TextFormField(
              controller: _value,
              keyboardType: TextInputType.number,
              maxLength: 9,
              inputFormatters: [FilteringTextInputFormatter.digitsOnly],
              decoration: look('Expected value in rupees'),
              validator: (value) => requireText(value, 'Enter the expected value'),
            ),
            const SizedBox(height: 12),
            TextFormField(
              controller: _phone,
              keyboardType: TextInputType.phone,
              validator: checkMobile,
              decoration: look('Phone (optional)'),
            ),
            const SizedBox(height: 12),
            TextFormField(
              controller: _note,
              minLines: 2,
              maxLines: 5,
              maxLength: 1000,
              textCapitalization: TextCapitalization.sentences,
              decoration: look('Note (optional)'),
            ),
          ],
        ),
      ),
      bottomNavigationBar: SafeArea(
        minimum: const EdgeInsets.all(16),
        child: FilledButton(onPressed: _busy ? null : _save, child: const Text('Save lead')),
      ),
    );
  }
}
