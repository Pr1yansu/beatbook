import 'dart:async';
import 'dart:isolate';
import 'dart:ui';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:workmanager/workmanager.dart';

import '../session/session.dart';
import 'sync.dart';

final backgroundSyncProvider = Provider<BackgroundSync>((ref) => AndroidBackgroundSync());

/// Keeps syncing after the rep has closed the app.
abstract interface class BackgroundSync {
  /// [run] is how the open app syncs.
  Future<void> start(Future<void> Function() run);

  Future<void> stop();
}

/// Android wakes the app about every fifteen minutes, which is as often as it allows, and only with a network.
class AndroidBackgroundSync implements BackgroundSync {
  static const _task = 'sync';

  /// While the app is alive it does the syncing. Two at once would both try to swap the same refresh token,
  /// and the server treats the second swap as theft.
  static const _openApp = 'beatbook.open-app';

  ReceivePort? _calls;

  @override
  Future<void> start(Future<void> Function() run) async {
    final calls = _calls = ReceivePort();
    IsolateNameServer.removePortNameMapping(_openApp);
    IsolateNameServer.registerPortWithName(calls.sendPort, _openApp);
    calls.listen((reply) async {
      await run();
      (reply as SendPort).send(null);
    });

    await Workmanager().initialize(_backgroundMain);
    await Workmanager().registerPeriodicTask(
      _task,
      _task,
      frequency: const Duration(minutes: 15),
      constraints: Constraints(networkType: NetworkType.connected),
      existingWorkPolicy: ExistingPeriodicWorkPolicy.keep,
    );
  }

  @override
  Future<void> stop() async {
    _calls?.close();
    IsolateNameServer.removePortNameMapping(_openApp);
    await Workmanager().cancelByUniqueName(_task);
  }

  static Future<void> _sync() async {
    if (!await _askOpenApp()) {
      await syncOnce(ProviderContainer(retry: (_, _) => null));
    }
  }

  static Future<bool> _askOpenApp() async {
    final app = IsolateNameServer.lookupPortByName(_openApp);
    if (app == null) {
      return false;
    }
    final answer = ReceivePort();
    app.send(answer.sendPort);
    try {
      await answer.first.timeout(const Duration(minutes: 1));
      return true;
    } on TimeoutException {
      return false;
    }
  }
}

/// Android starts this in an isolate of its own, without any screens.
@pragma('vm:entry-point')
void _backgroundMain() {
  Workmanager().executeTask((_, _) async {
    await AndroidBackgroundSync._sync();
    return true;
  });
}

/// One sync for whoever is signed in, then lets go of everything.
Future<void> syncOnce(ProviderContainer app) async {
  try {
    if (await app.read(sessionProvider.future) != null) {
      await app.read(syncProvider.notifier).run();
    }
  } finally {
    app.dispose();
  }
}
