import 'dart:async';

import 'package:flutter_local_notifications/flutter_local_notifications.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

final alertsProvider = Provider<Alerts>((ref) => AndroidAlerts());

/// Alerts in Android's own notification shade. They are made on the phone itself when a sync brings news,
/// so the app needs no Google account and no push service.
abstract interface class Alerts {
  /// Fires when the rep taps an alert, also if that is what started the app.
  Stream<void> get opened;

  /// Android shows its question at most twice, then remembers the answer.
  Future<void> askPermission();

  /// Showing the same [id] again replaces the earlier alert.
  Future<void> show({required String id, required String title, required String body});

  Future<void> clear();
}

class AndroidAlerts implements Alerts {
  static const _details = NotificationDetails(
    android: AndroidNotificationDetails(
      'news',
      'News from the office',
      channelDescription: 'Orders, leads, and work that could not be saved',
      importance: Importance.high,
      priority: Priority.high,
      styleInformation: BigTextStyleInformation(''),
    ),
  );

  final _plugin = FlutterLocalNotificationsPlugin();
  final _opened = StreamController<void>();
  Future<void>? _ready;

  @override
  Stream<void> get opened {
    unawaited(_start());
    return _opened.stream;
  }

  Future<void> _start() => _ready ??= _startOnce();

  Future<void> _startOnce() async {
    await _plugin.initialize(
      settings: const InitializationSettings(android: AndroidInitializationSettings('ic_notification')),
      onDidReceiveNotificationResponse: (_) => _opened.add(null),
    );
    final launch = await _plugin.getNotificationAppLaunchDetails();
    if (launch?.didNotificationLaunchApp ?? false) {
      _opened.add(null);
    }
  }

  @override
  Future<void> askPermission() async {
    await _start();
    await _plugin
        .resolvePlatformSpecificImplementation<AndroidFlutterLocalNotificationsPlugin>()
        ?.requestNotificationsPermission();
  }

  @override
  Future<void> show({required String id, required String title, required String body}) async {
    await _start();
    await _plugin.show(id: _number(id), title: title, body: body, notificationDetails: _details);
  }

  @override
  Future<void> clear() async {
    await _start();
    await _plugin.cancelAll();
  }

  /// Android wants a number. The first part of a UUID is one, and is as good as random.
  static int _number(String id) => int.parse(id.substring(0, 7), radix: 16);
}
