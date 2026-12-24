import 'dart:async';

import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/api_client.dart';
import '../../core/api_problem.dart';
import '../../core/database.dart';
import '../../core/format.dart';
import '../notifications/alerts.dart';
import 'operation.dart';
import 'phone_store.dart';

typedef SyncState = ({bool busy, ApiProblem? problem});

final syncProvider = NotifierProvider<Sync, SyncState>(Sync.new);

final syncedAtProvider = StreamProvider<DateTime?>((ref) => ref.watch(phoneStoreProvider).watchSyncedAt());

final operationsProvider = StreamProvider<List<Operation>>((ref) => ref.watch(phoneStoreProvider).watchOperations());

/// Fires when the phone gets a network again. A stream, so that tests can decide when that is.
final signalProvider = Provider<Stream<void>>(
  (ref) => Connectivity().onConnectivityChanged.where((now) => !now.contains(ConnectivityResult.none)).map((_) {}),
);

/// Sends what the rep did, then fetches what others did. While the app is open it runs by itself,
/// and [BackgroundSync] runs it now and then while the app is closed.
class Sync extends Notifier<SyncState> {
  /// Having a network is not the same as reaching the server, so waiting for signal alone is not enough.
  static const _retryEvery = Duration(seconds: 30);

  Future<void>? _running;
  bool _again = false;

  @override
  SyncState build() {
    // Another rep means another database and a fresh start.
    ref.watch(phoneStoreProvider);
    final signal = ref.watch(signalProvider).listen((_) => run());
    final timer = Timer.periodic(_retryEvery, (_) => run());
    ref.onDispose(() {
      signal.cancel();
      timer.cancel();
    });
    Future.microtask(run);
    return (busy: false, problem: null);
  }

  /// Saves the work on this phone, then tries to send it. Done as soon as it is saved.
  Future<void> queue(List<NewOperation> operations) async {
    await ref.read(phoneStoreProvider).queue(operations);
    unawaited(run());
  }

  /// One run at a time. Asking during a run adds one more, because that run may already have read the queue.
  Future<void> run() {
    if (_running != null) {
      _again = true;
      return _running!;
    }
    return _running = _runUntilDone().whenComplete(() => _running = null);
  }

  Future<void> _runUntilDone() async {
    // Belongs to the rep who is signed in now. It stops being mounted when somebody else signs in.
    final ref = this.ref;
    if (!ref.mounted) {
      return;
    }
    final store = ref.read(phoneStoreProvider);
    final api = ref.read(apiProvider);
    state = (busy: true, problem: state.problem);
    ApiProblem? problem;
    try {
      do {
        _again = false;
        // Sending first means the pages that follow already include the rep's own work.
        await _push(ref, api, store);
        await _pull(ref, api, store);
      } while (_again && ref.mounted);
      await store.forgetOldWork();
    } on ApiProblem catch (caught) {
      problem = caught;
    } catch (_) {
      // Signing out closes the database, perhaps in the middle of a run.
      if (ref.mounted) {
        rethrow;
      }
    }
    if (ref.mounted) {
      state = (busy: false, problem: problem);
    }
  }

  /// Calls carry the sign-in of the moment, so nothing may be sent once this run's rep has gone.
  static Future<void> _push(Ref ref, ApiClient api, PhoneStore store) async {
    while (true) {
      final batch = await store.nextToSend();
      if (batch.isEmpty || !ref.mounted) {
        return;
      }
      final reply = await api.post('/sync/push', {
        'operations': [for (final operation in batch) _toSend(operation)],
      });
      final answers = {for (final answer in (reply as Json)['answers'] as List) (answer as Json)['id']: answer};
      for (final operation in batch) {
        final answer = answers[operation.id];
        if (answer == null) {
          throw const ApiProblem('The server left something unanswered. Trying again soon.');
        }
        await _save(store, operation, answer);
        if (answer['status'] == 'REFUSED') {
          await _alert(
            ref,
            id: operation.id,
            title: '${operation.title}: not saved',
            body: answer['message'] as String? ?? 'The server refused it.',
          );
        }
      }
    }
  }

  static Json _toSend(Operation operation) => {
    'id': operation.id,
    'type': operation.type,
    'recordId': operation.recordId,
    'details': jsonOf(operation.details),
  };

  static Future<void> _save(PhoneStore store, Operation operation, Json answer) {
    final record = answer['record'] as Json?;
    return store.saveAnswer(
      operation,
      status: switch (answer['status']) {
        'APPLIED' => OperationStatus.sent,
        'NEEDS_OFFICE' => OperationStatus.needsOffice,
        _ => OperationStatus.refused,
      },
      message: answer['message'] as String? ?? _priceChange(operation, record),
      record: record,
    );
  }

  /// The rep told the shop a total. If the office has changed a price since, they need to know.
  static String? _priceChange(Operation operation, Json? saved) {
    if (operation.type != OperationType.placeOrder.code || saved == null) {
      return null;
    }
    final (told, actual) = (jsonOf(operation.shown)['totalPaise'] as int, saved['totalPaise'] as int);
    return told == actual
        ? null
        : 'A price changed. The order is ${fromPaise(actual)}, not ${fromPaise(told)}. Please tell the shop.';
  }

  static Future<void> _pull(Ref ref, ApiClient api, PhoneStore store) async {
    var hasMore = true;
    while (hasMore) {
      final cursor = await store.cursor();
      if (!ref.mounted) {
        return;
      }
      final page = await api.get('/sync/pull', {'cursor': '$cursor'}) as Json;
      final changes = (page['changes'] as List).cast<Json>();
      await store.savePage(changes, page['cursor'] as int);
      // A phone that starts empty gets old news too, and that is not worth an alert.
      if (cursor > 0) {
        await _alertNews(ref, changes);
      }
      hasMore = page['hasMore'] as bool;
    }
  }

  /// The server sends each change once, so nothing here has to remember what was shown before.
  static Future<void> _alertNews(Ref ref, List<Json> changes) async {
    for (final change in changes.where((change) => change['type'] == RecordType.notification.code)) {
      if (change['record'] case {'readAt': null, 'title': final String title, 'body': final String body}) {
        await _alert(ref, id: change['id'] as String, title: title, body: body);
      }
    }
  }

  static Future<void> _alert(Ref ref, {required String id, required String title, required String body}) async {
    if (ref.mounted) {
      await ref.read(alertsProvider).show(id: id, title: title, body: body);
    }
  }
}
