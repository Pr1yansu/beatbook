import 'package:material_ui/material_ui.dart';

import '../theme.dart';

/// A rounded card.
class Panel extends StatelessWidget {
  const Panel({
    super.key,
    required this.child,
    this.color = Colors.white,
    this.radius = 32,
    this.padding = const EdgeInsets.all(20),
  });

  final Widget child;
  final Color color;
  final double radius;
  final EdgeInsets padding;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      clipBehavior: Clip.antiAlias,
      padding: padding,
      decoration: BoxDecoration(color: color, borderRadius: BorderRadius.circular(radius)),
      child: child,
    );
  }
}

/// Rows that read as one card, with a hairline gap between them.
class RowGroup extends StatelessWidget {
  const RowGroup({super.key, required this.children});

  final List<Widget> children;

  @override
  Widget build(BuildContext context) {
    return ClipRRect(
      borderRadius: BorderRadius.circular(28),
      child: Column(
        children: [
          for (final (index, child) in children.indexed)
            Padding(
              padding: EdgeInsets.only(top: index == 0 ? 0 : 3),
              child: Semantics(
                // Screen readers stop at each row instead of reading the whole card at once.
                container: true,
                child: Material(color: Colors.white, borderRadius: BorderRadius.circular(6), child: child),
              ),
            ),
        ],
      ),
    );
  }
}

/// A round marker, a title, a line under it, and something on the right.
class InfoRow extends StatelessWidget {
  const InfoRow({super.key, required this.leading, required this.title, this.subtitle, this.trailing, this.onTap});

  final Widget leading;
  final String title;
  final String? subtitle;
  final Widget? trailing;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onTap,
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
        child: Row(
          children: [
            leading,
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(title, style: textStyle(16, weight: FontWeight.w600)),
                  if (subtitle != null) Text(subtitle!, style: textStyle(14, color: Palette.muted)),
                ],
              ),
            ),
            if (trailing != null) ...[const SizedBox(width: 12), trailing!],
          ],
        ),
      ),
    );
  }
}

class RoundMark extends StatelessWidget {
  const RoundMark({super.key, required this.child, this.color = Palette.quiet});

  RoundMark.icon(IconData icon, {super.key, required this.color, required Color iconColor})
    : child = Icon(icon, size: 21, color: iconColor);

  final Widget child;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: 42,
      height: 42,
      alignment: Alignment.center,
      decoration: BoxDecoration(color: color, shape: BoxShape.circle),
      child: child,
    );
  }
}

class Tag extends StatelessWidget {
  const Tag(this.text, {super.key, required this.color, required this.textColor});

  final String text;
  final Color color;
  final Color textColor;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 5),
      decoration: BoxDecoration(color: color, borderRadius: BorderRadius.circular(20)),
      child: Text(
        text,
        style: textStyle(13, weight: FontWeight.w600, color: textColor),
      ),
    );
  }
}
