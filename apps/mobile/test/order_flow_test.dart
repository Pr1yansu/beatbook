import 'package:beatbook/features/customers/customer.dart';
import 'package:beatbook/features/session/session.dart';
import 'package:beatbook/features/sync/sync.dart';
import 'package:beatbook/features/visits/visit_screen.dart';
import 'package:beatbook/theme.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

import 'support/fake_office.dart';
import 'support/fake_phone.dart';

const _shop = Customer(id: 'shop', name: 'Laxmi Stores', ownerName: null, phone: null, address: null, area: null);

void main() {
  late FakePhone phone;
  late FakeOffice office;

  setUp(() {
    phone = FakePhone();
    office = FakeOffice([('CUSTOMER', customer('shop', 'Laxmi Stores')), ('PRODUCT', product())]);
    office.decide = (operation) => {
      'status': 'APPLIED',
      'record': operation['type'] == 'PLACE_ORDER' ? savedOrder(operation) : null,
    };
  });

  /// Two taps from an open app to a check-in, as after opening the customer.
  Future<void> checkIn(WidgetTester tester) async {
    await tester.pumpWidget(
      ProviderScope(
        retry: (_, _) => null,
        overrides: phone.overrides(office.server),
        child: MaterialApp(
          theme: beatbookTheme(),
          home: Consumer(
            builder: (context, ref, _) => switch (ref.watch(sessionProvider)) {
              AsyncData() => _start(context, ref),
              _ => const SizedBox.shrink(),
            },
          ),
        ),
      ),
    );
    await tester.pumpAndSettle();
    await tester.tap(find.text('Start'));
    await tester.pumpAndSettle();
  }

  Future<void> addTwoOils(WidgetTester tester) async {
    await tester.tap(find.text('Took order'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Take order'));
    await tester.pumpAndSettle();
    await tester.tap(find.byTooltip('Add one Sunflower oil 1 L'));
    await tester.pump();
    await tester.tap(find.byTooltip('Add one Sunflower oil 1 L'));
    await tester.pump();
  }

  testWidgets('sends the visit first, then the order that belongs to it', (tester) async {
    await checkIn(tester);
    await addTwoOils(tester);
    await tester.tap(find.text('Save order'));
    await tester.pumpAndSettle();

    expect(find.text('Order sent'), findsOneWidget);
    final [visit, order] = office.received;
    expect(visit['type'], 'SAVE_VISIT');
    expect(order['type'], 'PLACE_ORDER');
    final details = order['details'] as Json;
    expect(details['visitId'], visit['recordId']);
    expect(details['lines'], [
      {'productId': 'oil', 'quantity': 2},
    ]);
  });

  testWidgets('an order without signal is saved, and the screen says when it is sent', (tester) async {
    await checkIn(tester);
    office.hasSignal = false;
    await addTwoOils(tester);
    await tester.tap(find.text('Save order'));
    await tester.pumpAndSettle();
    expect(find.text('Order saved'), findsOneWidget);
    expect(find.text('₹284'), findsNWidgets(2));

    office.hasSignal = true;
    phone.signal.add(null);
    await tester.pumpAndSettle();
    expect(find.text('Order sent'), findsOneWidget);
  });

  testWidgets('a refused order says so', (tester) async {
    office.decide = (operation) => operation['type'] == 'PLACE_ORDER'
        ? {'status': 'REFUSED', 'message': 'Only 1 of Sunflower oil 1 L left'}
        : {'status': 'APPLIED'};
    await checkIn(tester);
    await addTwoOils(tester);
    await tester.tap(find.text('Save order'));
    await tester.pumpAndSettle();

    expect(find.text('Order not saved'), findsOneWidget);
    expect(find.text('Only 1 of Sunflower oil 1 L left'), findsOneWidget);
  });

  testWidgets('a product that is no longer sold drops out of the order', (tester) async {
    await checkIn(tester);
    await addTwoOils(tester);
    office.change('PRODUCT', 'oil', null);
    phone.signal.add(null);
    await tester.pumpAndSettle();

    expect(find.text('0 items'), findsOneWidget);
    expect(tester.widget<FilledButton>(find.byType(FilledButton)).onPressed, isNull);
  });

  testWidgets('says so when the server charged a different price', (tester) async {
    office.decide = (operation) => {
      'status': 'APPLIED',
      'record': operation['type'] == 'PLACE_ORDER' ? savedOrder(operation, pricePaise: 15000) : null,
    };
    await checkIn(tester);
    await addTwoOils(tester);
    await tester.tap(find.text('Save order'));
    await tester.pumpAndSettle();

    expect(find.textContaining('The order is ₹300, not ₹284'), findsOneWidget);
  });

  testWidgets('leaving a started order asks first', (tester) async {
    await checkIn(tester);
    await addTwoOils(tester);
    await tester.tap(find.byType(BackButton));
    await tester.pumpAndSettle();
    expect(find.text('Leave this order?'), findsOneWidget);

    await tester.tap(find.text('Stay'));
    await tester.pumpAndSettle();
    expect(find.text('2 items'), findsOneWidget);
  });

  testWidgets('a visit without an order is saved with its note', (tester) async {
    await checkIn(tester);
    await tester.tap(find.text('Closed'));
    await tester.enterText(find.byType(TextField), 'Shutter down, back on Friday');
    await tester.pumpAndSettle();
    await tester.tap(find.text('Save visit'));
    await tester.pumpAndSettle();

    final body = office.received.single['details'] as Json;
    expect(body['outcome'], 'CLOSED');
    expect(body['note'], 'Shutter down, back on Friday');
    expect(body['latitude'], isNull);
    expect(find.text('Start'), findsOneWidget);
  });
}

Widget _start(BuildContext context, WidgetRef ref) {
  // Keeps syncing alive, as the home screen does.
  ref.watch(syncProvider);
  return TextButton(
    onPressed: () =>
        Navigator.of(context).push(MaterialPageRoute<void>(builder: (_) => const VisitScreen(customer: _shop))),
    child: const Text('Start'),
  );
}
