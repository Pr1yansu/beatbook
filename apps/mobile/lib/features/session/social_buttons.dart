import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:material_ui/material_ui.dart';

import '../../core/api_client.dart';
import '../../theme.dart';
import 'social.dart';

/// The other ways to sign in. Shows nothing until the server has said which ones it has.
class SocialButtons extends ConsumerWidget {
  const SocialButtons({super.key, required this.onChosen});

  final ValueChanged<SocialProvider>? onChosen;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final providers = ref.watch(socialProvidersProvider).value ?? const [];
    if (providers.isEmpty) {
      return const SizedBox.shrink();
    }
    // Three names side by side need smaller type on a narrow phone, and all three the same size.
    final narrow = MediaQuery.sizeOf(context).width < 390;
    return Padding(
      padding: const EdgeInsets.only(top: 24),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text('or continue with', textAlign: TextAlign.center, style: Theme.of(context).textTheme.bodyMedium),
          const SizedBox(height: 12),
          Row(
            children: [
              for (final (position, provider) in providers.indexed) ...[
                if (position > 0) const SizedBox(width: 8),
                Expanded(
                  child: OutlinedButton(
                    onPressed: onChosen == null ? null : () => onChosen!(provider),
                    style: OutlinedButton.styleFrom(
                      minimumSize: const Size.fromHeight(52),
                      padding: EdgeInsets.symmetric(horizontal: narrow ? 4 : 10),
                      foregroundColor: Palette.ink,
                      textStyle: textStyle(narrow ? 12 : 14, weight: FontWeight.w600),
                    ),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        Image.asset(
                          'assets/signs/${provider.name}.png',
                          width: narrow ? 16 : 18,
                          excludeFromSemantics: true,
                        ),
                        SizedBox(width: narrow ? 5 : 7),
                        Flexible(
                          child: FittedBox(fit: BoxFit.scaleDown, child: Text(provider.label)),
                        ),
                      ],
                    ),
                  ),
                ),
              ],
            ],
          ),
        ],
      ),
    );
  }
}

/// Says whose account the next sign-in connects, because a phone can be shared.
class ConnectingNote extends StatelessWidget {
  const ConnectingNote({super.key, required this.account, required this.onForget});

  final NewAccount account;
  final VoidCallback onForget;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.fromLTRB(18, 6, 6, 6),
      decoration: BoxDecoration(color: Palette.mint, borderRadius: BorderRadius.circular(24)),
      child: Row(
        children: [
          Expanded(
            child: Text(
              'Sign in once with your number and PIN to connect ${account.label}.',
              style: textStyle(15, color: Palette.onMint),
            ),
          ),
          IconButton(onPressed: onForget, tooltip: "Don't connect it", icon: const Icon(Icons.close)),
        ],
      ),
    );
  }
}
