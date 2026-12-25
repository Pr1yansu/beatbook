import 'dart:convert';

import 'package:http/http.dart' as http;

import 'fake_server.dart';

typedef Json = Map<String, dynamic>;

/// The server's side of syncing: hands out changes in order, and answers each operation once.
class FakeOffice {
  FakeOffice([List<(String, Json)> records = const []]) {
    for (final (type, record) in records) {
      change(type, record['id'] as String, record);
    }
  }

  late final server = FakeServer({
    'GET /sync/pull': _pull,
    'POST /sync/push': _push,
    'POST /auth/logout': (_) => ok(null),
    'GET /auth/social': (_) => ok([]),
  });

  bool hasSignal = true;

  /// The next push is saved, but its answer never reaches the phone.
  bool losesNextReply = false;

  /// Decides what happens to an operation. By default everything is accepted as it is.
  Json Function(Json operation) decide = (_) => {'status': 'APPLIED'};

  /// Every operation in the order it was first seen.
  final received = <Json>[];

  final _changes = <Json>[];
  final _answers = <String, Json>{};

  void change(String type, String id, Json? record) => _changes.add({'type': type, 'id': id, 'record': record});

  Answer _pull(Call call) {
    _needsSignal();
    final cursor = int.parse(call.query['cursor']!);
    return ok({'changes': _changes.skip(cursor).toList(), 'cursor': _changes.length, 'hasMore': false});
  }

  Answer _push(Call call) {
    _needsSignal();
    final answers = [
      for (final operation in (call.body!['operations'] as List).cast<Json>())
        _answers.putIfAbsent(operation['id'] as String, () {
          received.add(jsonDecode(jsonEncode(operation)) as Json);
          return {'id': operation['id'], 'message': null, 'record': null, ...decide(operation)};
        }),
    ];
    if (losesNextReply) {
      losesNextReply = false;
      noSignal();
    }
    return ok({'answers': answers});
  }

  void _needsSignal() {
    if (!hasSignal) {
      throw http.ClientException('No signal');
    }
  }
}

Json customer(String id, String name, {String? phone, String? address}) => {
  'id': id,
  'name': name,
  'ownerName': null,
  'phone': phone,
  'address': address,
  'area': 'Kothrud',
};

Json product({int stock = 500, int pricePaise = 14200}) => {
  'id': 'oil',
  'name': 'Sunflower oil',
  'pack': '1 L',
  'category': 'OIL',
  'pricePaise': pricePaise,
  'stock': stock,
};

/// The order as the server saves it, at the server's price.
Json savedOrder(Json operation, {int pricePaise = 14200}) {
  final details = operation['details'] as Json;
  final quantity = ((details['lines'] as List).single as Json)['quantity'] as int;
  return {
    'id': operation['recordId'],
    'customerId': details['customerId'],
    'repId': 'u1',
    'placedAt': details['placedAt'],
    'totalPaise': pricePaise * quantity,
    'lines': [
      {'productName': 'Sunflower oil 1 L', 'quantity': quantity, 'totalPaise': pricePaise * quantity},
    ],
  };
}
