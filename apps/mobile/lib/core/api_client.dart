import 'dart:async';
import 'dart:convert';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:http/http.dart' as http;

import 'api_problem.dart';
import 'token_store.dart';

/// 10.0.2.2 is how the Android emulator reaches the computer it runs on.
const _apiUrl = String.fromEnvironment('API_URL', defaultValue: 'http://10.0.2.2:8080');

final tokenStoreProvider = Provider<TokenStore>((ref) => SecureTokenStore());

final httpClientProvider = Provider<http.Client>((ref) {
  final client = http.Client();
  ref.onDispose(client.close);
  return client;
});

final apiProvider = Provider<ApiClient>(
  (ref) => ApiClient(ref.watch(httpClientProvider), ref.watch(tokenStoreProvider), Uri.parse(_apiUrl)),
);

/// An account that is connected by signing in with the PIN once.
typedef NewAccount = ({String connect, String label});

class ApiClient {
  ApiClient(this._http, this._store, this._base);

  static const _timeout = Duration(seconds: 15);

  /// Signing in cannot be retried in the background, so it also waits for a server that has to start first.
  static const _signInTimeout = Duration(seconds: 45);

  final http.Client _http;
  final TokenStore _store;
  final Uri _base;
  final _signedOut = StreamController<void>.broadcast();

  Future<Tokens?>? _renewal;

  /// Fires when the server no longer accepts this phone's sign-in.
  Stream<void> get signedOut => _signedOut.stream;

  Future<dynamic> get(String path, [Map<String, String>? query]) => _call('GET', path, query: query);

  Future<dynamic> post(String path, Object body) => _call('POST', path, body: body);

  Future<dynamic> put(String path, Object body) => _call('PUT', path, body: body);

  /// [connect] is an account from somewhere else that this rep wants to sign in with from now on.
  Future<Map<String, dynamic>> signIn(String phone, String pin, {String? connect}) async {
    final body = {'phone': phone, 'pin': pin, 'connect': ?connect};
    final reply = await _send('POST', '/auth/login', body: body, timeout: _signInTimeout);
    return _open(_read(reply) as Map<String, dynamic>);
  }

  /// The other ways to sign in that the server has been set up for.
  Future<List<String>> socialProviders() async =>
      (_read(await _send('GET', '/auth/social', timeout: _signInTimeout)) as List).cast<String>();

  /// The page to open in the phone's browser.
  Uri socialPage(String provider, String challenge) =>
      _base.replace(path: '/auth/social/$provider/start', queryParameters: {'client': 'app', 'challenge': challenge});

  /// Swaps what the browser brought back for a session. An account nobody has connected yet gives no user.
  Future<({Map<String, dynamic>? user, NewAccount? account})> redeemSocial(String result, String verifier) async {
    final reply = await _send('POST', '/auth/social/session', body: {'result': result, 'verifier': verifier});
    final outcome = _read(reply) as Map<String, dynamic>;
    final session = outcome['session'] as Map<String, dynamic>?;
    if (session != null) {
      return (user: await _open(session), account: null);
    }
    final unknown = outcome['unknown'] as Map<String, dynamic>;
    return (user: null, account: (connect: unknown['connect'] as String, label: unknown['label'] as String));
  }

  Future<Map<String, dynamic>> _open(Map<String, dynamic> session) async {
    await _store.save(_tokensFrom(session));
    return session['user'] as Map<String, dynamic>;
  }

  Future<void> signOut() async {
    final tokens = await _store.read();
    await _store.clear();
    if (tokens != null) {
      try {
        await _send('POST', '/auth/logout', body: {'refreshToken': tokens.refresh});
      } on ApiProblem {
        // The phone is signed out either way. Without signal, the token simply expires later.
      }
    }
  }

  Future<dynamic> _call(String method, String path, {Map<String, String>? query, Object? body}) async {
    final tokens = await _store.read();
    if (tokens == null) {
      _signedOut.add(null);
      throw const ApiProblem('Please sign in', status: 401);
    }

    var reply = await _send(method, path, query: query, body: body, token: tokens.access);
    if (reply.statusCode == 401) {
      final renewed = await _renew(tokens);
      if (renewed == null) {
        _signedOut.add(null);
        throw const ApiProblem('Please sign in again', status: 401);
      }
      reply = await _send(method, path, query: query, body: body, token: renewed.access);
    }
    return _read(reply);
  }

  /// Swaps the refresh token once, however many calls find the access token expired at the same time.
  Future<Tokens?> _renew(Tokens used) {
    return _renewal ??= _renewOnce(used).whenComplete(() => _renewal = null);
  }

  Future<Tokens?> _renewOnce(Tokens used) async {
    final current = await _store.read();
    if (current == null || current.access != used.access) {
      // Another call has already renewed them, or the rep signed out meanwhile.
      return current;
    }

    final reply = await _send('POST', '/auth/refresh', body: {'refreshToken': current.refresh});
    if (reply.statusCode == 401) {
      final latest = await _store.read();
      if (latest != null && latest.refresh != current.refresh) {
        // A background sync renewed them at the same moment.
        return latest;
      }
      await _store.clear();
      return null;
    }
    final renewed = _tokensFrom(_read(reply) as Map<String, dynamic>);
    await _store.save(renewed);
    return renewed;
  }

  Future<http.Response> _send(
    String method,
    String path, {
    Map<String, String>? query,
    Object? body,
    String? token,
    Duration timeout = _timeout,
  }) async {
    final request = http.Request(method, _base.replace(path: path, queryParameters: query));
    request.headers['Content-Type'] = 'application/json';
    if (token != null) {
      request.headers['Authorization'] = 'Bearer $token';
    }
    if (body != null) {
      request.body = jsonEncode(body);
    }

    try {
      return await _http.send(request).then(http.Response.fromStream).timeout(timeout);
    } on Exception {
      throw ApiProblem.noSignal;
    }
  }

  static dynamic _read(http.Response reply) {
    final text = utf8.decode(reply.bodyBytes, allowMalformed: true);
    if (reply.statusCode < 300) {
      return text.isEmpty ? null : jsonDecode(text);
    }

    Object? problem;
    try {
      problem = jsonDecode(text);
    } on FormatException {
      problem = null;
    }
    final details = problem is Map<String, dynamic> ? problem : const <String, dynamic>{};
    throw ApiProblem(
      details['detail'] as String? ?? 'Something went wrong. Try again.',
      status: reply.statusCode,
      fields: (details['fields'] as Map<String, dynamic>? ?? const {}).cast<String, String>(),
    );
  }

  static Tokens _tokensFrom(Map<String, dynamic> session) =>
      (access: session['accessToken'] as String, refresh: session['refreshToken'] as String);
}
