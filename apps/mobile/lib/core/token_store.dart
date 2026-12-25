import 'package:flutter_secure_storage/flutter_secure_storage.dart';

typedef Tokens = ({String access, String refresh});

abstract interface class TokenStore {
  Future<Tokens?> read();
  Future<void> save(Tokens tokens);
  Future<void> clear();
}

/// Keeps the tokens encrypted with a key held by Android's keystore.
class SecureTokenStore implements TokenStore {
  static const _storage = FlutterSecureStorage();

  @override
  Future<Tokens?> read() async {
    final access = await _storage.read(key: 'access');
    final refresh = await _storage.read(key: 'refresh');
    return access == null || refresh == null ? null : (access: access, refresh: refresh);
  }

  @override
  Future<void> save(Tokens tokens) async {
    await _storage.write(key: 'access', value: tokens.access);
    await _storage.write(key: 'refresh', value: tokens.refresh);
  }

  /// Leaves the number behind, which the rep can need to connect an account.
  @override
  Future<void> clear() async {
    for (final key in const ['access', 'refresh', 'user']) {
      await _storage.delete(key: key);
    }
  }
}
