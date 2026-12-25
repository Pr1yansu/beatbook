import 'dart:convert';

import 'package:beatbook/app.dart';
import 'package:beatbook/features/session/social.dart';
import 'package:crypto/crypto.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

import 'support/fake_office.dart';
import 'support/fake_phone.dart';
import 'support/fake_server.dart';

const _session = {'accessToken': 'a', 'refreshToken': 'r', 'user': ravi};

void main() {
  late FakePhone phone;
  late FakeOffice office;
  late List<Uri> opened;

  setUp(() {
    phone = FakePhone(signedIn: false);
    office = FakeOffice();
    office.server.routes['GET /auth/social'] = (_) => ok(['google', 'github']);
    opened = [];
  });

  Future<void> open(WidgetTester tester, {String? result = 'result'}) async {
    await tester.pumpWidget(
      ProviderScope(
        retry: (_, _) => null,
        overrides: [
          ...phone.overrides(office.server),
          signInBrowserProvider.overrideWithValue((page) async {
            opened.add(page);
            return result;
          }),
        ],
        child: const BeatbookApp(),
      ),
    );
    await tester.pumpAndSettle();
  }

  Future<void> press(WidgetTester tester, Finder button) async {
    await tester.ensureVisible(button);
    await tester.pumpAndSettle();
    await tester.tap(button);
    await tester.pumpAndSettle();
  }

  testWidgets('a connected account signs in without a PIN', (tester) async {
    office.server.routes['POST /auth/social/session'] = (_) => ok({'session': _session, 'unknown': null});
    await open(tester);
    await press(tester, find.text('Google'));

    expect(find.byType(NavigationBar), findsOneWidget);
    // The browser saw only a hash of the secret that the server gets now.
    final sent = office.server.callsTo('POST /auth/social/session').single.body!;
    final hash = base64Url.encode(sha256.convert(ascii.encode(sent['verifier'] as String)).bytes);
    expect('${opened.single.queryParameters['challenge']}=', hash);
    expect(sent['result'], 'result');
  });

  testWidgets('a new account is connected by signing in once', (tester) async {
    office.server.routes['POST /auth/social/session'] = (_) => ok({
      'session': null,
      'unknown': {'connect': 'ticket', 'provider': 'google', 'label': 'ravi@example.com'},
    });
    office.server.routes['POST /auth/login'] = (_) => ok(_session);
    await open(tester);
    await press(tester, find.text('Google'));
    expect(find.textContaining('connect ravi@example.com'), findsOneWidget);
    expect(find.text('GitHub'), findsNothing);

    await tester.enterText(find.widgetWithText(TextFormField, 'Mobile number'), '9000000001');
    await tester.enterText(find.widgetWithText(TextFormField, 'PIN'), '1234');
    await press(tester, find.widgetWithText(FilledButton, 'Sign in'));

    expect(office.server.callsTo('POST /auth/login').single.body!['connect'], 'ticket');
    expect(find.byType(NavigationBar), findsOneWidget);
  });

  testWidgets('a rep who was signed in on this phone before only types the PIN', (tester) async {
    phone.users.number = '9822055540';
    office.server.routes['POST /auth/social/session'] = (_) => ok({
      'session': null,
      'unknown': {'connect': 'ticket', 'provider': 'google', 'label': 'ravi@example.com'},
    });
    office.server.routes['POST /auth/login'] = (_) => ok(_session);
    await open(tester);
    expect(find.text('9822055540'), findsNothing);
    await press(tester, find.text('Google'));

    await tester.enterText(find.widgetWithText(TextFormField, 'PIN'), '1234');
    await press(tester, find.widgetWithText(FilledButton, 'Sign in'));
    expect(office.server.callsTo('POST /auth/login').single.body!['phone'], '9822055540');
  });

  testWidgets('closing the browser changes nothing', (tester) async {
    await open(tester, result: null);
    await press(tester, find.text('GitHub'));

    expect(office.server.callsTo('POST /auth/social/session'), isEmpty);
    expect(find.widgetWithText(FilledButton, 'Sign in'), findsOneWidget);
  });

  testWidgets('only what the server offers is shown', (tester) async {
    office.server.routes['GET /auth/social'] = (_) => ok([]);
    await open(tester);

    expect(find.text('or continue with'), findsNothing);
    expect(find.widgetWithText(TextFormField, 'PIN'), findsOneWidget);
  });
}
