import 'package:beatbook/app.dart';
import 'package:beatbook/features/leads/lead.dart';
import 'package:beatbook/features/session/session.dart';
import 'package:beatbook/features/sync/background_sync.dart';
import 'package:beatbook/features/sync/sync.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';

import 'support/fake_office.dart';
import 'support/fake_phone.dart';
import 'support/fake_server.dart';

Json _notice(String id, String title, {String? readAt}) => {
  'id': id,
  'kind': 'ORDER_CONFIRMED',
  'title': title,
  'body': 'The office confirmed the order for ₹994.',
  'recordId': 'sharma',
  'createdAt': '2026-12-25T09:30:00.123456Z',
  'readAt': readAt,
};

void main() {
  late FakePhone phone;
  late FakeOffice office;

  setUp(() {
    phone = FakePhone();
    office = FakeOffice([
      ('CUSTOMER', customer('sharma', 'Sharma Store')),
      ('NOTIFICATION', _notice('n1', 'Old news')),
    ]);
  });

  ProviderContainer closedApp() => ProviderContainer(retry: (_, _) => null, overrides: phone.overrides(office.server));

  test('a background sync alerts once, and never about old news', () async {
    await syncOnce(closedApp());
    expect(phone.alerts.shown, isEmpty);

    office.change('NOTIFICATION', 'n2', _notice('n2', 'Sharma Store: order confirmed'));
    await syncOnce(closedApp());
    await syncOnce(closedApp());
    expect(phone.alerts.shown, ['Sharma Store: order confirmed']);
  });

  test('a background sync sends waiting work, and says so if it is refused', () async {
    office.hasSignal = false;
    final app = closedApp();
    await app.read(sessionProvider.future);
    await app.read(syncProvider.notifier).queue([
      newLead(name: 'Green Basket', phone: null, valueRupees: 9000, note: null),
    ]);
    app.dispose();

    office
      ..hasSignal = true
      ..decide = (_) => {'status': 'REFUSED', 'message': 'You already have this lead'};
    await syncOnce(closedApp());
    expect(phone.alerts.shown, ['New lead, Green Basket: not saved']);
  });

  test('nothing happens in the background when nobody is signed in', () async {
    phone = FakePhone(signedIn: false);
    await syncOnce(closedApp());
    expect(office.server.calls, isEmpty);
  });

  testWidgets('tapping an alert opens the list and marks it read', (tester) async {
    office.server.routes['PUT /notifications/read'] = (call) {
      office.change('NOTIFICATION', 'n1', _notice('n1', 'Old news', readAt: '2026-12-25T10:00:00Z'));
      return ok(null);
    };
    await tester.pumpWidget(
      ProviderScope(retry: (_, _) => null, overrides: phone.overrides(office.server), child: const BeatbookApp()),
    );
    await tester.pumpAndSettle();
    expect(find.byTooltip('Notifications, 1 new'), findsOneWidget);

    phone.alerts.taps.add(null);
    await tester.pumpAndSettle();
    expect(find.text('Old news'), findsOneWidget);
    expect(office.server.callsTo('PUT /notifications/read').single.body, {'upTo': '2026-12-25T09:30:00.123456Z'});

    await tester.pageBack();
    await tester.pumpAndSettle();
    expect(find.byTooltip('Notifications'), findsOneWidget);
  });
}
