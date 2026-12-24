/// Anything that stopped a call from working, in words a rep can act on.
class ApiProblem implements Exception {
  const ApiProblem(this.message, {this.status, this.fields = const {}});

  static const noSignal = ApiProblem('No connection. Check your signal and try again.');

  final String message;

  /// The HTTP status, or null if no answer came back.
  final int? status;

  /// Problems with single form fields, by field name.
  final Map<String, String> fields;

  bool get isConflict => status == 409;

  /// True when the server may have done the work without us hearing about it.
  bool get mayHaveArrived => status == null || status! >= 500;

  @override
  String toString() => message;
}

String messageFor(Object error) => error is ApiProblem ? error.message : 'Something went wrong. Try again.';
