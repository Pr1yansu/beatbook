import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:uuid/uuid.dart';

import '../customers/customer.dart';
import '../sync/operation.dart';
import '../sync/phone_store.dart';
import 'product.dart';

class Order {
  Order.fromJson(Map<String, dynamic> json)
    : id = json['id'] as String,
      customerId = json['customerId'] as String,
      repId = json['repId'] as String,
      placedAt = DateTime.parse(json['placedAt'] as String),
      totalPaise = json['totalPaise'] as int,
      lines = (json['lines'] as List).cast<Map<String, dynamic>>().map(OrderLine.fromJson).toList();

  final String id;
  final String customerId;
  final String repId;
  final DateTime placedAt;
  final int totalPaise;
  final List<OrderLine> lines;

  int get itemCount => lines.fold(0, (count, line) => count + line.quantity);
}

class OrderLine {
  OrderLine.fromJson(Map<String, dynamic> json)
    : productName = json['productName'] as String,
      quantity = json['quantity'] as int,
      totalPaise = json['totalPaise'] as int;

  final String productName;
  final int quantity;
  final int totalPaise;
}

int totalOf(Iterable<Order> orders) => orders.fold(0, (total, order) => total + order.totalPaise);

/// An order the rep is still filling in.
class OrderDraft {
  OrderDraft({required this.visitId}) : id = const Uuid().v4();

  static const maxQuantity = 10000;

  final String id;
  final String visitId;
  Map<Product, int> _quantities = {};

  int quantityOf(Product product) => _quantities[product] ?? 0;

  void setQuantity(Product product, int quantity) {
    if (quantity <= 0) {
      _quantities.remove(product);
    } else {
      _quantities[product] = quantity.clamp(1, maxQuantity);
    }
  }

  /// Moves the order onto a price list that just changed. Products that are no longer sold drop out.
  void useProducts(List<Product> products) {
    final byId = {for (final MapEntry(:key, :value) in _quantities.entries) key.id: value};
    _quantities = {for (final product in products) product: ?byId[product.id]};
  }

  bool get isEmpty => _quantities.isEmpty;

  int get itemCount => _quantities.values.fold(0, (count, quantity) => count + quantity);

  /// What the prices on this phone add up to. The server has the final say.
  int get expectedPaise => _quantities.entries.fold(0, (total, entry) => total + entry.key.pricePaise * entry.value);

  NewOperation toOperation({required Customer customer, required String repId}) {
    final placedAt = DateTime.now().toUtc().toIso8601String();
    final link = {'customerId': customer.id, 'visitId': visitId, 'placedAt': placedAt};
    return NewOperation(
      type: OperationType.placeOrder,
      recordId: id,
      customerId: customer.id,
      title: 'Order, ${customer.name}',
      // No prices, because the server's price list decides them.
      details: {
        ...link,
        'lines': [
          for (final MapEntry(key: product, value: quantity) in _quantities.entries)
            {'productId': product.id, 'quantity': quantity},
        ],
      },
      shown: {
        'id': id,
        ...link,
        'repId': repId,
        'totalPaise': expectedPaise,
        'lines': [
          for (final MapEntry(key: product, value: quantity) in _quantities.entries)
            {'productName': product.fullName, 'quantity': quantity, 'totalPaise': product.pricePaise * quantity},
        ],
      },
    );
  }
}

final orderProvider = StreamProvider.autoDispose.family<Order?, String>(
  (ref, id) => ref
      .watch(phoneStoreProvider)
      .watchOne(RecordType.order, id)
      .map((record) => record == null ? null : Order.fromJson(record)),
);
