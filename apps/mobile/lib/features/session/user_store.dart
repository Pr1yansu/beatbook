import 'dart:convert';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

final userStoreProvider = Provider<UserStore>((ref) => SecureUserStore());

/// Remembers who is signed in, so the app opens without signal.
abstract interface class UserStore {
  Future<Map<String, dynamic>?> read();
  Future<void> save(Map<String, dynamic> user);
}

/// Shares its storage with the tokens, so signing out clears both.
class SecureUserStore implements UserStore {
  static const _storage = FlutterSecureStorage();

  @override
  Future<Map<String, dynamic>?> read() async {
    final saved = await _storage.read(key: 'user');
    return saved == null ? null : jsonDecode(saved) as Map<String, dynamic>;
  }

  @override
  Future<void> save(Map<String, dynamic> user) => _storage.write(key: 'user', value: jsonEncode(user));
}
