import 'package:drift/drift.dart';
import 'package:drift_flutter/drift_flutter.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../features/session/session.dart';

part 'database.g.dart';

/// What the server last told this phone, kept as it was sent.
class Records extends Table {
  TextColumn get type => text()();
  TextColumn get id => text()();
  TextColumn get json => text()();

  /// Copied out of the JSON, for the few questions that would otherwise read every row.
  TextColumn get customerId => text().nullable()();

  @override
  Set<Column> get primaryKey => {type, id};
}

enum OperationStatus { waiting, sent, needsOffice, refused }

/// What the rep did, in the order they did it. Work waits here until the server has answered.
class Operations extends Table {
  IntColumn get number => integer().autoIncrement()();

  /// Goes with every try, so the server can tell a repeat from new work.
  TextColumn get id => text().unique()();
  TextColumn get type => text()();
  TextColumn get recordType => text()();
  TextColumn get recordId => text()();
  TextColumn get customerId => text().nullable()();

  /// What to send.
  TextColumn get details => text()();

  /// The fields of the record as the rep should see them until the server answers.
  TextColumn get shown => text()();

  /// How the Sync screen names it.
  TextColumn get title => text()();
  DateTimeColumn get madeAt => dateTime()();
  TextColumn get status => textEnum<OperationStatus>().withDefault(const Constant('waiting'))();
  TextColumn get message => text().nullable()();
}

/// One row: how far this phone has read the server's changes.
class SyncPositions extends Table {
  IntColumn get id => integer().withDefault(const Constant(1))();
  IntColumn get cursor => integer()();
  DateTimeColumn get syncedAt => dateTime()();

  @override
  Set<Column> get primaryKey => {id};
}

@DriftDatabase(tables: [Records, Operations, SyncPositions])
class PhoneDatabase extends _$PhoneDatabase {
  PhoneDatabase(super.executor);

  @override
  int get schemaVersion => 1;

  @override
  MigrationStrategy get migration => MigrationStrategy(
    onCreate: (migrator) async {
      await migrator.createAll();
      await customStatement('CREATE INDEX records_customer ON records (type, customer_id)');
      await customStatement('CREATE INDEX operations_status ON operations (status)');
    },
  );
}

/// Opens a file by name. Tests replace this with a database in memory.
final openDatabaseProvider = Provider<QueryExecutor Function(String name)>(
  (ref) =>
      (name) => driftDatabase(
        name: name,
        // Background syncs run in an isolate of their own, and may start while the app is still open.
        native: const DriftNativeOptions(shareAcrossIsolates: true),
      ),
);

/// Each rep has a file of their own, so on a shared phone nobody's unsent work is lost or sent by someone else.
final databaseProvider = Provider<PhoneDatabase>((ref) {
  final userId = ref.watch(sessionProvider.select((session) => session.value?.id));
  if (userId == null) {
    throw StateError('Nobody is signed in');
  }
  final database = PhoneDatabase(ref.watch(openDatabaseProvider)('beatbook_$userId'));
  ref.onDispose(database.close);
  return database;
});
