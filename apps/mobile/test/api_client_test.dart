import 'package:beatbook/core/api_client.dart';
import 'package:beatbook/core/api_problem.dart';
import 'package:flutter_test/flutter_test.dart';

import 'support/fake_server.dart';

void main() {
  late MemoryTokenStore store;

  setUp(() => store = MemoryTokenStore((access: 'old', refresh: 'r1')));

  ApiClient clientFor(FakeServer server) => ApiClient(server.client, store, Uri.parse('http://api'));

  Answer needsNewToken(Call call) => call.token == 'new' ? ok([]) : problem(401, 'Expired');

  test('ten calls with an expired token refresh it once', () async {
    final server = FakeServer({
      'GET /leads': needsNewToken,
      'POST /auth/refresh': (_) => ok({'accessToken': 'new', 'refreshToken': 'r2'}),
    });
    final api = clientFor(server);

    await Future.wait([for (var i = 0; i < 10; i++) api.get('/leads')]);

    expect(server.callsTo('POST /auth/refresh'), hasLength(1));
    expect(store.tokens, (access: 'new', refresh: 'r2'));
  });

  test('a refused refresh signs the phone out', () async {
    final server = FakeServer({'GET /leads': needsNewToken, 'POST /auth/refresh': (_) => problem(401, 'Used already')});
    final api = clientFor(server);
    final signedOut = expectLater(api.signedOut, emits(null));

    await expectLater(api.get('/leads'), throwsA(isA<ApiProblem>().having((p) => p.status, 'status', 401)));

    await signedOut;
    expect(store.tokens, isNull);
  });

  test('losing signal during a refresh keeps the phone signed in', () async {
    final server = FakeServer({'GET /leads': needsNewToken, 'POST /auth/refresh': (_) => noSignal()});

    await expectLater(clientFor(server).get('/leads'), throwsA(ApiProblem.noSignal));

    expect(store.tokens, isNotNull);
  });

  test('a problem carries the message and field errors from the server', () async {
    final server = FakeServer({
      'POST /leads': (_) => (
        status: 400,
        body: {
          'detail': 'Check the form',
          'fields': {'phone': 'Enter a 10 digit number'},
        },
      ),
    });

    await expectLater(
      clientFor(server).post('/leads', {}),
      throwsA(
        isA<ApiProblem>()
            .having((p) => p.message, 'message', 'Check the form')
            .having((p) => p.fields['phone'], 'phone', 'Enter a 10 digit number'),
      ),
    );
  });
}
