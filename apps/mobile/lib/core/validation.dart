String? requireText(String? value, String message) => value == null || value.trim().isEmpty ? message : null;

/// Turns an empty box into null, which is what the API expects for "not known".
String? orNull(String value) => value.trim().isEmpty ? null : value.trim();

final _mobile = RegExp(r'^(\+91|0)?[\s-]*[6-9]([\s-]*\d){9}$');

/// The same rule as the server's. Without signal, this is the only chance to correct a number at the shop.
String? checkMobile(String? value) {
  final typed = value?.trim() ?? '';
  return typed.isEmpty || _mobile.hasMatch(typed) ? null : 'Enter a 10 digit mobile number';
}

/// "+91 98220 55540" becomes "9822055540", as the server stores it.
String? tenDigits(String value) {
  final digits = value.replaceAll(RegExp(r'\D'), '');
  return digits.length < 10 ? null : digits.substring(digits.length - 10);
}
