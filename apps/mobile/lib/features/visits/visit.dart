import 'package:uuid/uuid.dart';

import '../customers/customer.dart';
import '../session/session.dart';
import '../sync/operation.dart';
import 'locator.dart';

enum Outcome {
  ordered('ORDERED', 'Took order'),
  closed('CLOSED', 'Closed'),
  noNeed('NO_NEED', 'No need');

  const Outcome(this.code, this.label);

  final String code;
  final String label;

  static Outcome fromJson(String code) => values.firstWhere((outcome) => outcome.code == code);
}

class Visit {
  Visit.fromJson(Map<String, dynamic> json)
    : id = json['id'] as String,
      customerId = json['customerId'] as String,
      repId = json['repId'] as String,
      repName = json['repName'] as String,
      checkedInAt = DateTime.parse(json['checkedInAt'] as String),
      outcome = Outcome.fromJson(json['outcome'] as String),
      note = json['note'] as String?;

  final String id;
  final String customerId;
  final String repId;
  final String repName;
  final DateTime checkedInAt;
  final Outcome outcome;
  final String? note;
}

/// A visit the rep is still working on. The phone picks the id, so it needs no signal to have one.
class VisitDraft {
  VisitDraft() : id = const Uuid().v4(), checkedInAt = DateTime.now();

  final String id;
  final DateTime checkedInAt;

  Outcome? outcome;
  String? note;
  Place? place;

  NewOperation toOperation({required Customer customer, required User rep}) {
    final visit = {
      'customerId': customer.id,
      'checkedInAt': checkedInAt.toUtc().toIso8601String(),
      'outcome': outcome!.code,
      'note': note,
    };
    return NewOperation(
      type: OperationType.saveVisit,
      recordId: id,
      customerId: customer.id,
      title: 'Visit, ${customer.name}',
      details: {
        ...visit,
        'latitude': place?.latitude,
        'longitude': place?.longitude,
        'accuracyMetres': place?.accuracyMetres,
      },
      shown: {'id': id, ...visit, 'repId': rep.id, 'repName': rep.name},
    );
  }
}
