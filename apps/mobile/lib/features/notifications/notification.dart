import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/api_client.dart';
import '../../core/api_problem.dart';
import '../../theme.dart';
import '../sync/operation.dart';
import '../sync/phone_store.dart';
import '../sync/sync.dart';

/// Something the office did that this rep should know about. It arrives with everything else that syncs.
class Notice {
  Notice.fromJson(Json json)
    : id = json['id'] as String,
      kind = json['kind'] as String,
      title = json['title'] as String,
      body = json['body'] as String,
      recordId = json['recordId'] as String,
      sentAt = json['createdAt'] as String,
      isRead = json['readAt'] != null;

  final String id;
  final String kind;
  final String title;
  final String body;

  /// The shop or the lead it is about.
  final String recordId;

  /// Kept as the server wrote it, because it is more exact than a DateTime.
  final String sentAt;
  final bool isRead;

  DateTime get at => DateTime.parse(sentAt);

  (IconData, Color, Color) get look => switch (kind) {
    'ORDER_CONFIRMED' => (Icons.check, Palette.mint, Palette.onMint),
    'ORDER_PACKED' => (Icons.inventory_2_outlined, Palette.mint, Palette.onMint),
    'LEAD_GIVEN' => (Icons.filter_alt_outlined, Palette.violet, Palette.onViolet),
    'CONFLICT_SETTLED' => (Icons.call_split, Palette.butter, Palette.onButter),
    _ => (Icons.notifications_outlined, Palette.sky, Palette.onSky),
  };
}

/// Newest first.
final noticesProvider = StreamProvider.autoDispose<List<Notice>>(
  (ref) => ref
      .watch(phoneStoreProvider)
      .watchAll(RecordType.notification)
      .map((records) => records.map(Notice.fromJson).toList()..sort((a, b) => b.at.compareTo(a.at))),
);

final unreadProvider = Provider.autoDispose<int>(
  (ref) => (ref.watch(noticesProvider).value ?? const []).where((notice) => !notice.isRead).length,
);

/// Without signal they stay unread, and are marked the next time the rep looks.
Future<void> markRead(WidgetRef ref, Notice newest) async {
  final sync = ref.read(syncProvider.notifier);
  try {
    await ref.read(apiProvider).put('/notifications/read', {'upTo': newest.sentAt});
    await sync.run();
  } on ApiProblem {
    return;
  }
}
