import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../orders/order.dart';
import '../sync/operation.dart';
import '../sync/phone_store.dart';
import '../visits/visit.dart';

/// One line in a shop's history: a visit or an order.
sealed class HistoryEntry {
  DateTime get at;
}

class VisitEntry extends HistoryEntry {
  VisitEntry(this.visit);

  final Visit visit;

  @override
  DateTime get at => visit.checkedInAt;
}

class OrderEntry extends HistoryEntry {
  OrderEntry(this.order);

  final Order order;

  @override
  DateTime get at => order.placedAt;
}

final _visitsAtProvider = StreamProvider.autoDispose.family<List<Visit>, String>(
  (ref, customerId) => ref
      .watch(phoneStoreProvider)
      .watchAll(RecordType.visit, customerId: customerId)
      .map((records) => records.map(Visit.fromJson).toList()),
);

final _ordersAtProvider = StreamProvider.autoDispose.family<List<Order>, String>(
  (ref, customerId) => ref
      .watch(phoneStoreProvider)
      .watchAll(RecordType.order, customerId: customerId)
      .map((records) => records.map(Order.fromJson).toList()),
);

/// Three months of visits and orders at one shop, newest first.
final historyProvider = FutureProvider.autoDispose.family<List<HistoryEntry>, String>((ref, customerId) async {
  final visits = ref.watch(_visitsAtProvider(customerId).future);
  final orders = ref.watch(_ordersAtProvider(customerId).future);
  return [for (final visit in await visits) VisitEntry(visit), for (final order in await orders) OrderEntry(order)]
    ..sort((a, b) => b.at.compareTo(a.at));
});
