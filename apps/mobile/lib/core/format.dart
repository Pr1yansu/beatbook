import 'package:intl/intl.dart';

final _whole = NumberFormat.currency(locale: 'en_IN', symbol: '₹', decimalDigits: 0);
final _withPaise = NumberFormat.currency(locale: 'en_IN', symbol: '₹', decimalDigits: 2);

String rupees(int value) => _whole.format(value);

/// Shows paise only when there are any: ₹142, but ₹142.50.
String fromPaise(int paise) => paise % 100 == 0 ? _whole.format(paise ~/ 100) : _withPaise.format(paise / 100);

String shortDate(DateTime moment) => DateFormat('d MMM').format(moment.toLocal());

String longDate(DateTime moment) => DateFormat('EEE d MMMM').format(moment.toLocal());

String clockTime(DateTime moment) => DateFormat('h:mm a').format(moment.toLocal());

/// 9822055501 becomes 98220 55501.
String phoneNumber(String phone) => phone.length == 10 ? '${phone.substring(0, 5)} ${phone.substring(5)}' : phone;

String counted(int count, String one, String many) => '$count ${count == 1 ? one : many}';
