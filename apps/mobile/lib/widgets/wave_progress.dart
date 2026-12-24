import 'dart:math';

import 'package:material_ui/material_ui.dart';

import '../theme.dart';

/// A progress bar whose finished part is a wave.
class WaveProgress extends StatelessWidget {
  const WaveProgress({super.key, required this.value});

  /// From 0 to 1.
  final double value;

  @override
  Widget build(BuildContext context) {
    return ExcludeSemantics(
      child: SizedBox(
        height: 14,
        width: double.infinity,
        child: CustomPaint(painter: _WavePainter(value)),
      ),
    );
  }
}

class _WavePainter extends CustomPainter {
  const _WavePainter(this.value);

  final double value;

  @override
  void paint(Canvas canvas, Size size) {
    final line = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = 5
      ..strokeCap = StrokeCap.round;
    final middle = size.height / 2;
    final end = size.width * value;

    if (value < 1) {
      final start = value == 0 ? 3.0 : end + 10;
      canvas.drawLine(Offset(start, middle), Offset(size.width - 3, middle), line..color = const Color(0xFFA8C7FA));
    }
    if (value > 0) {
      final wave = Path()..moveTo(3, middle);
      for (var x = 3.0; x <= end - 3; x++) {
        wave.lineTo(x, middle + sin((x - 3) / 4.5) * 3.5);
      }
      canvas.drawPath(wave, line..color = Palette.primary);
    }
  }

  @override
  bool shouldRepaint(_WavePainter old) => old.value != value;
}
