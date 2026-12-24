import 'package:material_ui/material_ui.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:uuid/uuid.dart';

import '../../theme.dart';
import '../sync/operation.dart';
import '../sync/phone_store.dart';

enum Stage {
  newLead('NEW', 'New', Palette.sky, Palette.onSky),
  contacted('CONTACTED', 'Contacted', Palette.violet, Palette.onViolet),
  quoted('QUOTED', 'Quoted', Palette.butter, Palette.onButter),
  won('WON', 'Won', Palette.mint, Palette.onMint),
  lost('LOST', 'Lost', Palette.peach, Palette.onPeach);

  const Stage(this.code, this.label, this.color, this.textColor);

  final String code;
  final String label;
  final Color color;
  final Color textColor;

  bool get isOpen => this != won && this != lost;

  /// Where a lead can go from here. The server checks the same rules again.
  List<Stage> get next => switch (this) {
    newLead => const [contacted, quoted, lost],
    contacted => const [newLead, quoted, lost],
    quoted => const [newLead, contacted, won, lost],
    won => const [],
    lost => const [contacted],
  };

  static Stage fromJson(String code) => values.firstWhere((stage) => stage.code == code);
}

class Lead {
  Lead.fromJson(Map<String, dynamic> json)
    : id = json['id'] as String,
      name = json['name'] as String,
      phone = json['phone'] as String?,
      note = json['note'] as String?,
      valueRupees = json['valueRupees'] as int,
      stage = Stage.fromJson(json['stage'] as String);

  final String id;
  final String name;
  final String? phone;
  final String? note;
  final int valueRupees;
  final Stage stage;
}

final leadsProvider = StreamProvider.autoDispose<List<Lead>>(
  (ref) => ref
      .watch(phoneStoreProvider)
      .watchAll(RecordType.lead)
      .map((records) => records.map(Lead.fromJson).toList()..sort((a, b) => b.valueRupees.compareTo(a.valueRupees))),
);

NewOperation newLead({required String name, required String? phone, required int valueRupees, required String? note}) {
  final details = {'name': name, 'phone': phone, 'valueRupees': valueRupees, 'note': note};
  final id = const Uuid().v4();
  return NewOperation(
    type: OperationType.addLead,
    recordId: id,
    title: 'New lead, $name',
    details: details,
    shown: {'id': id, ...details, 'stage': Stage.newLead.code},
  );
}

NewOperation moveLead(Lead lead, Stage to) => NewOperation(
  type: OperationType.moveLead,
  recordId: lead.id,
  title: '${lead.name} to ${to.label}',
  details: {'stage': to.code},
  shown: {'stage': to.code},
);
