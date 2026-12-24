import 'package:material_ui/material_ui.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/format.dart';
import '../../theme.dart';
import '../../widgets/panel.dart';
import '../../widgets/problem_view.dart';
import '../../widgets/wave_progress.dart';
import '../customers/customer_screen.dart';
import '../notifications/notification.dart';
import '../notifications/notifications_screen.dart';
import '../orders/order.dart';
import '../session/session.dart';
import '../sync/sign_out.dart';
import '../sync/sync.dart';
import 'today.dart';

class TodayScreen extends ConsumerWidget {
  const TodayScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final route = ref.watch(routeProvider);
    final orders = ref.watch(todaysOrdersProvider);

    if (route.hasValue && orders.hasValue) {
      return RefreshIndicator(
        onRefresh: ref.read(syncProvider.notifier).run,
        child: _Day(stops: route.requireValue, orders: orders.requireValue),
      );
    }
    final error = route.error ?? orders.error;
    if (error != null) {
      return ProblemView(error: error, onRetry: () => ref.invalidate(routeProvider));
    }
    return const Center(child: CircularProgressIndicator());
  }
}

class _Day extends StatelessWidget {
  const _Day({required this.stops, required this.orders});

  final List<Stop> stops;
  final List<Order> orders;

  void _open(BuildContext context, Stop stop) {
    Navigator.of(context).push(MaterialPageRoute<void>(builder: (_) => CustomerScreen(id: stop.customer.id)));
  }

  @override
  Widget build(BuildContext context) {
    final done = stops.where((stop) => stop.isDone).toList();
    final left = stops.where((stop) => !stop.isDone).toList();
    final later = left.skip(1).toList();

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 20, 16, 24),
      children: [
        _Greeting(done: done.length, left: left.length),
        const SizedBox(height: 16),
        _Progress(done: done.length, total: stops.length, orders: orders),
        if (left.isNotEmpty) ...[
          const SizedBox(height: 12),
          _NextStop(left.first, onOpen: () => _open(context, left.first)),
        ],
        if (later.isNotEmpty || done.isNotEmpty) ...[
          Padding(
            padding: const EdgeInsets.fromLTRB(8, 24, 8, 12),
            child: Text(
              left.isEmpty ? 'Visited today' : 'Rest of the day',
              style: Theme.of(context).textTheme.titleMedium,
            ),
          ),
          RowGroup(
            children: [
              for (final stop in later)
                InfoRow(
                  leading: RoundMark(
                    child: Text('${stops.indexOf(stop) + 1}', style: textStyle(15, weight: FontWeight.w600)),
                  ),
                  title: stop.customer.name,
                  subtitle: stop.customer.address,
                  onTap: () => _open(context, stop),
                ),
              for (final stop in done)
                InfoRow(
                  leading: RoundMark.icon(Icons.check, color: Palette.mint, iconColor: Palette.onMint),
                  title: stop.customer.name,
                  subtitle: stop.outcome!.label,
                  trailing: _orderedAt(stop),
                  onTap: () => _open(context, stop),
                ),
            ],
          ),
        ],
      ],
    );
  }

  Widget? _orderedAt(Stop stop) {
    final total = totalOf(orders.where((order) => order.customerId == stop.customer.id));
    return total == 0 ? null : Text(fromPaise(total), style: textStyle(15, weight: FontWeight.w600));
  }
}

class _Greeting extends ConsumerWidget {
  const _Greeting({required this.done, required this.left});

  final int done;
  final int left;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final user = ref.watch(sessionProvider).value;
    if (user == null) {
      return const SizedBox.shrink();
    }

    final title = switch ((done, left)) {
      (0, 0) => 'No stops today, ${user.firstName}',
      (0, _) => 'Hello, ${user.firstName}',
      (_, 0) => 'All done for today',
      _ => '$done down, $left to go',
    };

    return Row(
      children: [
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(title, style: Theme.of(context).textTheme.headlineMedium),
              Text(
                [if (user.area != null) '${user.area} beat', longDate(DateTime.now())].join(', '),
                style: textStyle(15, color: Palette.muted),
              ),
            ],
          ),
        ),
        const SizedBox(width: 4),
        const _NotificationsButton(),
        const SizedBox(width: 4),
        Semantics(container: true, child: _AccountButton(user)),
      ],
    );
  }
}

class _NotificationsButton extends ConsumerWidget {
  const _NotificationsButton();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final unread = ref.watch(unreadProvider);
    return IconButton(
      tooltip: unread == 0 ? 'Notifications' : 'Notifications, $unread new',
      onPressed: () => Navigator.of(context).push(MaterialPageRoute<void>(builder: (_) => const NotificationsScreen())),
      icon: Badge.count(
        count: unread,
        isLabelVisible: unread > 0,
        backgroundColor: Palette.danger,
        child: const Icon(Icons.notifications_outlined, size: 28),
      ),
    );
  }
}

class _AccountButton extends ConsumerWidget {
  const _AccountButton(this.user);

  final User user;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return PopupMenuButton<void>(
      tooltip: 'Account',
      itemBuilder: (_) => [PopupMenuItem(onTap: () => signOutSafely(context, ref), child: const Text('Sign out'))],
      child: CircleAvatar(
        radius: 24,
        backgroundColor: Palette.primary,
        child: Text(
          user.initials,
          semanticsLabel: 'Account',
          style: textStyle(16, weight: FontWeight.w600, color: Colors.white),
        ),
      ),
    );
  }
}

class _Progress extends StatelessWidget {
  const _Progress({required this.done, required this.total, required this.orders});

  final int done;
  final int total;
  final List<Order> orders;

  @override
  Widget build(BuildContext context) {
    final figures = textStyle(24, weight: FontWeight.w700, color: Palette.onSky);
    return Panel(
      color: Palette.sky,
      radius: 36,
      padding: const EdgeInsets.fromLTRB(24, 8, 24, 22),
      child: Column(
        children: [
          Image.asset('assets/art/map.png', height: 190, excludeFromSemantics: true),
          const SizedBox(height: 8),
          Row(
            children: [
              Expanded(child: Text('$done of $total visits', style: figures)),
              Text(fromPaise(totalOf(orders)), style: figures),
            ],
          ),
          const SizedBox(height: 10),
          WaveProgress(value: total == 0 ? 0 : done / total),
        ],
      ),
    );
  }
}

class _NextStop extends StatelessWidget {
  const _NextStop(this.stop, {required this.onOpen});

  final Stop stop;
  final VoidCallback onOpen;

  @override
  Widget build(BuildContext context) {
    return Panel(
      color: Palette.primary,
      radius: 36,
      padding: const EdgeInsets.fromLTRB(24, 20, 12, 20),
      child: Row(
        children: [
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Next stop',
                  style: textStyle(15, weight: FontWeight.w500, color: Palette.sky),
                ),
                Text(
                  stop.customer.name,
                  style: textStyle(24, weight: FontWeight.w700, color: Colors.white),
                ),
                if (stop.customer.address != null)
                  Text(stop.customer.address!, style: textStyle(15, color: Palette.sky)),
                const SizedBox(height: 14),
                FilledButton(
                  onPressed: onOpen,
                  style: FilledButton.styleFrom(
                    minimumSize: const Size(0, 48),
                    backgroundColor: Colors.white,
                    foregroundColor: Palette.primary,
                  ),
                  child: const Text('Open customer'),
                ),
              ],
            ),
          ),
          Image.asset('assets/art/shop.png', width: 124, excludeFromSemantics: true),
        ],
      ),
    );
  }
}
