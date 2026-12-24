import 'dart:async';

import 'package:beatbook/app.dart';
import 'package:beatbook/core/api_client.dart';
import 'package:beatbook/features/notifications/alerts.dart';
import 'package:beatbook/features/sync/sync.dart';
import 'package:beatbook/features/visits/locator.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:integration_test/integration_test.dart';
import 'package:material_ui/material_ui.dart';

/// Runs on a phone or emulator against a real API with fresh demo data. See scripts/phone.sh.
void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();

  testWidgets('a visit and an order made without signal arrive once it returns', (tester) async {
    final network = _Network();
    final signal = StreamController<void>.broadcast();

    Future<void> waitFor(Finder finder) async {
      for (var i = 0; i < 100 && finder.evaluate().isEmpty; i++) {
        await tester.pump(const Duration(milliseconds: 200));
      }
      expect(finder, findsWidgets);
      await tester.pumpAndSettle();
    }

    Future<void> tap(Finder finder) async {
      await waitFor(finder);
      await tester.ensureVisible(finder.first);
      await tester.pumpAndSettle();
      await tester.tap(finder.first);
      await tester.pump();
    }

    await tester.pumpWidget(
      ProviderScope(
        retry: (_, _) => null,
        // Android's permission dialog is outside the app, where a test cannot tap it.
        overrides: [
          alertsProvider.overrideWithValue(_NoQuestions()),
          httpClientProvider.overrideWithValue(network),
          signalProvider.overrideWithValue(signal.stream),
          locatorProvider.overrideWithValue(() async => (latitude: 18.5074, longitude: 73.8077, accuracyMetres: 12.0)),
        ],
        child: const BeatbookApp(),
      ),
    );

    await waitFor(find.widgetWithText(TextFormField, 'Mobile number'));
    await tester.enterText(find.widgetWithText(TextFormField, 'Mobile number'), '9822055540');
    await tester.enterText(find.widgetWithText(TextFormField, 'PIN'), '1234');
    await tap(find.widgetWithText(FilledButton, 'Sign in'));

    await waitFor(find.text('0 of 6 visits'));
    network.isUp = false;
    await tap(find.text('Open customer'));
    await tap(find.text('Check in here'));
    await waitFor(find.text('Location added, accurate to 12 m'));
    await tap(find.text('Took order'));
    await tap(find.text('Take order'));

    final add = find.byIcon(Icons.add);
    await tap(add);
    await tap(add);
    await tester.pumpAndSettle();
    expect(find.text('2 items'), findsOneWidget);
    await tap(find.text('Save order'));

    await waitFor(find.text('Order saved'));
    await tap(find.text('Back to today'));
    await waitFor(find.text('1 of 6 visits'));
    await tap(find.text('Sync'));
    await waitFor(find.text('2 waiting to send'));

    network.isUp = true;
    signal.add(null);
    await waitFor(find.text('Everything is sent'));
    expect(find.text('Sent'), findsNWidgets(2));
  });
}

/// The phone's real network, with a switch.
class _Network extends http.BaseClient {
  final _inner = http.Client();
  bool isUp = true;

  @override
  Future<http.StreamedResponse> send(http.BaseRequest request) {
    return isUp ? _inner.send(request) : throw http.ClientException('No signal');
  }
}

/// Real alerts, minus the question that would cover the app.
class _NoQuestions extends AndroidAlerts {
  @override
  Future<void> askPermission() async {}
}
