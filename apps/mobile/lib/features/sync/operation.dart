import 'dart:convert';

import 'package:uuid/uuid.dart';

typedef Json = Map<String, dynamic>;

Json jsonOf(String text) => jsonDecode(text) as Json;

enum RecordType {
  customer('CUSTOMER'),
  lead('LEAD'),
  product('PRODUCT'),
  routeStop('ROUTE_STOP'),
  visit('VISIT'),
  order('ORDER'),
  conflict('CONFLICT'),
  notification('NOTIFICATION');

  const RecordType(this.code);

  final String code;
}

enum OperationType {
  saveVisit('SAVE_VISIT', RecordType.visit),
  placeOrder('PLACE_ORDER', RecordType.order),
  addLead('ADD_LEAD', RecordType.lead),
  moveLead('MOVE_LEAD', RecordType.lead),
  editCustomer('EDIT_CUSTOMER', RecordType.customer);

  const OperationType(this.code, this.recordType);

  final String code;
  final RecordType recordType;
}

/// One thing the rep did, on its way to the server.
class NewOperation {
  NewOperation({
    required this.type,
    required this.recordId,
    required this.title,
    required this.details,
    required this.shown,
    this.customerId,
  }) : id = const Uuid().v4();

  final String id;
  final OperationType type;
  final String recordId;
  final String title;
  final String? customerId;

  /// What the server needs to know.
  final Json details;

  /// The fields of the record as the rep should see them until the server answers.
  final Json shown;
}
