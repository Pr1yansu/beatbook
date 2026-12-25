import 'dart:convert';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

final userStoreProvider = Provider<UserStore>((ref) => SecureUserStore());

/// Remembers who is signed in, so the app opens without signal.
abstract interface class UserStore {
  Future<Map<String, dynamic>?> read();
  Future<void> save(Map<String, dynamic> user);

  /// The number of the last rep who was signed in, also after they signed out.
  Future<String?> lastNumber();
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
  Future<void> save(Map<String, dynamic> user) async {
    await _storage.write(key: 'user', value: jsonEncode(user));
    await _storage.write(key: 'number', value: user['phone'] as String?);
  }

  @override
  Future<String?> lastNumber() => _storage.read(key: 'number');
}
