import 'package:beatbook/core/format.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('money is grouped the Indian way', () {
    expect(rupees(1250000), '₹12,50,000');
    expect(fromPaise(506400), '₹5,064');
  });

  test('paise appear only when there are some', () {
    expect(fromPaise(14200), '₹142');
    expect(fromPaise(14250), '₹142.50');
  });

  test('counts use the right word', () {
    expect(counted(1, 'item', 'items'), '1 item');
    expect(counted(3, 'item', 'items'), '3 items');
  });
}
