import 'dart:convert';

import 'package:drift/drift.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/database.dart';
import 'operation.dart';

final phoneStoreProvider = Provider<PhoneStore>((ref) => PhoneStore(ref.watch(databaseProvider)));

/// Everything the app knows without asking the server.
///
/// Records are only ever what the server said. The rep's own work stays in the queue and is laid over them
/// when they are read. A refused operation therefore disappears from every screen by itself, with nothing to undo.
class PhoneStore {
  PhoneStore(this._db);

  /// The server takes up to a hundred operations at a time.
  static const batchSize = 100;

  final PhoneDatabase _db;

  Stream<List<Json>> watchAll(RecordType type, {String? customerId}) {
    final query = _db.customSelect(
      'SELECT id, json FROM records WHERE type = ?1 ${customerId == null ? '' : 'AND customer_id = ?2'}',
      variables: [Variable(type.code), if (customerId != null) Variable(customerId)],
      readsFrom: {_db.records, _db.operations},
    );
    return query.watch().asyncMap((rows) async {
      final records = {for (final row in rows) row.read<String>('id'): jsonOf(row.read<String>('json'))};
      for (final operation in await _waitingFor(type, customerId: customerId)) {
        records[operation.recordId] = {...?records[operation.recordId], ...jsonOf(operation.shown)};
      }
      return records.values.toList();
    });
  }

  Stream<Json?> watchOne(RecordType type, String id) {
    final query = _db.customSelect(
      'SELECT json FROM records WHERE type = ? AND id = ?',
      variables: [Variable(type.code), Variable(id)],
      readsFrom: {_db.records, _db.operations},
    );
    return query.watch().asyncMap((rows) async {
      final stored = rows.isEmpty ? null : jsonOf(rows.single.read<String>('json'));
      final waiting = (await _waitingFor(type)).where((operation) => operation.recordId == id);
      if (stored == null && waiting.isEmpty) {
        return null;
      }
      return {...?stored, for (final operation in waiting) ...jsonOf(operation.shown)};
    });
  }

  Future<List<Operation>> _waitingFor(RecordType type, {String? customerId}) {
    final query = _db.select(_db.operations)
      ..where((row) => row.status.equalsValue(OperationStatus.waiting) & row.recordType.equals(type.code))
      ..orderBy([(row) => OrderingTerm(expression: row.number)]);
    if (customerId != null) {
      query.where((row) => row.customerId.equals(customerId));
    }
    return query.get();
  }

  /// All or nothing: a visit is never queued without the order that was taken on it.
  Future<void> queue(List<NewOperation> operations) {
    return _db.transaction(() async {
      for (final operation in operations) {
        await _db
            .into(_db.operations)
            .insert(
              OperationsCompanion.insert(
                id: operation.id,
                type: operation.type.code,
                recordType: operation.type.recordType.code,
                recordId: operation.recordId,
                customerId: Value(operation.customerId),
                details: jsonEncode(operation.details),
                shown: jsonEncode(operation.shown),
                title: operation.title,
                madeAt: DateTime.now(),
              ),
            );
      }
    });
  }

  /// Newest first, for the Sync screen.
  Stream<List<Operation>> watchOperations() {
    return (_db.select(_db.operations)..orderBy([(row) => OrderingTerm.desc(row.number)])).watch();
  }

  Future<List<Operation>> nextToSend() {
    return (_db.select(_db.operations)
          ..where((row) => row.status.equalsValue(OperationStatus.waiting))
          ..orderBy([(row) => OrderingTerm(expression: row.number)])
          ..limit(batchSize))
        .get();
  }

  Future<int> countWaiting() {
    return _db.operations.count(where: (row) => row.status.equalsValue(OperationStatus.waiting)).getSingle();
  }

  /// Files the answer together with the saved record, so the screen moves from one to the other without a gap.
  Future<void> saveAnswer(
    Operation operation, {
    required OperationStatus status,
    required String? message,
    required Json? record,
  }) {
    return _db.transaction(() async {
      if (record != null) {
        await _saveRecord(operation.recordType, operation.recordId, record);
      }
      await (_db.update(_db.operations)..where((row) => row.number.equals(operation.number))).write(
        OperationsCompanion(status: Value(status), message: Value(message)),
      );
    });
  }

  Future<int> cursor() async => (await _db.select(_db.syncPositions).getSingleOrNull())?.cursor ?? 0;

  Stream<DateTime?> watchSyncedAt() =>
      _db.select(_db.syncPositions).watchSingleOrNull().map((position) => position?.syncedAt);

  /// The cursor moves in the same transaction as the changes it stands for.
  Future<void> savePage(List<Json> changes, int cursor) {
    return _db.transaction(() async {
      for (final change in changes) {
        final (type, id, record) = (change['type'] as String, change['id'] as String, change['record'] as Json?);
        if (record == null) {
          await (_db.delete(_db.records)..where((row) => row.type.equals(type) & row.id.equals(id))).go();
        } else {
          await _saveRecord(type, id, record);
        }
      }
      await _db
          .into(_db.syncPositions)
          .insertOnConflictUpdate(
            SyncPositionsCompanion.insert(id: const Value(1), cursor: cursor, syncedAt: DateTime.now()),
          );
    });
  }

  Future<void> _saveRecord(String type, String id, Json record) {
    return _db
        .into(_db.records)
        .insertOnConflictUpdate(
          RecordsCompanion.insert(
            type: type,
            id: id,
            json: jsonEncode(record),
            customerId: Value(record['customerId'] as String?),
          ),
        );
  }

  Future<void> dismiss(Operation operation) =>
      (_db.delete(_db.operations)..where((row) => row.number.equals(operation.number))).go();

  /// Sent work stays on the Sync screen for a day. Refusals stay until the rep has seen to them.
  Future<void> forgetOldWork() {
    final yesterday = DateTime.now().subtract(const Duration(days: 1));
    return (_db.delete(_db.operations)..where(
          (row) =>
              row.status.isInValues([OperationStatus.sent, OperationStatus.needsOffice]) &
              row.madeAt.isSmallerThanValue(yesterday),
        ))
        .go();
  }

  Future<void> eraseEverything() {
    return _db.transaction(() async {
      for (final table in _db.allTables) {
        await _db.delete(table).go();
      }
    });
  }
}
