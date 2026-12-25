import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/api_client.dart';
import '../../core/api_problem.dart';
import 'social.dart';
import 'user_store.dart';

class User {
  const User({required this.id, required this.name, required this.area});

  User.fromJson(Map<String, dynamic> json)
    : id = json['id'] as String,
      name = json['name'] as String,
      area = json['area'] as String?;

  final String id;
  final String name;
  final String? area;

  String get firstName => name.split(' ').first;

  String get initials => name.split(' ').take(2).map((word) => word[0]).join().toUpperCase();
}

final sessionProvider = AsyncNotifierProvider<Session, User?>(Session.new);

/// Who is signed in, or null for nobody.
class Session extends AsyncNotifier<User?> {
  @override
  Future<User?> build() async {
    final api = ref.watch(apiProvider);
    final signedOut = api.signedOut.listen((_) => state = const AsyncData(null));
    ref.onDispose(signedOut.cancel);

    if (await ref.watch(tokenStoreProvider).read() == null) {
      return null;
    }
    final users = ref.watch(userStoreProvider);
    final saved = await users.read();
    if (saved != null) {
      return User.fromJson(saved);
    }
    try {
      final user = await api.get('/me') as Map<String, dynamic>;
      await users.save(user);
      return User.fromJson(user);
    } on ApiProblem catch (problem) {
      if (problem.status == 401) {
        return null;
      }
      rethrow;
    }
  }

  Future<void> signIn(String phone, String pin, {NewAccount? connecting}) async =>
      _enter(await ref.read(apiProvider).signIn(phone, pin, connect: connecting?.connect));

  /// Returns the account when nobody has connected it yet, and null when it is done or the rep turned back.
  Future<NewAccount?> signInWith(SocialProvider provider) async {
    final api = ref.read(apiProvider);
    final secret = SocialSecret.create();
    final result = await ref.read(signInBrowserProvider)(api.socialPage(provider.name, secret.challenge));
    if (result == null) {
      return null;
    }
    final (:user, :account) = await api.redeemSocial(result, secret.verifier);
    if (user != null) {
      await _enter(user);
    }
    return account;
  }

  Future<void> _enter(Map<String, dynamic> user) async {
    if (user['role'] != 'REP') {
      await ref.read(apiProvider).signOut();
      throw const ApiProblem('This app is for sales reps. Use Beatbook on the web instead.');
    }
    await ref.read(userStoreProvider).save(user);
    state = AsyncData(User.fromJson(user));
  }

  Future<void> signOut() async {
    await ref.read(apiProvider).signOut();
    state = const AsyncData(null);
  }
}
