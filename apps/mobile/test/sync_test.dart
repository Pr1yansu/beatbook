import 'package:beatbook/core/database.dart';
import 'package:beatbook/features/customers/customer.dart';
import 'package:beatbook/features/leads/lead.dart';
import 'package:beatbook/features/session/session.dart';
import 'package:beatbook/features/sync/conflict.dart';
import 'package:beatbook/features/sync/operation.dart';
import 'package:beatbook/features/sync/phone_store.dart';
import 'package:beatbook/features/sync/sync.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';

import 'support/fake_office.dart' hide Json;
import 'support/fake_phone.dart';

void main() {
  late FakePhone phone;
  late FakeOffice office;

  setUp(() {
    phone = FakePhone();
    office = FakeOffice([('CUSTOMER', customer('shop', 'Laxmi Stores', phone: '9822055501'))]);
  });

  /// Opens the app and waits for its first sync.
  Future<ProviderContainer> start({FakeOffice? at}) async {
    final app = ProviderContainer(retry: (_, _) => null, overrides: phone.overrides((at ?? office).server));
    addTearDown(app.dispose);
    await app.read(sessionProvider.future);
    app.listen(syncProvider, (_, _) {});
    await app.read(syncProvider.notifier).run();
    return app;
  }

  Future<void> add(ProviderContainer app, String name) =>
      app.read(syncProvider.notifier).queue([newLead(name: name, phone: null, valueRupees: 9000, note: null)]);

  Future<void> sync(ProviderContainer app) => app.read(syncProvider.notifier).run();

  Future<List<Operation>> work(ProviderContainer app) => app.read(phoneStoreProvider).watchOperations().first;

  Future<List<String>> leads(ProviderContainer app) async => [
    for (final lead in await app.read(phoneStoreProvider).watchAll(RecordType.lead).first) lead['name'] as String,
  ];

  Future<Customer> shop(ProviderContainer app) async =>
      Customer.fromJson((await app.read(phoneStoreProvider).watchOne(RecordType.customer, 'shop').first)!);

  Future<void> changePhone(ProviderContainer app, String to) async {
    final before = await shop(app);
    await app.read(syncProvider.notifier).queue([
      customerEdit(before, {...before.fields, 'phone': to})!,
    ]);
  }

  test('work done without signal waits, then goes out in order', () async {
    final app = await start();
    office.hasSignal = false;
    await add(app, 'First');
    await add(app, 'Second');
    await sync(app);
    expect(await leads(app), ['First', 'Second']);
    expect(office.received, isEmpty);

    office.hasSignal = true;
    phone.signal.add(null);
    await pumpEventQueue(times: 200);

    expect(office.received.map((operation) => (operation['details'] as Map)['name']), ['First', 'Second']);
    expect((await work(app)).map((operation) => operation.status).toSet(), {OperationStatus.sent});
  });

  test('a lost reply sends the same operation again, and the office sees it once', () async {
    final app = await start();
    office.losesNextReply = true;
    await add(app, 'Green Basket');
    await sync(app);
    await sync(app);

    expect(office.received, hasLength(1));
    final pushes = office.server.callsTo('POST /sync/push');
    expect(pushes, hasLength(greaterThan(1)));
    expect(pushes.map((call) => ((call.body!['operations'] as List).single as Map)['id']).toSet(), hasLength(1));
    expect((await work(app)).single.status, OperationStatus.sent);
  });

  test('work survives the app being killed', () async {
    office.hasSignal = false;
    final before = await start();
    await add(before, 'Green Basket');
    before.dispose();

    office.hasSignal = true;
    await start();

    expect(office.received, hasLength(1));
  });

  test('work added while a sync is running still goes out', () async {
    final app = await start();
    office.decide = (operation) {
      if ((operation['details'] as Map)['name'] == 'First') {
        add(app, 'Second');
      }
      return {'status': 'APPLIED'};
    };
    await add(app, 'First');
    await sync(app);
    await pumpEventQueue(times: 200);

    expect(office.received, hasLength(2));
  });

  test('a waiting edit stays on screen when the office changes something else', () async {
    final app = await start();
    office.hasSignal = false;
    await changePhone(app, '9822055575');
    expect((await shop(app)).phone, '9822055575');

    // The change arrives first here, as it can when the push fails and a later pull does not.
    await app.read(phoneStoreProvider).savePage([
      {
        'type': 'CUSTOMER',
        'id': 'shop',
        'record': customer('shop', 'Laxmi Stores', phone: '9822055501', address: 'Paud Road'),
      },
    ], 2);

    expect((await shop(app)).phone, '9822055575');
    expect((await shop(app)).address, 'Paud Road');
  });

  test('an edit names only what changed, and what it was before', () async {
    final app = await start();
    await changePhone(app, '9822055575');
    await sync(app);

    expect(office.received.single['details'], {
      'fields': {
        'phone': {'from': '9822055501', 'to': '9822055575'},
      },
    });
  });

  test('a refused operation leaves every screen, and says why', () async {
    final app = await start();
    office.decide = (_) => {'status': 'REFUSED', 'message': 'You already have this lead'};
    await add(app, 'Green Basket');
    await sync(app);

    expect(await leads(app), isEmpty);
    expect((await work(app)).single.message, 'You already have this lead');
  });

  test('until a manager decides, the office version is shown', () async {
    final app = await start();
    office.decide = (_) {
      office.change('CONFLICT', 'k', {'id': 'k', 'recordId': 'shop', 'field': 'phone', 'repValue': '9822055575'});
      return {'status': 'NEEDS_OFFICE', 'record': customer('shop', 'Laxmi Stores', phone: '9822055514')};
    };
    await changePhone(app, '9822055575');
    await sync(app);

    expect((await shop(app)).phone, '9822055514');
    app.listen(conflictsProvider, (_, _) {});
    expect((await app.read(conflictsProvider.future)).single.shownValue, '98220 55575');

    office.change('CONFLICT', 'k', null);
    await sync(app);
    expect(await app.read(phoneStoreProvider).watchAll(RecordType.conflict).first, isEmpty);
  });

  test('two reps on one phone keep their work apart', () async {
    office.hasSignal = false;
    final first = await start();
    await add(first, 'Lead of Ravi');
    first.dispose();

    phone.users.user = {...ravi, 'id': 'u2', 'name': 'Sneha'};
    office.hasSignal = true;
    final second = await start();
    expect(await leads(second), isEmpty);
    expect(office.received, isEmpty);
    second.dispose();

    phone.users.user = ravi;
    await start();
    expect(office.received, hasLength(1));
  });

  test('five hundred waiting operations go out in batches', () async {
    final app = await start();
    office.hasSignal = false;
    await app.read(phoneStoreProvider).queue([
      for (var i = 0; i < 500; i++) newLead(name: 'Lead $i', phone: null, valueRupees: i, note: null),
    ]);
    office.hasSignal = true;
    await sync(app);

    expect(office.received, hasLength(500));
    expect(office.server.callsTo('POST /sync/push'), hasLength(5));
  });
}
