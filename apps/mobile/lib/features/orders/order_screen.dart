import 'dart:math';

import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/format.dart';
import '../../theme.dart';
import '../../widgets/panel.dart';
import '../../widgets/problem_view.dart';
import '../../widgets/shop_bar.dart';
import '../customers/customer.dart';
import '../session/session.dart';
import '../sync/sync.dart';
import '../visits/visit.dart';
import 'order.dart';
import 'order_saved_screen.dart';
import 'product.dart';

class OrderScreen extends ConsumerStatefulWidget {
  const OrderScreen({super.key, required this.customer, required this.visit});

  final Customer customer;
  final VisitDraft visit;

  @override
  ConsumerState<OrderScreen> createState() => _OrderScreenState();
}

class _OrderScreenState extends ConsumerState<OrderScreen> {
  late final _order = OrderDraft(visitId: widget.visit.id);
  bool _busy = false;

  Future<void> _save() async {
    setState(() => _busy = true);
    final rep = ref.read(sessionProvider).requireValue!;
    await ref.read(syncProvider.notifier).queue([
      widget.visit.toOperation(customer: widget.customer, rep: rep),
      _order.toOperation(customer: widget.customer, repId: rep.id),
    ]);
    if (mounted) {
      Navigator.of(context).pushAndRemoveUntil(
        MaterialPageRoute<void>(
          builder: (_) => OrderSavedScreen(customer: widget.customer, orderId: _order.id),
        ),
        (route) => route.isFirst,
      );
    }
  }

  Future<void> _confirmLeaving(bool didPop, Object? _) async {
    if (didPop || _busy) {
      return;
    }
    final leave = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Leave this order?'),
        content: Text('The ${counted(_order.itemCount, 'item', 'items')} you added will be lost.'),
        actions: [
          TextButton(onPressed: () => Navigator.of(context).pop(false), child: const Text('Stay')),
          TextButton(onPressed: () => Navigator.of(context).pop(true), child: const Text('Leave')),
        ],
      ),
    );
    if (leave == true && mounted) {
      Navigator.of(context).pop();
    }
  }

  @override
  Widget build(BuildContext context) {
    final products = ref.watch(productsProvider);
    ref.listen(productsProvider, (_, next) {
      if (next case AsyncData(:final value)) {
        setState(() => _order.useProducts(value));
      }
    });

    return PopScope(
      canPop: _order.isEmpty && !_busy,
      onPopInvokedWithResult: _confirmLeaving,
      child: Scaffold(
        appBar: shopBar(widget.customer.name, 'New order'),
        body: switch (products) {
          AsyncValue(:final value?) => ListView(
            padding: const EdgeInsets.fromLTRB(16, 4, 16, 24),
            children: [
              if (value.isEmpty) const Text('Your company has no products yet.'),
              RowGroup(
                children: [
                  for (final product in value)
                    _ProductRow(
                      product: product,
                      quantity: _order.quantityOf(product),
                      onChanged: (quantity) => setState(() => _order.setQuantity(product, quantity)),
                    ),
                ],
              ),
            ],
          ),
          AsyncError(:final error) => ProblemView(error: error, onRetry: () => ref.invalidate(productsProvider)),
          _ => const Center(child: CircularProgressIndicator()),
        },
        bottomNavigationBar: _bottomBar(),
      ),
    );
  }

  Widget _bottomBar() {
    return Container(
      decoration: const BoxDecoration(
        color: Colors.white,
        borderRadius: BorderRadius.vertical(top: Radius.circular(32)),
      ),
      child: SafeArea(
        minimum: const EdgeInsets.fromLTRB(20, 20, 20, 16),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(counted(_order.itemCount, 'item', 'items'), style: textStyle(16, color: Palette.muted)),
                ),
                Text(fromPaise(_order.expectedPaise), style: textStyle(26, weight: FontWeight.w700)),
              ],
            ),
            const SizedBox(height: 14),
            FilledButton(onPressed: _order.isEmpty || _busy ? null : _save, child: const Text('Save order')),
          ],
        ),
      ),
    );
  }
}

class _ProductRow extends StatelessWidget {
  const _ProductRow({required this.product, required this.quantity, required this.onChanged});

  static const _runningLow = 20;

  final Product product;
  final int quantity;
  final ValueChanged<int> onChanged;

  Future<void> _type(BuildContext context) async {
    final typed = await showDialog<int>(
      context: context,
      builder: (_) => _QuantityDialog(product: product, quantity: quantity),
    );
    if (typed != null) {
      onChanged(typed);
    }
  }

  @override
  Widget build(BuildContext context) {
    final title = product.fullName;
    return Padding(
      padding: const EdgeInsets.fromLTRB(12, 10, 8, 10),
      child: Row(
        children: [
          ProductPicture(product.category),
          const SizedBox(width: 12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(title, style: textStyle(16, weight: FontWeight.w600)),
                Text('${fromPaise(product.pricePaise)} each', style: textStyle(14, color: Palette.muted)),
                if (product.stock < max(quantity, _runningLow))
                  Text(
                    product.stock == 0 ? 'Out of stock' : 'Only ${product.stock} left',
                    style: textStyle(14, weight: FontWeight.w600, color: Palette.danger),
                  ),
              ],
            ),
          ),
          if (quantity > 0) ...[
            IconButton.filledTonal(
              tooltip: 'Remove one $title',
              onPressed: () => onChanged(quantity - 1),
              icon: const Icon(Icons.remove),
            ),
            TextButton(
              onPressed: () => _type(context),
              style: TextButton.styleFrom(minimumSize: const Size(48, 48), padding: EdgeInsets.zero),
              child: Text('$quantity', semanticsLabel: '$quantity of $title, change'),
            ),
          ],
          IconButton.filledTonal(
            tooltip: 'Add one $title',
            onPressed: () => onChanged(quantity + 1),
            icon: const Icon(Icons.add),
          ),
        ],
      ),
    );
  }
}

/// For orders of dozens, where tapping plus would take all day.
class _QuantityDialog extends StatefulWidget {
  const _QuantityDialog({required this.product, required this.quantity});

  final Product product;
  final int quantity;

  @override
  State<_QuantityDialog> createState() => _QuantityDialogState();
}

class _QuantityDialogState extends State<_QuantityDialog> {
  late final _quantity = TextEditingController(text: '${widget.quantity}')
    ..selection = TextSelection(baseOffset: 0, extentOffset: '${widget.quantity}'.length);

  @override
  void dispose() {
    _quantity.dispose();
    super.dispose();
  }

  void _done() => Navigator.of(context).pop(int.tryParse(_quantity.text) ?? 0);

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: Text(widget.product.fullName),
      content: TextField(
        controller: _quantity,
        autofocus: true,
        keyboardType: TextInputType.number,
        maxLength: 5,
        inputFormatters: [FilteringTextInputFormatter.digitsOnly],
        decoration: const InputDecoration(labelText: 'Quantity', counterText: ''),
        onSubmitted: (_) => _done(),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.of(context).pop(), child: const Text('Cancel')),
        TextButton(onPressed: _done, child: const Text('Set')),
      ],
    );
  }
}
