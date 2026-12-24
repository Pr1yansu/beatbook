import 'package:material_ui/material_ui.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/validation.dart';
import '../sync/sync.dart';
import 'customer.dart';

class EditCustomerScreen extends ConsumerStatefulWidget {
  const EditCustomerScreen({super.key, required this.customer});

  final Customer customer;

  @override
  ConsumerState<EditCustomerScreen> createState() => _EditCustomerScreenState();
}

class _EditCustomerScreenState extends ConsumerState<EditCustomerScreen> {
  final _form = GlobalKey<FormState>();
  late final _name = TextEditingController(text: widget.customer.name);
  late final _owner = TextEditingController(text: widget.customer.ownerName);
  late final _phone = TextEditingController(text: widget.customer.phone);
  late final _address = TextEditingController(text: widget.customer.address);
  late final _area = TextEditingController(text: widget.customer.area);

  bool _busy = false;

  @override
  void dispose() {
    for (final field in [_name, _owner, _phone, _address, _area]) {
      field.dispose();
    }
    super.dispose();
  }

  Future<void> _save() async {
    if (!_form.currentState!.validate()) {
      return;
    }
    // Compared with the shop as it was when the rep started typing.
    final edit = customerEdit(widget.customer, {
      'name': _name.text.trim(),
      'ownerName': orNull(_owner.text),
      'phone': tenDigits(_phone.text),
      'address': orNull(_address.text),
      'area': orNull(_area.text),
    });
    if (edit != null) {
      setState(() => _busy = true);
      await ref.read(syncProvider.notifier).queue([edit]);
    }
    if (mounted) {
      Navigator.of(context).pop();
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Edit customer')),
      body: Form(
        key: _form,
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            _field(_name, 'Shop name', 200, validator: (value) => requireText(value, 'Enter the shop name')),
            _field(_owner, "Owner's name", 100),
            _field(_phone, 'Phone', 20, keyboard: TextInputType.phone, validator: checkMobile),
            _field(_address, 'Address', 300),
            _field(_area, 'Area', 100),
          ],
        ),
      ),
      bottomNavigationBar: SafeArea(
        minimum: const EdgeInsets.all(16),
        child: FilledButton(onPressed: _busy ? null : _save, child: const Text('Save customer')),
      ),
    );
  }

  Widget _field(
    TextEditingController controller,
    String label,
    int maxLength, {
    TextInputType? keyboard,
    FormFieldValidator<String>? validator,
  }) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: TextFormField(
        controller: controller,
        keyboardType: keyboard,
        maxLength: maxLength,
        textCapitalization: TextCapitalization.words,
        validator: validator,
        decoration: InputDecoration(labelText: label, fillColor: Colors.white, counterText: ''),
      ),
    );
  }
}
