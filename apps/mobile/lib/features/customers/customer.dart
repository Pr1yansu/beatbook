import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../sync/operation.dart';
import '../sync/phone_store.dart';

class Customer {
  const Customer({
    required this.id,
    required this.name,
    required this.ownerName,
    required this.phone,
    required this.address,
    required this.area,
  });

  Customer.fromJson(Map<String, dynamic> json)
    : id = json['id'] as String,
      name = json['name'] as String,
      ownerName = json['ownerName'] as String?,
      phone = json['phone'] as String?,
      address = json['address'] as String?,
      area = json['area'] as String?;

  final String id;
  final String name;
  final String? ownerName;
  final String? phone;
  final String? address;
  final String? area;

  String get place => [address, area].nonNulls.join(', ');

  Map<String, String?> get fields => {
    'name': name,
    'ownerName': ownerName,
    'phone': phone,
    'address': address,
    'area': area,
  };
}

/// Every shop, by name.
final customersProvider = StreamProvider.autoDispose<List<Customer>>(
  (ref) => ref
      .watch(phoneStoreProvider)
      .watchAll(RecordType.customer)
      .map(
        (records) =>
            records.map(Customer.fromJson).toList()
              ..sort((a, b) => a.name.toLowerCase().compareTo(b.name.toLowerCase())),
      ),
);

/// Null if the shop is not on this phone.
final customerProvider = StreamProvider.autoDispose.family<Customer?, String>(
  (ref, id) => ref
      .watch(phoneStoreProvider)
      .watchOne(RecordType.customer, id)
      .map((record) => record == null ? null : Customer.fromJson(record)),
);

/// Sends only what changed, with what it was before. The server can then tell an ordinary edit
/// from one that would undo somebody else's.
NewOperation? customerEdit(Customer before, Map<String, String?> after) {
  final changed = {
    for (final MapEntry(key: name, value: from) in before.fields.entries)
      if (after[name] != from) name: {'from': from, 'to': after[name]},
  };
  if (changed.isEmpty) {
    return null;
  }
  return NewOperation(
    type: OperationType.editCustomer,
    recordId: before.id,
    title: 'Edited ${before.name}',
    details: {'fields': changed},
    shown: {for (final name in changed.keys) name: after[name]},
  );
}
