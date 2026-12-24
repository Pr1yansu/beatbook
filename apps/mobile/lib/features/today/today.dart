import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/business_day.dart';
import '../customers/customer.dart';
import '../orders/order.dart';
import '../session/session.dart';
import '../sync/operation.dart';
import '../sync/phone_store.dart';
import '../visits/visit.dart';

class Stop {
  const Stop({required this.customer, required this.outcome});

  final Customer customer;

  /// Null until the rep has been there today.
  final Outcome? outcome;

  bool get isDone => outcome != null;
}

final _routeStopsProvider = StreamProvider.autoDispose<List<Json>>(
  (ref) => ref.watch(phoneStoreProvider).watchAll(RecordType.routeStop),
);

final _myVisitsProvider = StreamProvider.autoDispose<List<Visit>>((ref) {
  final me = ref.watch(sessionProvider).value?.id;
  return ref
      .watch(phoneStoreProvider)
      .watchAll(RecordType.visit)
      .map((records) => records.where((record) => record['repId'] == me).map(Visit.fromJson).toList());
});

/// Today's shops in order. The phone holds the whole week, so this works without signal.
final routeProvider = FutureProvider.autoDispose<List<Stop>>((ref) async {
  final allStops = ref.watch(_routeStopsProvider.future);
  final allCustomers = ref.watch(customersProvider.future);
  final allVisits = ref.watch(_myVisitsProvider.future);

  final stops = (await allStops).where((stop) => stop['weekday'] == BusinessDay.weekday).toList()
    ..sort((a, b) => (a['position'] as int).compareTo(b['position'] as int));
  final customers = {for (final customer in await allCustomers) customer.id: customer};
  final visits = (await allVisits).where((visit) => BusinessDay.isToday(visit.checkedInAt)).toList()
    ..sort((a, b) => a.checkedInAt.compareTo(b.checkedInAt));
  // Two visits to one shop on one day: the later one counts.
  final outcomes = {for (final visit in visits) visit.customerId: visit.outcome};

  return [
    for (final stop in stops)
      if (customers[stop['customerId']] case final customer?) Stop(customer: customer, outcome: outcomes[customer.id]),
  ];
});

final todaysOrdersProvider = StreamProvider.autoDispose<List<Order>>((ref) {
  final me = ref.watch(sessionProvider).value?.id;
  return ref
      .watch(phoneStoreProvider)
      .watchAll(RecordType.order)
      .map(
        (records) => records
            .where((record) => record['repId'] == me)
            .map(Order.fromJson)
            .where((order) => BusinessDay.isToday(order.placedAt))
            .toList(),
      );
});
