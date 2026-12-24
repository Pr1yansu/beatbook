import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/format.dart';
import '../customers/customer.dart';
import '../leads/lead.dart';
import 'operation.dart';
import 'phone_store.dart';

/// The rep and the office changed the same thing. Until a manager picks one, the office version is in use.
class Conflict {
  Conflict.fromJson(Map<String, dynamic> json)
    : recordId = json['recordId'] as String,
      field = json['field'] as String,
      repValue = json['repValue'] as String?;

  final String recordId;
  final String field;
  final String? repValue;

  String get fieldName => switch (field) {
    'ownerName' => "owner's name",
    'phone' => 'phone number',
    'valueRupees' => 'expected value',
    _ => field,
  };

  String get shownValue => switch (repValue) {
    null => 'nothing',
    final value when field == 'phone' => phoneNumber(value),
    final value when field == 'valueRupees' => rupees(int.parse(value)),
    final value => value,
  };
}

final conflictsProvider = StreamProvider.autoDispose<List<Conflict>>(
  (ref) => ref
      .watch(phoneStoreProvider)
      .watchAll(RecordType.conflict)
      .map((records) => records.map(Conflict.fromJson).toList()),
);

/// Names of everything a conflict can be about.
final recordNamesProvider = Provider.autoDispose<Map<String, String>>(
  (ref) => {
    for (final customer in ref.watch(customersProvider).value ?? const <Customer>[]) customer.id: customer.name,
    for (final lead in ref.watch(leadsProvider).value ?? const <Lead>[]) lead.id: lead.name,
  },
);
