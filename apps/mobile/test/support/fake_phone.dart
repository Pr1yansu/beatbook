import 'dart:async';

import 'package:beatbook/core/api_client.dart';
import 'package:beatbook/core/database.dart';
import 'package:beatbook/features/notifications/alerts.dart';
import 'package:beatbook/features/session/user_store.dart';
import 'package:beatbook/features/sync/background_sync.dart';
import 'package:beatbook/features/sync/sync.dart';
import 'package:beatbook/features/visits/locator.dart';
import 'package:drift/drift.dart';
import 'package:drift/native.dart';
import 'package:flutter_riverpod/misc.dart';
import 'package:sqlite3/sqlite3.dart' as sqlite;

import 'fake_server.dart';

const ravi = {'id': 'u1', 'name': 'Ravi Kumar', 'area': 'Kothrud', 'role': 'REP'};

/// What survives when the app is killed: the sign-in and the database files.
class FakePhone {
  FakePhone({bool signedIn = true})
    : tokens = MemoryTokenStore(signedIn ? (access: 'a', refresh: 'r') : null),
      users = MemoryUserStore(signedIn ? ravi : null) {
    // A restarted app opens the same file again, which is the point of some tests.
    driftRuntimeOptions.dontWarnAboutMultipleDatabases = true;
  }

  final MemoryTokenStore tokens;
  final MemoryUserStore users;
  final signal = StreamController<void>.broadcast();
  final alerts = FakeAlerts();
  final _files = <String, sqlite.Database>{};

  List<Override> overrides(FakeServer server) => [
    httpClientProvider.overrideWithValue(server.client),
    tokenStoreProvider.overrideWithValue(tokens),
    userStoreProvider.overrideWithValue(users),
    openDatabaseProvider.overrideWithValue(_open),
    signalProvider.overrideWithValue(signal.stream),
    locatorProvider.overrideWithValue(() async => null),
    alertsProvider.overrideWithValue(alerts),
    backgroundSyncProvider.overrideWithValue(NoBackgroundSync()),
  ];

  QueryExecutor _open(String name) {
    final file = _files.putIfAbsent(name, sqlite.sqlite3.openInMemory);
    return DatabaseConnection(
      NativeDatabase.opened(file, closeUnderlyingOnClose: false),
      closeStreamsSynchronously: true,
    );
  }
}

class MemoryUserStore implements UserStore {
  MemoryUserStore([this.user]);

  Map<String, dynamic>? user;
  String? number;

  @override
  Future<Map<String, dynamic>?> read() async => user;

  @override
  Future<String?> lastNumber() async => number;

  @override
  Future<void> save(Map<String, dynamic> user) async => this.user = user;
}

class FakeAlerts implements Alerts {
  final taps = StreamController<void>.broadcast();
  final shown = <String>[];

  @override
  Stream<void> get opened => taps.stream;

  @override
  Future<void> askPermission() async {}

  @override
  Future<void> show({required String id, required String title, required String body}) async => shown.add(title);

  @override
  Future<void> clear() async => shown.clear();
}

class NoBackgroundSync implements BackgroundSync {
  @override
  Future<void> start(Future<void> Function() run) async {}

  @override
  Future<void> stop() async {}
}
