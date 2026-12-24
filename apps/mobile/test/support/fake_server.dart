import 'dart:convert';

import 'package:beatbook/core/token_store.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

typedef Call = ({String method, String path, Map<String, String> query, Map<String, dynamic>? body, String? token});
typedef Answer = ({int status, Object? body});

/// Stands in for the API. Each route is a function, so a test can change its answer halfway through.
class FakeServer {
  FakeServer(this.routes);

  final Map<String, Answer Function(Call call)> routes;
  final List<Call> calls = [];

  late final client = MockClient((request) async {
    final call = (
      method: request.method,
      path: request.url.path,
      query: request.url.queryParameters,
      body: request.body.isEmpty ? null : jsonDecode(request.body) as Map<String, dynamic>,
      token: request.headers['Authorization']?.replaceFirst('Bearer ', ''),
    );
    calls.add(call);

    final route = routes.entries.firstWhere(
      (entry) => RegExp('^${entry.key}\$').hasMatch('${call.method} ${call.path}'),
      orElse: () => throw StateError('The test has no answer for ${call.method} ${call.path}'),
    );
    final answer = route.value(call);
    return http.Response.bytes(utf8.encode(jsonEncode(answer.body)), answer.status);
  });

  List<Call> callsTo(String start) => calls.where((call) => '${call.method} ${call.path}'.startsWith(start)).toList();
}

Answer ok(Object? body) => (status: 200, body: body);

Answer problem(int status, String detail) => (status: status, body: {'detail': detail});

Never noSignal() => throw http.ClientException('Connection reset');

class MemoryTokenStore implements TokenStore {
  MemoryTokenStore([this.tokens]);

  Tokens? tokens;

  @override
  Future<Tokens?> read() async => tokens;

  @override
  Future<void> save(Tokens tokens) async => this.tokens = tokens;

  @override
  Future<void> clear() async => tokens = null;
}
