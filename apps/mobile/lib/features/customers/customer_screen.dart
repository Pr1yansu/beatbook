import 'package:material_ui/material_ui.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:url_launcher/url_launcher.dart';

import '../../core/api_problem.dart';
import '../../core/format.dart';
import '../../theme.dart';
import '../../widgets/panel.dart';
import '../../widgets/problem_view.dart';
import '../orders/order_lines.dart';
import '../sync/sync.dart';
import '../visits/visit_screen.dart';
import 'customer.dart';
import 'edit_customer_screen.dart';
import 'history.dart';

class CustomerScreen extends ConsumerWidget {
  const CustomerScreen({super.key, required this.id});

  final String id;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final customer = ref.watch(customerProvider(id));

    return Scaffold(
      appBar: AppBar(title: const Text('Customer')),
      body: switch (customer) {
        AsyncValue(:final value?) => RefreshIndicator(
          onRefresh: ref.read(syncProvider.notifier).run,
          child: ListView(
            padding: const EdgeInsets.fromLTRB(16, 4, 16, 24),
            children: [
              _ShopCard(value),
              const SizedBox(height: 12),
              _Actions(value),
              Padding(
                padding: const EdgeInsets.fromLTRB(8, 24, 8, 12),
                child: Text('History', style: Theme.of(context).textTheme.titleMedium),
              ),
              _History(customerId: id),
            ],
          ),
        ),
        AsyncError(:final error) => ProblemView(error: error, onRetry: () => ref.invalidate(customerProvider(id))),
        AsyncData() => const Center(child: Text('This shop is not on your phone yet.')),
        _ => const Center(child: CircularProgressIndicator()),
      },
      bottomNavigationBar: customer.value != null
          ? SafeArea(
              minimum: const EdgeInsets.all(16),
              child: FilledButton(
                onPressed: () =>
                    Navigator.of(context)
                        .push(MaterialPageRoute<void>(builder: (_) => VisitScreen(customer: customer.requireValue!))),
                child: const Text('Check in here'),
              ),
            )
          : null,
    );
  }
}

class _ShopCard extends StatelessWidget {
  const _ShopCard(this.customer);

  final Customer customer;

  @override
  Widget build(BuildContext context) {
    return Panel(
      color: Palette.sky,
      radius: 36,
      padding: const EdgeInsets.fromLTRB(24, 20, 12, 20),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  customer.name,
                  style: textStyle(27, weight: FontWeight.w700, color: Palette.onSky, height: 1.15),
                ),
                const SizedBox(height: 10),
                Text(
                  customer.place.isEmpty ? 'No address yet' : customer.place,
                  style: textStyle(15, color: Palette.onSky),
                ),
                if (customer.ownerName != null)
                  Text('${customer.ownerName}, owner', style: textStyle(15, color: Palette.onSky)),
                if (customer.phone != null)
                  Text(
                    phoneNumber(customer.phone!),
                    style: textStyle(15, weight: FontWeight.w600, color: Palette.onSky),
                  ),
              ],
            ),
          ),
          Image.asset('assets/art/shop.png', width: 140, excludeFromSemantics: true),
        ],
      ),
    );
  }
}

class _Actions extends StatelessWidget {
  const _Actions(this.customer);

  final Customer customer;

  Future<void> _open(BuildContext context, Uri uri) async {
    final messenger = ScaffoldMessenger.of(context);
    var opened = false;
    try {
      opened = await launchUrl(uri, mode: LaunchMode.externalApplication);
    } on Exception {
      opened = false;
    }
    if (!opened) {
      messenger.showSnackBar(const SnackBar(content: Text('No app on this phone can open that')));
    }
  }

  @override
  Widget build(BuildContext context) {
    final phone = customer.phone;
    return Row(
      spacing: 6,
      children: [
        _Action(Icons.call, 'Call', phone == null ? null : () => _open(context, Uri.parse('tel:+91$phone'))),
        _Action(
          Icons.chat,
          'WhatsApp',
          phone == null ? null : () => _open(context, Uri.parse('https://wa.me/91$phone')),
        ),
        _Action(
          Icons.edit,
          'Edit',
          () =>
              Navigator.of(context)
                  .push(MaterialPageRoute<void>(builder: (_) => EditCustomerScreen(customer: customer))),
        ),
        _Action(
          Icons.directions,
          'Route',
          customer.place.isEmpty
              ? null
              : () => _open(
                  context,
                  Uri(scheme: 'geo', path: '0,0', queryParameters: {'q': '${customer.name}, ${customer.place}'}),
                ),
        ),
      ],
    );
  }
}

class _Action extends StatelessWidget {
  const _Action(this.icon, this.label, this.onTap);

  final IconData icon;
  final String label;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final color = onTap == null ? Palette.muted.withValues(alpha: 0.5) : Palette.primary;
    return Expanded(
      child: Semantics(
        button: true,
        enabled: onTap != null,
        child: Material(
          color: Colors.white,
          borderRadius: BorderRadius.circular(24),
          child: InkWell(
            onTap: onTap,
            borderRadius: BorderRadius.circular(24),
            child: Padding(
              padding: const EdgeInsets.symmetric(vertical: 12),
              child: Column(
                children: [
                  Icon(icon, color: color),
                  const SizedBox(height: 4),
                  FittedBox(
                    child: Text(label, style: textStyle(13, weight: FontWeight.w600)),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _History extends ConsumerWidget {
  const _History({required this.customerId});

  final String customerId;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return switch (ref.watch(historyProvider(customerId))) {
      AsyncData(value: []) => Text('Nothing here yet.', style: textStyle(15, color: Palette.muted)),
      AsyncData(:final value) => RowGroup(children: [for (final entry in value) _row(context, entry)]),
      AsyncError(:final error) => ProblemBanner(
        messageFor(error),
        actionLabel: 'Try again',
        onAction: () => ref.invalidate(historyProvider(customerId)),
      ),
      _ => const Center(child: CircularProgressIndicator()),
    };
  }

  Widget _row(BuildContext context, HistoryEntry entry) {
    final date = Text(
      shortDate(entry.at),
      style: textStyle(14, weight: FontWeight.w500, color: Palette.muted),
    );
    return switch (entry) {
      VisitEntry(:final visit) => InfoRow(
        leading: RoundMark.icon(Icons.location_on, color: Palette.mint, iconColor: Palette.onMint),
        title: 'Visit by ${visit.repName.split(' ').first}',
        subtitle: visit.note ?? visit.outcome.label,
        trailing: date,
      ),
      OrderEntry(:final order) => InfoRow(
        leading: RoundMark.icon(Icons.shopping_bag, color: Palette.sky, iconColor: Palette.primary),
        title: 'Order ${fromPaise(order.totalPaise)}',
        subtitle: counted(order.itemCount, 'item', 'items'),
        trailing: date,
        onTap: () => showModalBottomSheet<void>(
          context: context,
          showDragHandle: true,
          isScrollControlled: true,
          builder: (_) => SafeArea(
            child: SingleChildScrollView(padding: const EdgeInsets.fromLTRB(24, 0, 24, 24), child: OrderLines(order)),
          ),
        ),
      ),
    };
  }
}
