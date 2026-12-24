/// Days are counted in India, as on the server, whatever this phone's time zone is set to.
abstract final class BusinessDay {
  static const _offset = Duration(hours: 5, minutes: 30);

  static DateTime _inIndia(DateTime moment) => moment.toUtc().add(_offset);

  static bool isToday(DateTime moment) {
    final (a, b) = (_inIndia(moment), _inIndia(DateTime.now()));
    return a.year == b.year && a.month == b.month && a.day == b.day;
  }

  /// 1 for Monday to 7 for Sunday.
  static int get weekday => _inIndia(DateTime.now()).weekday;
}
