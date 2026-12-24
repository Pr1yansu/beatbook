import 'package:beatbook/app.dart';
import 'package:beatbook/core/business_day.dart';
import 'package:beatbook/features/leads/lead.dart';
import 'package:beatbook/features/sync/sync.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

import 'support/fake_office.dart';
import 'support/fake_phone.dart';
import 'support/fake_server.dart';

Json _stop(int position, String shop) => {
  'id': 'stop$position',
  'customerId': shop,
  'weekday': BusinessDay.weekday,
  'position': position,
};

Json _visitToday(String shop) => {
  'id': 'visit',
  'customerId': shop,
  'repId': 'u1',
  'repName': 'Ravi Kumar',
  'checkedInAt': DateTime.now().toUtc().toIso8601String(),
  'outcome': 'NO_NEED',
  'note': null,
};

void main() {
  late FakePhone phone;
  late FakeOffice office;

  setUp(() {
    phone = FakePhone();
    office = FakeOffice([
      ('CUSTOMER', customer('sharma', 'Sharma Store', address: 'Karve Road')),
      ('CUSTOMER', customer('laxmi', 'Laxmi Stores')),
      ('CUSTOMER', customer('omsai', 'Om Sai')),
      ('ROUTE_STOP', _stop(1, 'sharma')),
      ('ROUTE_STOP', _stop(2, 'laxmi')),
      ('ROUTE_STOP', _stop(3, 'omsai')),
      ('ROUTE_STOP', {..._stop(4, 'omsai'), 'weekday': BusinessDay.weekday % 7 + 1}),
      ('VISIT', _visitToday('sharma')),
    ]);
    office.server.routes['POST /auth/login'] = (_) => ok({'accessToken': 'a', 'refreshToken': 'r', 'user': ravi});
  });

  Future<void> open(WidgetTester tester) async {
    await tester.pumpWidget(
      ProviderScope(
        key: UniqueKey(),
        retry: (_, _) => null,
        overrides: phone.overrides(office.server),
        child: const BeatbookApp(),
      ),
    );
    await tester.pumpAndSettle();
  }

  Future<void> signIn(WidgetTester tester) async {
    await tester.enterText(find.widgetWithText(TextFormField, 'Mobile number'), '9000000001');
    await tester.enterText(find.widgetWithText(TextFormField, 'PIN'), '1234');
    await tester.ensureVisible(find.widgetWithText(FilledButton, 'Sign in'));
    await tester.tap(find.widgetWithText(FilledButton, 'Sign in'));
    await tester.pumpAndSettle();
  }

  Future<void> addLeadWithoutSignal(WidgetTester tester) async {
    office.hasSignal = false;
    final app = ProviderScope.containerOf(tester.element(find.byType(NavigationBar)));
    await app.read(syncProvider.notifier).queue([
      newLead(name: 'Green Basket', phone: null, valueRupees: 9000, note: null),
    ]);
    await tester.pumpAndSettle();
  }

  Future<void> signOut(WidgetTester tester) async {
    await tester.tap(find.byTooltip('Account'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Sign out'));
    await tester.pumpAndSettle();
  }

  testWidgets('a rep signs in and sees the day', (tester) async {
    phone = FakePhone(signedIn: false);
    await open(tester);
    await signIn(tester);

    expect(find.text('1 down, 2 to go'), findsOneWidget);
    expect(find.text('1 of 3 visits'), findsOneWidget);
    expect(find.text('Next stop'), findsOneWidget);
    expect(find.text('Laxmi Stores'), findsOneWidget);
  });

  testWidgets('a manager is sent to the web app instead', (tester) async {
    phone = FakePhone(signedIn: false);
    office.server.routes['POST /auth/login'] = (_) => ok({
      'accessToken': 'a',
      'refreshToken': 'r',
      'user': {...ravi, 'role': 'MANAGER'},
    });
    await open(tester);
    await signIn(tester);

    expect(find.textContaining('for sales reps'), findsOneWidget);
    expect(phone.tokens.tokens, isNull);
  });

  testWidgets('the app opens with the whole day when there is no signal', (tester) async {
    await open(tester);
    office.hasSignal = false;
    await open(tester);

    expect(find.text('1 down, 2 to go'), findsOneWidget);
  });

  testWidgets('no signal at the very first start offers another try', (tester) async {
    office.hasSignal = false;
    await open(tester);
    expect(find.textContaining('No connection'), findsOneWidget);

    office.hasSignal = true;
    await tester.tap(find.text('Try again'));
    await tester.pumpAndSettle();
    expect(find.text('1 down, 2 to go'), findsOneWidget);
  });

  testWidgets('a sign-in that was ended elsewhere returns to the sign-in screen', (tester) async {
    office.server.routes['GET /sync/pull'] = (_) => problem(401, 'Expired');
    office.server.routes['POST /auth/refresh'] = (_) => problem(401, 'Ended');
    await open(tester);

    expect(find.widgetWithText(FilledButton, 'Sign in'), findsOneWidget);
  });

  testWidgets('refused work explains itself and can be removed', (tester) async {
    office.decide = (_) => {'status': 'REFUSED', 'message': 'You already have this lead'};
    await open(tester);
    await addLeadWithoutSignal(tester);
    await tester.tap(find.text('Sync'));
    await tester.pumpAndSettle();
    expect(find.text('1 waiting to send'), findsOneWidget);

    office.hasSignal = true;
    await tester.tap(find.text('Sync now'));
    await tester.pumpAndSettle();
    expect(find.text('You already have this lead'), findsOneWidget);

    await tester.tap(find.text('Remove'));
    await tester.pumpAndSettle();
    expect(find.text('You already have this lead'), findsNothing);
  });

  testWidgets('signing out warns before unsent work is deleted', (tester) async {
    await open(tester);
    await addLeadWithoutSignal(tester);

    await signOut(tester);
    expect(find.text('Sign out and lose work?'), findsOneWidget);
    await tester.tap(find.text('Stay signed in'));
    await tester.pumpAndSettle();
    expect(phone.tokens.tokens, isNotNull);

    office.hasSignal = true;
    await signOut(tester);
    expect(office.received, hasLength(1));
    expect(find.widgetWithText(FilledButton, 'Sign in'), findsOneWidget);
  });

  testWidgets('Today still fits when the phone uses large text', (tester) async {
    tester.platformDispatcher.textScaleFactorTestValue = 2;
    addTearDown(tester.platformDispatcher.clearTextScaleFactorTestValue);
    tester.view
      ..physicalSize = const Size(1080, 2400)
      ..devicePixelRatio = 3;
    addTearDown(tester.view.reset);

    await open(tester);
    await tester.tap(find.text('Sync'));
    await tester.pumpAndSettle();

    expect(tester.takeException(), isNull);
  });
}
