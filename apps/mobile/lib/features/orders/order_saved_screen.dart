import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/database.dart';
import '../../theme.dart';
import '../../widgets/panel.dart';
import '../customers/customer.dart';
import '../sync/sync.dart';
import 'order.dart';
import 'order_lines.dart';

/// Follows the order from this phone to the server.
class OrderSavedScreen extends ConsumerWidget {
  const OrderSavedScreen({super.key, required this.customer, required this.orderId});

  final Customer customer;
  final String orderId;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final order = ref.watch(orderProvider(orderId)).value;
    final operations = ref.watch(operationsProvider).value ?? const [];
    final operation = operations.where((operation) => operation.recordId == orderId).firstOrNull;
    final (title, text) = switch (operation?.status) {
      OperationStatus.sent || null => ('Order sent', 'The office has it now.'),
      OperationStatus.refused => ('Order not saved', 'Nothing was ordered.'),
      _ => ('Order saved', 'It is safe on this phone and sends itself when there is signal.'),
    };

    return Scaffold(
      backgroundColor: Palette.sky,
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            Image.asset('assets/art/phone.png', height: 230, excludeFromSemantics: true),
            const SizedBox(height: 12),
            Semantics(
              liveRegion: true,
              child: Column(
                children: [
                  Text(
                    title,
                    textAlign: TextAlign.center,
                    style: textStyle(34, weight: FontWeight.w700, color: Palette.onSky),
                  ),
                  Text(
                    text,
                    textAlign: TextAlign.center,
                    style: textStyle(16, color: Palette.onSky),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 20),
            if (operation?.message case final message?) ...[
              Panel(
                color: Palette.butter,
                radius: 24,
                child: Text(
                  message,
                  style: textStyle(15, weight: FontWeight.w500, color: Palette.onButter),
                ),
              ),
              const SizedBox(height: 12),
            ],
            if (order != null)
              Panel(
                padding: const EdgeInsets.all(24),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(customer.name, style: Theme.of(context).textTheme.titleMedium),
                    const SizedBox(height: 8),
                    OrderLines(order),
                  ],
                ),
              ),
          ],
        ),
      ),
      bottomNavigationBar: SafeArea(
        minimum: const EdgeInsets.all(16),
        child: FilledButton(onPressed: () => Navigator.of(context).pop(), child: const Text('Back to today')),
      ),
    );
  }
}
