import 'package:material_ui/material_ui.dart';

import '../../core/format.dart';
import '../../theme.dart';
import 'order.dart';

class OrderLines extends StatelessWidget {
  const OrderLines(this.order, {super.key});

  final Order order;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        for (final line in order.lines)
          Padding(
            padding: const EdgeInsets.symmetric(vertical: 8),
            child: Row(
              children: [
                Expanded(
                  child: Text(line.productName, style: textStyle(16, weight: FontWeight.w500)),
                ),
                Text('× ${line.quantity}', style: textStyle(15, color: Palette.muted)),
                const SizedBox(width: 20),
                Text(fromPaise(line.totalPaise), style: textStyle(16, weight: FontWeight.w600)),
              ],
            ),
          ),
        const Divider(height: 24),
        Row(
          children: [
            Expanded(
              child: Text('Total', style: textStyle(17, weight: FontWeight.w600)),
            ),
            Text(fromPaise(order.totalPaise), style: textStyle(22, weight: FontWeight.w700)),
          ],
        ),
      ],
    );
  }
}
