import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/api_client.dart';
import '../../core/api_problem.dart';
import '../../core/validation.dart';
import '../../theme.dart';
import '../../widgets/problem_view.dart';
import 'session.dart';
import 'social.dart';
import 'social_buttons.dart';
import 'user_store.dart';

class SignInScreen extends ConsumerStatefulWidget {
  const SignInScreen({super.key});

  @override
  ConsumerState<SignInScreen> createState() => _SignInScreenState();
}

class _SignInScreenState extends ConsumerState<SignInScreen> {
  final _form = GlobalKey<FormState>();
  final _phone = TextEditingController();
  final _pin = TextEditingController();
  bool _busy = false;
  ApiProblem? _problem;
  NewAccount? _connecting;

  @override
  void dispose() {
    _phone.dispose();
    _pin.dispose();
    super.dispose();
  }

  Future<void> _signIn() async {
    if (!_busy && _form.currentState!.validate()) {
      await _attempt((session) => session.signIn(_phone.text, _pin.text, connecting: _connecting));
    }
  }

  Future<void> _signInWith(SocialProvider provider) => _attempt((session) async {
    final account = await session.signInWith(provider);
    final number = account == null ? null : await ref.read(userStoreProvider).lastNumber();
    if (mounted) {
      setState(() => _connecting = account);
      if (number != null && _phone.text.isEmpty) {
        _phone.text = number;
      }
    }
  });

  Future<void> _attempt(Future<void> Function(Session session) signIn) async {
    setState(() {
      _busy = true;
      _problem = null;
    });
    try {
      await signIn(ref.read(sessionProvider.notifier));
    } on ApiProblem catch (problem) {
      if (mounted) {
        setState(() => _problem = problem);
      }
    } finally {
      if (mounted) {
        setState(() => _busy = false);
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: Palette.sky,
      body: SafeArea(
        bottom: false,
        child: CustomScrollView(
          slivers: [
            SliverToBoxAdapter(
              child: Padding(
                padding: const EdgeInsets.symmetric(vertical: 12),
                child: Image.asset('assets/art/shop.png', height: 260, excludeFromSemantics: true),
              ),
            ),
            SliverFillRemaining(
              hasScrollBody: false,
              child: Container(
                padding: const EdgeInsets.fromLTRB(20, 32, 20, 32),
                decoration: const BoxDecoration(
                  color: Colors.white,
                  borderRadius: BorderRadius.vertical(top: Radius.circular(40)),
                ),
                child: Form(key: _form, child: _fields(context)),
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _fields(BuildContext context) {
    return AutofillGroup(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text('Your route, orders and leads', style: Theme.of(context).textTheme.headlineMedium),
          if (_connecting case final account?) ...[
            const SizedBox(height: 16),
            ConnectingNote(account: account, onForget: () => setState(() => _connecting = null)),
          ],
          const SizedBox(height: 24),
          TextFormField(
            controller: _phone,
            keyboardType: TextInputType.phone,
            autofillHints: const [AutofillHints.telephoneNumber],
            textInputAction: TextInputAction.next,
            decoration: InputDecoration(
              labelText: 'Mobile number',
              prefixIcon: const Icon(Icons.call_outlined),
              errorText: _problem?.fields['phone'],
            ),
            validator: (value) => requireText(value, 'Enter your mobile number'),
          ),
          const SizedBox(height: 12),
          TextFormField(
            controller: _pin,
            keyboardType: TextInputType.number,
            obscureText: true,
            maxLength: 6,
            inputFormatters: [FilteringTextInputFormatter.digitsOnly],
            decoration: InputDecoration(
              labelText: 'PIN',
              prefixIcon: const Icon(Icons.lock_outline),
              counterText: '',
              errorText: _problem?.fields['pin'],
            ),
            validator: (value) => requireText(value, 'Enter your PIN'),
            onFieldSubmitted: (_) => _signIn(),
          ),
          if (_problem != null && _problem!.fields.isEmpty) ...[
            const SizedBox(height: 16),
            ProblemBanner(_problem!.message),
          ],
          const SizedBox(height: 24),
          FilledButton(onPressed: _busy ? null : _signIn, child: Text(_busy ? 'Signing in…' : 'Sign in')),
          if (_connecting == null) SocialButtons(onChosen: _busy ? null : _signInWith),
        ],
      ),
    );
  }
}
