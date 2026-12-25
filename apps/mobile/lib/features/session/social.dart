import 'dart:convert';
import 'dart:math';

import 'package:crypto/crypto.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_web_auth_2/flutter_web_auth_2.dart';

import '../../core/api_client.dart';
import '../../core/api_problem.dart';

enum SocialProvider {
  google('Google'),
  github('GitHub'),
  facebook('Facebook');

  const SocialProvider(this.label);

  final String label;
}

/// The ways to sign in that this server offers. Without signal there are none, and the PIN is still there.
final socialProvidersProvider = FutureProvider<List<SocialProvider>>((ref) async {
  final offered = await ref.watch(apiProvider).socialProviders();
  return SocialProvider.values.where((provider) => offered.contains(provider.name)).toList();
});

/// Only this phone knows the verifier. Another app that catches the browser's answer can do nothing with it.
class SocialSecret {
  SocialSecret._(this.verifier);

  factory SocialSecret.create() {
    final random = Random.secure();
    return SocialSecret._(_text(List.generate(32, (_) => random.nextInt(256))));
  }

  final String verifier;

  String get challenge => _text(sha256.convert(ascii.encode(verifier)).bytes);

  static String _text(List<int> bytes) => base64Url.encode(bytes).replaceAll('=', '');
}

/// Opens a sign-in page and waits for its result. Null means the rep closed it.
typedef SignInBrowser = Future<String?> Function(Uri page);

final signInBrowserProvider = Provider<SignInBrowser>((ref) => _openBrowser);

/// The phone's own browser, where the rep is often signed in already and this app sees no password.
Future<String?> _openBrowser(Uri page) async {
  final String address;
  try {
    address = await FlutterWebAuth2.authenticate(url: page.toString(), callbackUrlScheme: 'app.beatbook.rep');
  } on PlatformException catch (problem) {
    if (problem.code == 'CANCELED') {
      return null;
    }
    throw const ApiProblem('Could not open the browser. Use your number and PIN.');
  }

  final answer = Uri.parse(address).queryParameters;
  if (answer['problem'] == 'cancelled') {
    return null;
  }
  return answer['result'] ?? (throw const ApiProblem('That did not work. Try again, or use your number and PIN.'));
}
