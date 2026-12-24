import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/format.dart';
import '../../theme.dart';
import '../../widgets/panel.dart';
import '../customers/customer.dart';
import '../customers/customer_screen.dart';
import '../leads/lead.dart';
import '../leads/lead_sheet.dart';
import 'alerts.dart';
import 'notification.dart';

class NotificationsScreen extends ConsumerStatefulWidget {
  const NotificationsScreen({super.key});

  @override
  ConsumerState<NotificationsScreen> createState() => _NotificationsScreenState();
}

class _NotificationsScreenState extends ConsumerState<NotificationsScreen> {
  String? _marked;

  @override
  void initState() {
    super.initState();
    // The Today screen has usually loaded them already, so waiting for the next change is not enough.
    ref.listenManual(noticesProvider, (_, next) => next.whenData(_seen), fireImmediately: true);
  }

  /// Also covers news that arrives while the rep is looking.
  void _seen(List<Notice> notices) {
    if (notices.isEmpty || notices.first.isRead || notices.first.id == _marked) {
      return;
    }
    _marked = notices.first.id;
    markRead(ref, notices.first);
    ref.read(alertsProvider).clear();
  }

  @override
  Widget build(BuildContext context) {
    final notices = ref.watch(noticesProvider).value;
    return Scaffold(
      appBar: AppBar(title: const Text('Notifications')),
      body: switch (notices) {
        null => const Center(child: CircularProgressIndicator()),
        [] => Padding(
          padding: const EdgeInsets.all(24),
          child: Text(
            'Nothing yet. You hear here when the office confirms an order or gives you a lead.',
            style: textStyle(16, color: Palette.muted),
          ),
        ),
        _ => ListView(
          padding: const EdgeInsets.fromLTRB(16, 8, 16, 24),
          children: [
            RowGroup(children: [for (final notice in notices) _NoticeRow(notice)]),
          ],
        ),
      },
    );
  }
}

class _NoticeRow extends ConsumerWidget {
  const _NoticeRow(this.notice);

  final Notice notice;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final (icon, color, iconColor) = notice.look;
    return InfoRow(
      leading: RoundMark.icon(icon, color: color, iconColor: iconColor),
      title: notice.title,
      subtitle: '${notice.body}\n${shortDate(notice.at)}, ${clockTime(notice.at)}',
      trailing: notice.isRead ? null : const Tag('New', color: Palette.sky, textColor: Palette.onSky),
      onTap: _opener(context, ref),
    );
  }

  /// Null when the shop or lead is no longer on this phone.
  VoidCallback? _opener(BuildContext context, WidgetRef ref) {
    final customers = ref.watch(customersProvider).value ?? const <Customer>[];
    if (customers.any((customer) => customer.id == notice.recordId)) {
      return () =>
          Navigator.of(context).push(MaterialPageRoute<void>(builder: (_) => CustomerScreen(id: notice.recordId)));
    }
    final lead = (ref.watch(leadsProvider).value ?? const <Lead>[])
        .where((lead) => lead.id == notice.recordId)
        .firstOrNull;
    return lead == null
        ? null
        : () => showModalBottomSheet<void>(
            context: context,
            showDragHandle: true,
            isScrollControlled: true,
            builder: (_) => LeadSheet(lead: lead),
          );
  }
}
