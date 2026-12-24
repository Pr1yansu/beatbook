import 'dart:async';

import 'package:material_ui/material_ui.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'core/database.dart';
import 'features/customers/customers_screen.dart';
import 'features/leads/leads_screen.dart';
import 'features/notifications/alerts.dart';
import 'features/notifications/notifications_screen.dart';
import 'features/session/session.dart';
import 'features/session/sign_in_screen.dart';
import 'features/sync/background_sync.dart';
import 'features/sync/sync.dart';
import 'features/sync/sync_screen.dart';
import 'features/today/today.dart';
import 'features/today/today_screen.dart';
import 'theme.dart';
import 'widgets/problem_view.dart';

class BeatbookApp extends StatelessWidget {
  const BeatbookApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Beatbook',
      theme: beatbookTheme(),
      debugShowCheckedModeBanner: false,
      home: const _Gate(),
    );
  }
}

/// Shows the sign-in screen or the app, depending on whether someone is signed in.
class _Gate extends ConsumerWidget {
  const _Gate();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    // Signing out can happen on any screen, for example when a token has been revoked.
    ref.listen(sessionProvider, (_, next) {
      if (next.hasValue && next.value == null) {
        Navigator.of(context).popUntil((route) => route.isFirst);
      }
    });

    return switch (ref.watch(sessionProvider)) {
      AsyncData(value: null) => const SignInScreen(),
      AsyncData() => const _Home(),
      AsyncError(:final error) => Scaffold(
        body: ProblemView(error: error, onRetry: () => ref.invalidate(sessionProvider)),
      ),
      _ => const Scaffold(body: Center(child: CircularProgressIndicator())),
    };
  }
}

class _Home extends ConsumerStatefulWidget {
  const _Home();

  @override
  ConsumerState<_Home> createState() => _HomeState();
}

class _HomeState extends ConsumerState<_Home> {
  int _tab = 0;
  late final AppLifecycleListener _lifecycle;
  late final StreamSubscription<void> _openedAlerts;
  late final BackgroundSync _background;

  @override
  void initState() {
    super.initState();
    _lifecycle = AppLifecycleListener(
      onResume: () {
        // It may be a new day since the app was last open.
        ref.invalidate(routeProvider);
        ref.invalidate(todaysOrdersProvider);
        ref.read(syncProvider.notifier).run();
      },
    );
    final alerts = ref.read(alertsProvider);
    _openedAlerts = alerts.opened.listen((_) => _showNotifications());
    unawaited(alerts.askPermission());
    _background = ref.read(backgroundSyncProvider);
    unawaited(_background.start(() => ref.read(syncProvider.notifier).run()));
  }

  void _showNotifications() {
    Navigator.of(context).push(MaterialPageRoute<void>(builder: (_) => const NotificationsScreen()));
  }

  @override
  void dispose() {
    _lifecycle.dispose();
    _openedAlerts.cancel();
    unawaited(_background.stop());
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final sync = ref.watch(syncProvider);
    final syncedAt = ref.watch(syncedAtProvider);
    if (syncedAt.isLoading) {
      return const Scaffold(body: Center(child: CircularProgressIndicator()));
    }
    if (syncedAt.value == null) {
      return Scaffold(body: _FirstSync(sync));
    }

    return Scaffold(
      body: SafeArea(
        child: switch (_tab) {
          0 => const TodayScreen(),
          1 => const CustomersScreen(),
          2 => const LeadsScreen(),
          _ => const SyncScreen(),
        },
      ),
      bottomNavigationBar: NavigationBar(
        selectedIndex: _tab,
        onDestinationSelected: (tab) => setState(() => _tab = tab),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.map_outlined), selectedIcon: Icon(Icons.map), label: 'Today'),
          NavigationDestination(icon: Icon(Icons.group_outlined), selectedIcon: Icon(Icons.group), label: 'Customers'),
          NavigationDestination(
            icon: Icon(Icons.filter_alt_outlined),
            selectedIcon: Icon(Icons.filter_alt),
            label: 'Leads',
          ),
          NavigationDestination(icon: _SyncIcon(), label: 'Sync'),
        ],
      ),
    );
  }
}

/// Only once per phone and rep. After this the app always has something to show.
class _FirstSync extends ConsumerWidget {
  const _FirstSync(this.sync);

  final SyncState sync;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    if (sync.problem != null && !sync.busy) {
      return ProblemView(error: sync.problem!, onRetry: ref.read(syncProvider.notifier).run);
    }
    return Center(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          const CircularProgressIndicator(),
          const SizedBox(height: 20),
          Text('Getting your shops and route', style: Theme.of(context).textTheme.titleMedium),
        ],
      ),
    );
  }
}

/// Counts what the rep should know about: work still waiting, and work that was refused.
class _SyncIcon extends ConsumerWidget {
  const _SyncIcon();

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final operations = ref.watch(operationsProvider).value ?? const [];
    final refused = operations.any((operation) => operation.status == OperationStatus.refused);
    final count = operations
        .where((operation) => const [OperationStatus.waiting, OperationStatus.refused].contains(operation.status))
        .length;
    return Badge.count(
      count: count,
      isLabelVisible: count > 0,
      backgroundColor: refused ? Palette.danger : Palette.onButter,
      child: Icon(count == 0 ? Icons.cloud_done_outlined : Icons.cloud_upload_outlined),
    );
  }
}
