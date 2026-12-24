import 'package:material_ui/material_ui.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/format.dart';
import '../../theme.dart';
import '../../widgets/panel.dart';
import '../../widgets/problem_view.dart';
import '../sync/sync.dart';
import 'customer.dart';
import 'customer_screen.dart';

class CustomersScreen extends ConsumerStatefulWidget {
  const CustomersScreen({super.key});

  @override
  ConsumerState<CustomersScreen> createState() => _CustomersScreenState();
}

class _CustomersScreenState extends ConsumerState<CustomersScreen> {
  /// Building thousands of rows at once would make typing slow, and nobody scrolls that far.
  static const _mostShown = 100;

  String _search = '';

  @override
  Widget build(BuildContext context) {
    final customers = ref.watch(customersProvider);

    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 20, 16, 12),
          child: TextField(
            onChanged: (text) => setState(() => _search = text.trim().toLowerCase()),
            textInputAction: TextInputAction.search,
            decoration: const InputDecoration(
              hintText: 'Search shops by name',
              prefixIcon: Icon(Icons.search),
              fillColor: Colors.white,
            ),
          ),
        ),
        Expanded(
          child: switch (customers) {
            AsyncValue(:final value?) => _list(value),
            AsyncError(:final error) => ProblemView(error: error, onRetry: () => ref.invalidate(customersProvider)),
            _ => const Center(child: CircularProgressIndicator()),
          },
        ),
      ],
    );
  }

  Widget _list(List<Customer> customers) {
    final found = customers.where((customer) => customer.name.toLowerCase().contains(_search)).toList();
    return RefreshIndicator(
      onRefresh: ref.read(syncProvider.notifier).run,
      child: ListView(
        padding: const EdgeInsets.fromLTRB(16, 0, 16, 24),
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(8, 4, 8, 12),
            child: Text(
              found.length > _mostShown
                  ? 'Showing $_mostShown of ${found.length}. Search to narrow it down.'
                  : counted(found.length, 'shop', 'shops'),
              style: textStyle(15, color: Palette.muted),
            ),
          ),
          RowGroup(
            children: [
              for (final customer in found.take(_mostShown))
                InfoRow(
                  leading: RoundMark(
                    color: Palette.sky,
                    child: Text(
                      customer.name[0],
                      style: textStyle(17, weight: FontWeight.w700, color: Palette.onSky),
                    ),
                  ),
                  title: customer.name,
                  subtitle: customer.place.isEmpty ? null : customer.place,
                  trailing: const Icon(Icons.chevron_right, color: Palette.muted),
                  onTap: () =>
                      Navigator.of(context)
                          .push(MaterialPageRoute<void>(builder: (_) => CustomerScreen(id: customer.id))),
                ),
            ],
          ),
        ],
      ),
    );
  }
}
