import 'package:material_ui/material_ui.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../theme.dart';
import '../sync/operation.dart';
import '../sync/phone_store.dart';

class Product {
  Product.fromJson(Map<String, dynamic> json)
    : id = json['id'] as String,
      name = json['name'] as String,
      pack = json['pack'] as String,
      category = json['category'] as String,
      pricePaise = json['pricePaise'] as int,
      stock = json['stock'] as int;

  final String id;
  final String name;
  final String pack;
  final String category;
  final int pricePaise;

  /// As of the last sync. Other reps sell from the same shelf, so the server decides.
  final int stock;

  String get fullName => '$name $pack';
}

final productsProvider = StreamProvider.autoDispose<List<Product>>(
  (ref) => ref
      .watch(phoneStoreProvider)
      .watchAll(RecordType.product)
      .map((records) => records.map(Product.fromJson).toList()..sort((a, b) => a.fullName.compareTo(b.fullName))),
);

class ProductPicture extends StatelessWidget {
  const ProductPicture(this.category, {super.key});

  final String category;

  @override
  Widget build(BuildContext context) {
    final (picture, color) = switch (category) {
      'OIL' => ('oil', const Color(0xFFFFEFC2)),
      'PULSES' => ('dal', Palette.peach),
      'SOAP' => ('soap', const Color(0xFFD6E9FF)),
      _ => (null, Palette.quiet),
    };
    return Container(
      width: 60,
      height: 60,
      padding: const EdgeInsets.all(5),
      decoration: BoxDecoration(color: color, borderRadius: BorderRadius.circular(18)),
      child: picture == null
          ? const Icon(Icons.inventory_2_outlined, color: Palette.muted)
          : Image.asset('assets/art/$picture.png', excludeFromSemantics: true),
    );
  }
}
