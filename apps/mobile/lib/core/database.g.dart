// GENERATED CODE - DO NOT MODIFY BY HAND

part of 'database.dart';

// ignore_for_file: type=lint
class $RecordsTable extends Records with TableInfo<$RecordsTable, Record> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $RecordsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _typeMeta = const VerificationMeta('type');
  @override
  late final GeneratedColumn<String> type = GeneratedColumn<String>(
    'type',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _jsonMeta = const VerificationMeta('json');
  @override
  late final GeneratedColumn<String> json = GeneratedColumn<String>(
    'json',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _customerIdMeta = const VerificationMeta('customerId');
  @override
  late final GeneratedColumn<String> customerId = GeneratedColumn<String>(
    'customer_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  @override
  List<GeneratedColumn> get $columns => [type, id, json, customerId];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'records';
  @override
  VerificationContext validateIntegrity(Insertable<Record> instance, {bool isInserting = false}) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('type')) {
      context.handle(_typeMeta, type.isAcceptableOrUnknown(data['type']!, _typeMeta));
    } else if (isInserting) {
      context.missing(_typeMeta);
    }
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('json')) {
      context.handle(_jsonMeta, json.isAcceptableOrUnknown(data['json']!, _jsonMeta));
    } else if (isInserting) {
      context.missing(_jsonMeta);
    }
    if (data.containsKey('customer_id')) {
      context.handle(_customerIdMeta, customerId.isAcceptableOrUnknown(data['customer_id']!, _customerIdMeta));
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {type, id};
  @override
  Record map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return Record(
      type: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}type'])!,
      id: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}id'])!,
      json: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}json'])!,
      customerId: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}customer_id']),
    );
  }

  @override
  $RecordsTable createAlias(String alias) {
    return $RecordsTable(attachedDatabase, alias);
  }
}

class Record extends DataClass implements Insertable<Record> {
  final String type;
  final String id;
  final String json;

  /// Copied out of the JSON, for the few questions that would otherwise read every row.
  final String? customerId;
  const Record({required this.type, required this.id, required this.json, this.customerId});
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['type'] = Variable<String>(type);
    map['id'] = Variable<String>(id);
    map['json'] = Variable<String>(json);
    if (!nullToAbsent || customerId != null) {
      map['customer_id'] = Variable<String>(customerId);
    }
    return map;
  }

  RecordsCompanion toCompanion(bool nullToAbsent) {
    return RecordsCompanion(
      type: Value(type),
      id: Value(id),
      json: Value(json),
      customerId: customerId == null && nullToAbsent ? const Value.absent() : Value(customerId),
    );
  }

  factory Record.fromJson(Map<String, dynamic> json, {ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return Record(
      type: serializer.fromJson<String>(json['type']),
      id: serializer.fromJson<String>(json['id']),
      json: serializer.fromJson<String>(json['json']),
      customerId: serializer.fromJson<String?>(json['customerId']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'type': serializer.toJson<String>(type),
      'id': serializer.toJson<String>(id),
      'json': serializer.toJson<String>(json),
      'customerId': serializer.toJson<String?>(customerId),
    };
  }

  Record copyWith({String? type, String? id, String? json, Value<String?> customerId = const Value.absent()}) => Record(
    type: type ?? this.type,
    id: id ?? this.id,
    json: json ?? this.json,
    customerId: customerId.present ? customerId.value : this.customerId,
  );
  Record copyWithCompanion(RecordsCompanion data) {
    return Record(
      type: data.type.present ? data.type.value : this.type,
      id: data.id.present ? data.id.value : this.id,
      json: data.json.present ? data.json.value : this.json,
      customerId: data.customerId.present ? data.customerId.value : this.customerId,
    );
  }

  @override
  String toString() {
    return (StringBuffer('Record(')
          ..write('type: $type, ')
          ..write('id: $id, ')
          ..write('json: $json, ')
          ..write('customerId: $customerId')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(type, id, json, customerId);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is Record &&
          other.type == this.type &&
          other.id == this.id &&
          other.json == this.json &&
          other.customerId == this.customerId);
}

class RecordsCompanion extends UpdateCompanion<Record> {
  final Value<String> type;
  final Value<String> id;
  final Value<String> json;
  final Value<String?> customerId;
  final Value<int> rowid;
  const RecordsCompanion({
    this.type = const Value.absent(),
    this.id = const Value.absent(),
    this.json = const Value.absent(),
    this.customerId = const Value.absent(),
    this.rowid = const Value.absent(),
  });
  RecordsCompanion.insert({
    required String type,
    required String id,
    required String json,
    this.customerId = const Value.absent(),
    this.rowid = const Value.absent(),
  }) : type = Value(type),
       id = Value(id),
       json = Value(json);
  static Insertable<Record> custom({
    Expression<String>? type,
    Expression<String>? id,
    Expression<String>? json,
    Expression<String>? customerId,
    Expression<int>? rowid,
  }) {
    return RawValuesInsertable({
      if (type != null) 'type': type,
      if (id != null) 'id': id,
      if (json != null) 'json': json,
      if (customerId != null) 'customer_id': customerId,
      if (rowid != null) 'rowid': rowid,
    });
  }

  RecordsCompanion copyWith({
    Value<String>? type,
    Value<String>? id,
    Value<String>? json,
    Value<String?>? customerId,
    Value<int>? rowid,
  }) {
    return RecordsCompanion(
      type: type ?? this.type,
      id: id ?? this.id,
      json: json ?? this.json,
      customerId: customerId ?? this.customerId,
      rowid: rowid ?? this.rowid,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (type.present) {
      map['type'] = Variable<String>(type.value);
    }
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (json.present) {
      map['json'] = Variable<String>(json.value);
    }
    if (customerId.present) {
      map['customer_id'] = Variable<String>(customerId.value);
    }
    if (rowid.present) {
      map['rowid'] = Variable<int>(rowid.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('RecordsCompanion(')
          ..write('type: $type, ')
          ..write('id: $id, ')
          ..write('json: $json, ')
          ..write('customerId: $customerId, ')
          ..write('rowid: $rowid')
          ..write(')'))
        .toString();
  }
}

class $OperationsTable extends Operations with TableInfo<$OperationsTable, Operation> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $OperationsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _numberMeta = const VerificationMeta('number');
  @override
  late final GeneratedColumn<int> number = GeneratedColumn<int>(
    'number',
    aliasedName,
    false,
    hasAutoIncrement: true,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
    defaultConstraints: GeneratedColumn.constraintIsAlways('PRIMARY KEY AUTOINCREMENT'),
  );
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<String> id = GeneratedColumn<String>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
    defaultConstraints: GeneratedColumn.constraintIsAlways('UNIQUE'),
  );
  static const VerificationMeta _typeMeta = const VerificationMeta('type');
  @override
  late final GeneratedColumn<String> type = GeneratedColumn<String>(
    'type',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _recordTypeMeta = const VerificationMeta('recordType');
  @override
  late final GeneratedColumn<String> recordType = GeneratedColumn<String>(
    'record_type',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _recordIdMeta = const VerificationMeta('recordId');
  @override
  late final GeneratedColumn<String> recordId = GeneratedColumn<String>(
    'record_id',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _customerIdMeta = const VerificationMeta('customerId');
  @override
  late final GeneratedColumn<String> customerId = GeneratedColumn<String>(
    'customer_id',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  static const VerificationMeta _detailsMeta = const VerificationMeta('details');
  @override
  late final GeneratedColumn<String> details = GeneratedColumn<String>(
    'details',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _shownMeta = const VerificationMeta('shown');
  @override
  late final GeneratedColumn<String> shown = GeneratedColumn<String>(
    'shown',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _titleMeta = const VerificationMeta('title');
  @override
  late final GeneratedColumn<String> title = GeneratedColumn<String>(
    'title',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _madeAtMeta = const VerificationMeta('madeAt');
  @override
  late final GeneratedColumn<DateTime> madeAt = GeneratedColumn<DateTime>(
    'made_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  @override
  late final GeneratedColumnWithTypeConverter<OperationStatus, String> status = GeneratedColumn<String>(
    'status',
    aliasedName,
    false,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
    defaultValue: const Constant('waiting'),
  ).withConverter<OperationStatus>($OperationsTable.$converterstatus);
  static const VerificationMeta _messageMeta = const VerificationMeta('message');
  @override
  late final GeneratedColumn<String> message = GeneratedColumn<String>(
    'message',
    aliasedName,
    true,
    type: DriftSqlType.string,
    requiredDuringInsert: false,
  );
  @override
  List<GeneratedColumn> get $columns => [
    number,
    id,
    type,
    recordType,
    recordId,
    customerId,
    details,
    shown,
    title,
    madeAt,
    status,
    message,
  ];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'operations';
  @override
  VerificationContext validateIntegrity(Insertable<Operation> instance, {bool isInserting = false}) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('number')) {
      context.handle(_numberMeta, number.isAcceptableOrUnknown(data['number']!, _numberMeta));
    }
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    } else if (isInserting) {
      context.missing(_idMeta);
    }
    if (data.containsKey('type')) {
      context.handle(_typeMeta, type.isAcceptableOrUnknown(data['type']!, _typeMeta));
    } else if (isInserting) {
      context.missing(_typeMeta);
    }
    if (data.containsKey('record_type')) {
      context.handle(_recordTypeMeta, recordType.isAcceptableOrUnknown(data['record_type']!, _recordTypeMeta));
    } else if (isInserting) {
      context.missing(_recordTypeMeta);
    }
    if (data.containsKey('record_id')) {
      context.handle(_recordIdMeta, recordId.isAcceptableOrUnknown(data['record_id']!, _recordIdMeta));
    } else if (isInserting) {
      context.missing(_recordIdMeta);
    }
    if (data.containsKey('customer_id')) {
      context.handle(_customerIdMeta, customerId.isAcceptableOrUnknown(data['customer_id']!, _customerIdMeta));
    }
    if (data.containsKey('details')) {
      context.handle(_detailsMeta, details.isAcceptableOrUnknown(data['details']!, _detailsMeta));
    } else if (isInserting) {
      context.missing(_detailsMeta);
    }
    if (data.containsKey('shown')) {
      context.handle(_shownMeta, shown.isAcceptableOrUnknown(data['shown']!, _shownMeta));
    } else if (isInserting) {
      context.missing(_shownMeta);
    }
    if (data.containsKey('title')) {
      context.handle(_titleMeta, title.isAcceptableOrUnknown(data['title']!, _titleMeta));
    } else if (isInserting) {
      context.missing(_titleMeta);
    }
    if (data.containsKey('made_at')) {
      context.handle(_madeAtMeta, madeAt.isAcceptableOrUnknown(data['made_at']!, _madeAtMeta));
    } else if (isInserting) {
      context.missing(_madeAtMeta);
    }
    if (data.containsKey('message')) {
      context.handle(_messageMeta, message.isAcceptableOrUnknown(data['message']!, _messageMeta));
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {number};
  @override
  Operation map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return Operation(
      number: attachedDatabase.typeMapping.read(DriftSqlType.int, data['${effectivePrefix}number'])!,
      id: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}id'])!,
      type: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}type'])!,
      recordType: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}record_type'])!,
      recordId: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}record_id'])!,
      customerId: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}customer_id']),
      details: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}details'])!,
      shown: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}shown'])!,
      title: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}title'])!,
      madeAt: attachedDatabase.typeMapping.read(DriftSqlType.dateTime, data['${effectivePrefix}made_at'])!,
      status: $OperationsTable.$converterstatus.fromSql(
        attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}status'])!,
      ),
      message: attachedDatabase.typeMapping.read(DriftSqlType.string, data['${effectivePrefix}message']),
    );
  }

  @override
  $OperationsTable createAlias(String alias) {
    return $OperationsTable(attachedDatabase, alias);
  }

  static JsonTypeConverter2<OperationStatus, String, String> $converterstatus =
      const EnumNameConverter<OperationStatus>(OperationStatus.values);
}

class Operation extends DataClass implements Insertable<Operation> {
  final int number;

  /// Goes with every try, so the server can tell a repeat from new work.
  final String id;
  final String type;
  final String recordType;
  final String recordId;
  final String? customerId;

  /// What to send.
  final String details;

  /// The fields of the record as the rep should see them until the server answers.
  final String shown;

  /// How the Sync screen names it.
  final String title;
  final DateTime madeAt;
  final OperationStatus status;
  final String? message;
  const Operation({
    required this.number,
    required this.id,
    required this.type,
    required this.recordType,
    required this.recordId,
    this.customerId,
    required this.details,
    required this.shown,
    required this.title,
    required this.madeAt,
    required this.status,
    this.message,
  });
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['number'] = Variable<int>(number);
    map['id'] = Variable<String>(id);
    map['type'] = Variable<String>(type);
    map['record_type'] = Variable<String>(recordType);
    map['record_id'] = Variable<String>(recordId);
    if (!nullToAbsent || customerId != null) {
      map['customer_id'] = Variable<String>(customerId);
    }
    map['details'] = Variable<String>(details);
    map['shown'] = Variable<String>(shown);
    map['title'] = Variable<String>(title);
    map['made_at'] = Variable<DateTime>(madeAt);
    {
      map['status'] = Variable<String>($OperationsTable.$converterstatus.toSql(status));
    }
    if (!nullToAbsent || message != null) {
      map['message'] = Variable<String>(message);
    }
    return map;
  }

  OperationsCompanion toCompanion(bool nullToAbsent) {
    return OperationsCompanion(
      number: Value(number),
      id: Value(id),
      type: Value(type),
      recordType: Value(recordType),
      recordId: Value(recordId),
      customerId: customerId == null && nullToAbsent ? const Value.absent() : Value(customerId),
      details: Value(details),
      shown: Value(shown),
      title: Value(title),
      madeAt: Value(madeAt),
      status: Value(status),
      message: message == null && nullToAbsent ? const Value.absent() : Value(message),
    );
  }

  factory Operation.fromJson(Map<String, dynamic> json, {ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return Operation(
      number: serializer.fromJson<int>(json['number']),
      id: serializer.fromJson<String>(json['id']),
      type: serializer.fromJson<String>(json['type']),
      recordType: serializer.fromJson<String>(json['recordType']),
      recordId: serializer.fromJson<String>(json['recordId']),
      customerId: serializer.fromJson<String?>(json['customerId']),
      details: serializer.fromJson<String>(json['details']),
      shown: serializer.fromJson<String>(json['shown']),
      title: serializer.fromJson<String>(json['title']),
      madeAt: serializer.fromJson<DateTime>(json['madeAt']),
      status: $OperationsTable.$converterstatus.fromJson(serializer.fromJson<String>(json['status'])),
      message: serializer.fromJson<String?>(json['message']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'number': serializer.toJson<int>(number),
      'id': serializer.toJson<String>(id),
      'type': serializer.toJson<String>(type),
      'recordType': serializer.toJson<String>(recordType),
      'recordId': serializer.toJson<String>(recordId),
      'customerId': serializer.toJson<String?>(customerId),
      'details': serializer.toJson<String>(details),
      'shown': serializer.toJson<String>(shown),
      'title': serializer.toJson<String>(title),
      'madeAt': serializer.toJson<DateTime>(madeAt),
      'status': serializer.toJson<String>($OperationsTable.$converterstatus.toJson(status)),
      'message': serializer.toJson<String?>(message),
    };
  }

  Operation copyWith({
    int? number,
    String? id,
    String? type,
    String? recordType,
    String? recordId,
    Value<String?> customerId = const Value.absent(),
    String? details,
    String? shown,
    String? title,
    DateTime? madeAt,
    OperationStatus? status,
    Value<String?> message = const Value.absent(),
  }) => Operation(
    number: number ?? this.number,
    id: id ?? this.id,
    type: type ?? this.type,
    recordType: recordType ?? this.recordType,
    recordId: recordId ?? this.recordId,
    customerId: customerId.present ? customerId.value : this.customerId,
    details: details ?? this.details,
    shown: shown ?? this.shown,
    title: title ?? this.title,
    madeAt: madeAt ?? this.madeAt,
    status: status ?? this.status,
    message: message.present ? message.value : this.message,
  );
  Operation copyWithCompanion(OperationsCompanion data) {
    return Operation(
      number: data.number.present ? data.number.value : this.number,
      id: data.id.present ? data.id.value : this.id,
      type: data.type.present ? data.type.value : this.type,
      recordType: data.recordType.present ? data.recordType.value : this.recordType,
      recordId: data.recordId.present ? data.recordId.value : this.recordId,
      customerId: data.customerId.present ? data.customerId.value : this.customerId,
      details: data.details.present ? data.details.value : this.details,
      shown: data.shown.present ? data.shown.value : this.shown,
      title: data.title.present ? data.title.value : this.title,
      madeAt: data.madeAt.present ? data.madeAt.value : this.madeAt,
      status: data.status.present ? data.status.value : this.status,
      message: data.message.present ? data.message.value : this.message,
    );
  }

  @override
  String toString() {
    return (StringBuffer('Operation(')
          ..write('number: $number, ')
          ..write('id: $id, ')
          ..write('type: $type, ')
          ..write('recordType: $recordType, ')
          ..write('recordId: $recordId, ')
          ..write('customerId: $customerId, ')
          ..write('details: $details, ')
          ..write('shown: $shown, ')
          ..write('title: $title, ')
          ..write('madeAt: $madeAt, ')
          ..write('status: $status, ')
          ..write('message: $message')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode =>
      Object.hash(number, id, type, recordType, recordId, customerId, details, shown, title, madeAt, status, message);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is Operation &&
          other.number == this.number &&
          other.id == this.id &&
          other.type == this.type &&
          other.recordType == this.recordType &&
          other.recordId == this.recordId &&
          other.customerId == this.customerId &&
          other.details == this.details &&
          other.shown == this.shown &&
          other.title == this.title &&
          other.madeAt == this.madeAt &&
          other.status == this.status &&
          other.message == this.message);
}

class OperationsCompanion extends UpdateCompanion<Operation> {
  final Value<int> number;
  final Value<String> id;
  final Value<String> type;
  final Value<String> recordType;
  final Value<String> recordId;
  final Value<String?> customerId;
  final Value<String> details;
  final Value<String> shown;
  final Value<String> title;
  final Value<DateTime> madeAt;
  final Value<OperationStatus> status;
  final Value<String?> message;
  const OperationsCompanion({
    this.number = const Value.absent(),
    this.id = const Value.absent(),
    this.type = const Value.absent(),
    this.recordType = const Value.absent(),
    this.recordId = const Value.absent(),
    this.customerId = const Value.absent(),
    this.details = const Value.absent(),
    this.shown = const Value.absent(),
    this.title = const Value.absent(),
    this.madeAt = const Value.absent(),
    this.status = const Value.absent(),
    this.message = const Value.absent(),
  });
  OperationsCompanion.insert({
    this.number = const Value.absent(),
    required String id,
    required String type,
    required String recordType,
    required String recordId,
    this.customerId = const Value.absent(),
    required String details,
    required String shown,
    required String title,
    required DateTime madeAt,
    this.status = const Value.absent(),
    this.message = const Value.absent(),
  }) : id = Value(id),
       type = Value(type),
       recordType = Value(recordType),
       recordId = Value(recordId),
       details = Value(details),
       shown = Value(shown),
       title = Value(title),
       madeAt = Value(madeAt);
  static Insertable<Operation> custom({
    Expression<int>? number,
    Expression<String>? id,
    Expression<String>? type,
    Expression<String>? recordType,
    Expression<String>? recordId,
    Expression<String>? customerId,
    Expression<String>? details,
    Expression<String>? shown,
    Expression<String>? title,
    Expression<DateTime>? madeAt,
    Expression<String>? status,
    Expression<String>? message,
  }) {
    return RawValuesInsertable({
      if (number != null) 'number': number,
      if (id != null) 'id': id,
      if (type != null) 'type': type,
      if (recordType != null) 'record_type': recordType,
      if (recordId != null) 'record_id': recordId,
      if (customerId != null) 'customer_id': customerId,
      if (details != null) 'details': details,
      if (shown != null) 'shown': shown,
      if (title != null) 'title': title,
      if (madeAt != null) 'made_at': madeAt,
      if (status != null) 'status': status,
      if (message != null) 'message': message,
    });
  }

  OperationsCompanion copyWith({
    Value<int>? number,
    Value<String>? id,
    Value<String>? type,
    Value<String>? recordType,
    Value<String>? recordId,
    Value<String?>? customerId,
    Value<String>? details,
    Value<String>? shown,
    Value<String>? title,
    Value<DateTime>? madeAt,
    Value<OperationStatus>? status,
    Value<String?>? message,
  }) {
    return OperationsCompanion(
      number: number ?? this.number,
      id: id ?? this.id,
      type: type ?? this.type,
      recordType: recordType ?? this.recordType,
      recordId: recordId ?? this.recordId,
      customerId: customerId ?? this.customerId,
      details: details ?? this.details,
      shown: shown ?? this.shown,
      title: title ?? this.title,
      madeAt: madeAt ?? this.madeAt,
      status: status ?? this.status,
      message: message ?? this.message,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (number.present) {
      map['number'] = Variable<int>(number.value);
    }
    if (id.present) {
      map['id'] = Variable<String>(id.value);
    }
    if (type.present) {
      map['type'] = Variable<String>(type.value);
    }
    if (recordType.present) {
      map['record_type'] = Variable<String>(recordType.value);
    }
    if (recordId.present) {
      map['record_id'] = Variable<String>(recordId.value);
    }
    if (customerId.present) {
      map['customer_id'] = Variable<String>(customerId.value);
    }
    if (details.present) {
      map['details'] = Variable<String>(details.value);
    }
    if (shown.present) {
      map['shown'] = Variable<String>(shown.value);
    }
    if (title.present) {
      map['title'] = Variable<String>(title.value);
    }
    if (madeAt.present) {
      map['made_at'] = Variable<DateTime>(madeAt.value);
    }
    if (status.present) {
      map['status'] = Variable<String>($OperationsTable.$converterstatus.toSql(status.value));
    }
    if (message.present) {
      map['message'] = Variable<String>(message.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('OperationsCompanion(')
          ..write('number: $number, ')
          ..write('id: $id, ')
          ..write('type: $type, ')
          ..write('recordType: $recordType, ')
          ..write('recordId: $recordId, ')
          ..write('customerId: $customerId, ')
          ..write('details: $details, ')
          ..write('shown: $shown, ')
          ..write('title: $title, ')
          ..write('madeAt: $madeAt, ')
          ..write('status: $status, ')
          ..write('message: $message')
          ..write(')'))
        .toString();
  }
}

class $SyncPositionsTable extends SyncPositions with TableInfo<$SyncPositionsTable, SyncPosition> {
  @override
  final GeneratedDatabase attachedDatabase;
  final String? _alias;
  $SyncPositionsTable(this.attachedDatabase, [this._alias]);
  static const VerificationMeta _idMeta = const VerificationMeta('id');
  @override
  late final GeneratedColumn<int> id = GeneratedColumn<int>(
    'id',
    aliasedName,
    false,
    type: DriftSqlType.int,
    requiredDuringInsert: false,
    defaultValue: const Constant(1),
  );
  static const VerificationMeta _cursorMeta = const VerificationMeta('cursor');
  @override
  late final GeneratedColumn<int> cursor = GeneratedColumn<int>(
    'cursor',
    aliasedName,
    false,
    type: DriftSqlType.int,
    requiredDuringInsert: true,
  );
  static const VerificationMeta _syncedAtMeta = const VerificationMeta('syncedAt');
  @override
  late final GeneratedColumn<DateTime> syncedAt = GeneratedColumn<DateTime>(
    'synced_at',
    aliasedName,
    false,
    type: DriftSqlType.dateTime,
    requiredDuringInsert: true,
  );
  @override
  List<GeneratedColumn> get $columns => [id, cursor, syncedAt];
  @override
  String get aliasedName => _alias ?? actualTableName;
  @override
  String get actualTableName => $name;
  static const String $name = 'sync_positions';
  @override
  VerificationContext validateIntegrity(Insertable<SyncPosition> instance, {bool isInserting = false}) {
    final context = VerificationContext();
    final data = instance.toColumns(true);
    if (data.containsKey('id')) {
      context.handle(_idMeta, id.isAcceptableOrUnknown(data['id']!, _idMeta));
    }
    if (data.containsKey('cursor')) {
      context.handle(_cursorMeta, cursor.isAcceptableOrUnknown(data['cursor']!, _cursorMeta));
    } else if (isInserting) {
      context.missing(_cursorMeta);
    }
    if (data.containsKey('synced_at')) {
      context.handle(_syncedAtMeta, syncedAt.isAcceptableOrUnknown(data['synced_at']!, _syncedAtMeta));
    } else if (isInserting) {
      context.missing(_syncedAtMeta);
    }
    return context;
  }

  @override
  Set<GeneratedColumn> get $primaryKey => {id};
  @override
  SyncPosition map(Map<String, dynamic> data, {String? tablePrefix}) {
    final effectivePrefix = tablePrefix != null ? '$tablePrefix.' : '';
    return SyncPosition(
      id: attachedDatabase.typeMapping.read(DriftSqlType.int, data['${effectivePrefix}id'])!,
      cursor: attachedDatabase.typeMapping.read(DriftSqlType.int, data['${effectivePrefix}cursor'])!,
      syncedAt: attachedDatabase.typeMapping.read(DriftSqlType.dateTime, data['${effectivePrefix}synced_at'])!,
    );
  }

  @override
  $SyncPositionsTable createAlias(String alias) {
    return $SyncPositionsTable(attachedDatabase, alias);
  }
}

class SyncPosition extends DataClass implements Insertable<SyncPosition> {
  final int id;
  final int cursor;
  final DateTime syncedAt;
  const SyncPosition({required this.id, required this.cursor, required this.syncedAt});
  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    map['id'] = Variable<int>(id);
    map['cursor'] = Variable<int>(cursor);
    map['synced_at'] = Variable<DateTime>(syncedAt);
    return map;
  }

  SyncPositionsCompanion toCompanion(bool nullToAbsent) {
    return SyncPositionsCompanion(id: Value(id), cursor: Value(cursor), syncedAt: Value(syncedAt));
  }

  factory SyncPosition.fromJson(Map<String, dynamic> json, {ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return SyncPosition(
      id: serializer.fromJson<int>(json['id']),
      cursor: serializer.fromJson<int>(json['cursor']),
      syncedAt: serializer.fromJson<DateTime>(json['syncedAt']),
    );
  }
  @override
  Map<String, dynamic> toJson({ValueSerializer? serializer}) {
    serializer ??= driftRuntimeOptions.defaultSerializer;
    return <String, dynamic>{
      'id': serializer.toJson<int>(id),
      'cursor': serializer.toJson<int>(cursor),
      'syncedAt': serializer.toJson<DateTime>(syncedAt),
    };
  }

  SyncPosition copyWith({int? id, int? cursor, DateTime? syncedAt}) =>
      SyncPosition(id: id ?? this.id, cursor: cursor ?? this.cursor, syncedAt: syncedAt ?? this.syncedAt);
  SyncPosition copyWithCompanion(SyncPositionsCompanion data) {
    return SyncPosition(
      id: data.id.present ? data.id.value : this.id,
      cursor: data.cursor.present ? data.cursor.value : this.cursor,
      syncedAt: data.syncedAt.present ? data.syncedAt.value : this.syncedAt,
    );
  }

  @override
  String toString() {
    return (StringBuffer('SyncPosition(')
          ..write('id: $id, ')
          ..write('cursor: $cursor, ')
          ..write('syncedAt: $syncedAt')
          ..write(')'))
        .toString();
  }

  @override
  int get hashCode => Object.hash(id, cursor, syncedAt);
  @override
  bool operator ==(Object other) =>
      identical(this, other) ||
      (other is SyncPosition && other.id == this.id && other.cursor == this.cursor && other.syncedAt == this.syncedAt);
}

class SyncPositionsCompanion extends UpdateCompanion<SyncPosition> {
  final Value<int> id;
  final Value<int> cursor;
  final Value<DateTime> syncedAt;
  const SyncPositionsCompanion({
    this.id = const Value.absent(),
    this.cursor = const Value.absent(),
    this.syncedAt = const Value.absent(),
  });
  SyncPositionsCompanion.insert({this.id = const Value.absent(), required int cursor, required DateTime syncedAt})
    : cursor = Value(cursor),
      syncedAt = Value(syncedAt);
  static Insertable<SyncPosition> custom({
    Expression<int>? id,
    Expression<int>? cursor,
    Expression<DateTime>? syncedAt,
  }) {
    return RawValuesInsertable({
      if (id != null) 'id': id,
      if (cursor != null) 'cursor': cursor,
      if (syncedAt != null) 'synced_at': syncedAt,
    });
  }

  SyncPositionsCompanion copyWith({Value<int>? id, Value<int>? cursor, Value<DateTime>? syncedAt}) {
    return SyncPositionsCompanion(
      id: id ?? this.id,
      cursor: cursor ?? this.cursor,
      syncedAt: syncedAt ?? this.syncedAt,
    );
  }

  @override
  Map<String, Expression> toColumns(bool nullToAbsent) {
    final map = <String, Expression>{};
    if (id.present) {
      map['id'] = Variable<int>(id.value);
    }
    if (cursor.present) {
      map['cursor'] = Variable<int>(cursor.value);
    }
    if (syncedAt.present) {
      map['synced_at'] = Variable<DateTime>(syncedAt.value);
    }
    return map;
  }

  @override
  String toString() {
    return (StringBuffer('SyncPositionsCompanion(')
          ..write('id: $id, ')
          ..write('cursor: $cursor, ')
          ..write('syncedAt: $syncedAt')
          ..write(')'))
        .toString();
  }
}

abstract class _$PhoneDatabase extends GeneratedDatabase {
  _$PhoneDatabase(QueryExecutor e) : super(e);
  $PhoneDatabaseManager get managers => $PhoneDatabaseManager(this);
  late final $RecordsTable records = $RecordsTable(this);
  late final $OperationsTable operations = $OperationsTable(this);
  late final $SyncPositionsTable syncPositions = $SyncPositionsTable(this);
  @override
  Iterable<TableInfo<Table, Object?>> get allTables => allSchemaEntities.whereType<TableInfo<Table, Object?>>();
  @override
  List<DatabaseSchemaEntity> get allSchemaEntities => [records, operations, syncPositions];
}

typedef $$RecordsTableCreateCompanionBuilder = RecordsCompanion Function({
  required String type,
  required String id,
  required String json,
  Value<String?> customerId,
  Value<int> rowid,
});
typedef $$RecordsTableUpdateCompanionBuilder = RecordsCompanion Function({
  Value<String> type,
  Value<String> id,
  Value<String> json,
  Value<String?> customerId,
  Value<int> rowid,
});

class $$RecordsTableFilterComposer extends Composer<_$PhoneDatabase, $RecordsTable> {
  $$RecordsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<String> get type => $composableBuilder(column: $table.type, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get id => $composableBuilder(column: $table.id, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get json => $composableBuilder(column: $table.json, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get customerId =>
      $composableBuilder(column: $table.customerId, builder: (column) => ColumnFilters(column));
}

class $$RecordsTableOrderingComposer extends Composer<_$PhoneDatabase, $RecordsTable> {
  $$RecordsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<String> get type =>
      $composableBuilder(column: $table.type, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get id => $composableBuilder(column: $table.id, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get json =>
      $composableBuilder(column: $table.json, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get customerId =>
      $composableBuilder(column: $table.customerId, builder: (column) => ColumnOrderings(column));
}

class $$RecordsTableAnnotationComposer extends Composer<_$PhoneDatabase, $RecordsTable> {
  $$RecordsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<String> get type => $composableBuilder(column: $table.type, builder: (column) => column);

  GeneratedColumn<String> get id => $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get json => $composableBuilder(column: $table.json, builder: (column) => column);

  GeneratedColumn<String> get customerId => $composableBuilder(column: $table.customerId, builder: (column) => column);
}

class $$RecordsTableTableManager
    extends
        RootTableManager<
          _$PhoneDatabase,
          $RecordsTable,
          Record,
          $$RecordsTableFilterComposer,
          $$RecordsTableOrderingComposer,
          $$RecordsTableAnnotationComposer,
          $$RecordsTableCreateCompanionBuilder,
          $$RecordsTableUpdateCompanionBuilder,
          (Record, BaseReferences<_$PhoneDatabase, $RecordsTable, Record>),
          Record,
          PrefetchHooks Function()
        > {
  $$RecordsTableTableManager(_$PhoneDatabase db, $RecordsTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () => $$RecordsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () => $$RecordsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () => $$RecordsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback: ({
            Value<String> type = const Value.absent(),
            Value<String> id = const Value.absent(),
            Value<String> json = const Value.absent(),
            Value<String?> customerId = const Value.absent(),
            Value<int> rowid = const Value.absent(),
          }) => RecordsCompanion(type: type, id: id, json: json, customerId: customerId, rowid: rowid),
          createCompanionCallback: ({
            required String type,
            required String id,
            required String json,
            Value<String?> customerId = const Value.absent(),
            Value<int> rowid = const Value.absent(),
          }) => RecordsCompanion.insert(type: type, id: id, json: json, customerId: customerId, rowid: rowid),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$RecordsTable, Record>(table),
                  BaseReferences<_$PhoneDatabase, $RecordsTable, Record>(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$RecordsTableProcessedTableManager =
    ProcessedTableManager<
      _$PhoneDatabase,
      $RecordsTable,
      Record,
      $$RecordsTableFilterComposer,
      $$RecordsTableOrderingComposer,
      $$RecordsTableAnnotationComposer,
      $$RecordsTableCreateCompanionBuilder,
      $$RecordsTableUpdateCompanionBuilder,
      (Record, BaseReferences<_$PhoneDatabase, $RecordsTable, Record>),
      Record,
      PrefetchHooks Function()
    >;
typedef $$OperationsTableCreateCompanionBuilder = OperationsCompanion Function({
  Value<int> number,
  required String id,
  required String type,
  required String recordType,
  required String recordId,
  Value<String?> customerId,
  required String details,
  required String shown,
  required String title,
  required DateTime madeAt,
  Value<OperationStatus> status,
  Value<String?> message,
});
typedef $$OperationsTableUpdateCompanionBuilder = OperationsCompanion Function({
  Value<int> number,
  Value<String> id,
  Value<String> type,
  Value<String> recordType,
  Value<String> recordId,
  Value<String?> customerId,
  Value<String> details,
  Value<String> shown,
  Value<String> title,
  Value<DateTime> madeAt,
  Value<OperationStatus> status,
  Value<String?> message,
});

class $$OperationsTableFilterComposer extends Composer<_$PhoneDatabase, $OperationsTable> {
  $$OperationsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<int> get number =>
      $composableBuilder(column: $table.number, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get id => $composableBuilder(column: $table.id, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get type => $composableBuilder(column: $table.type, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get recordType =>
      $composableBuilder(column: $table.recordType, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get recordId =>
      $composableBuilder(column: $table.recordId, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get customerId =>
      $composableBuilder(column: $table.customerId, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get details =>
      $composableBuilder(column: $table.details, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get shown =>
      $composableBuilder(column: $table.shown, builder: (column) => ColumnFilters(column));

  ColumnFilters<String> get title =>
      $composableBuilder(column: $table.title, builder: (column) => ColumnFilters(column));

  ColumnFilters<DateTime> get madeAt =>
      $composableBuilder(column: $table.madeAt, builder: (column) => ColumnFilters(column));

  ColumnWithTypeConverterFilters<OperationStatus, OperationStatus, String> get status =>
      $composableBuilder(column: $table.status, builder: (column) => ColumnWithTypeConverterFilters(column));

  ColumnFilters<String> get message =>
      $composableBuilder(column: $table.message, builder: (column) => ColumnFilters(column));
}

class $$OperationsTableOrderingComposer extends Composer<_$PhoneDatabase, $OperationsTable> {
  $$OperationsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<int> get number =>
      $composableBuilder(column: $table.number, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get id => $composableBuilder(column: $table.id, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get type =>
      $composableBuilder(column: $table.type, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get recordType =>
      $composableBuilder(column: $table.recordType, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get recordId =>
      $composableBuilder(column: $table.recordId, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get customerId =>
      $composableBuilder(column: $table.customerId, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get details =>
      $composableBuilder(column: $table.details, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get shown =>
      $composableBuilder(column: $table.shown, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get title =>
      $composableBuilder(column: $table.title, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<DateTime> get madeAt =>
      $composableBuilder(column: $table.madeAt, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get status =>
      $composableBuilder(column: $table.status, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<String> get message =>
      $composableBuilder(column: $table.message, builder: (column) => ColumnOrderings(column));
}

class $$OperationsTableAnnotationComposer extends Composer<_$PhoneDatabase, $OperationsTable> {
  $$OperationsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<int> get number => $composableBuilder(column: $table.number, builder: (column) => column);

  GeneratedColumn<String> get id => $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<String> get type => $composableBuilder(column: $table.type, builder: (column) => column);

  GeneratedColumn<String> get recordType => $composableBuilder(column: $table.recordType, builder: (column) => column);

  GeneratedColumn<String> get recordId => $composableBuilder(column: $table.recordId, builder: (column) => column);

  GeneratedColumn<String> get customerId => $composableBuilder(column: $table.customerId, builder: (column) => column);

  GeneratedColumn<String> get details => $composableBuilder(column: $table.details, builder: (column) => column);

  GeneratedColumn<String> get shown => $composableBuilder(column: $table.shown, builder: (column) => column);

  GeneratedColumn<String> get title => $composableBuilder(column: $table.title, builder: (column) => column);

  GeneratedColumn<DateTime> get madeAt => $composableBuilder(column: $table.madeAt, builder: (column) => column);

  GeneratedColumnWithTypeConverter<OperationStatus, String> get status =>
      $composableBuilder(column: $table.status, builder: (column) => column);

  GeneratedColumn<String> get message => $composableBuilder(column: $table.message, builder: (column) => column);
}

class $$OperationsTableTableManager
    extends
        RootTableManager<
          _$PhoneDatabase,
          $OperationsTable,
          Operation,
          $$OperationsTableFilterComposer,
          $$OperationsTableOrderingComposer,
          $$OperationsTableAnnotationComposer,
          $$OperationsTableCreateCompanionBuilder,
          $$OperationsTableUpdateCompanionBuilder,
          (Operation, BaseReferences<_$PhoneDatabase, $OperationsTable, Operation>),
          Operation,
          PrefetchHooks Function()
        > {
  $$OperationsTableTableManager(_$PhoneDatabase db, $OperationsTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () => $$OperationsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () => $$OperationsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () => $$OperationsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback:
              ({
                Value<int> number = const Value.absent(),
                Value<String> id = const Value.absent(),
                Value<String> type = const Value.absent(),
                Value<String> recordType = const Value.absent(),
                Value<String> recordId = const Value.absent(),
                Value<String?> customerId = const Value.absent(),
                Value<String> details = const Value.absent(),
                Value<String> shown = const Value.absent(),
                Value<String> title = const Value.absent(),
                Value<DateTime> madeAt = const Value.absent(),
                Value<OperationStatus> status = const Value.absent(),
                Value<String?> message = const Value.absent(),
              }) => OperationsCompanion(
                number: number,
                id: id,
                type: type,
                recordType: recordType,
                recordId: recordId,
                customerId: customerId,
                details: details,
                shown: shown,
                title: title,
                madeAt: madeAt,
                status: status,
                message: message,
              ),
          createCompanionCallback:
              ({
                Value<int> number = const Value.absent(),
                required String id,
                required String type,
                required String recordType,
                required String recordId,
                Value<String?> customerId = const Value.absent(),
                required String details,
                required String shown,
                required String title,
                required DateTime madeAt,
                Value<OperationStatus> status = const Value.absent(),
                Value<String?> message = const Value.absent(),
              }) => OperationsCompanion.insert(
                number: number,
                id: id,
                type: type,
                recordType: recordType,
                recordId: recordId,
                customerId: customerId,
                details: details,
                shown: shown,
                title: title,
                madeAt: madeAt,
                status: status,
                message: message,
              ),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$OperationsTable, Operation>(table),
                  BaseReferences<_$PhoneDatabase, $OperationsTable, Operation>(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$OperationsTableProcessedTableManager =
    ProcessedTableManager<
      _$PhoneDatabase,
      $OperationsTable,
      Operation,
      $$OperationsTableFilterComposer,
      $$OperationsTableOrderingComposer,
      $$OperationsTableAnnotationComposer,
      $$OperationsTableCreateCompanionBuilder,
      $$OperationsTableUpdateCompanionBuilder,
      (Operation, BaseReferences<_$PhoneDatabase, $OperationsTable, Operation>),
      Operation,
      PrefetchHooks Function()
    >;
typedef $$SyncPositionsTableCreateCompanionBuilder = SyncPositionsCompanion Function({
  Value<int> id,
  required int cursor,
  required DateTime syncedAt,
});
typedef $$SyncPositionsTableUpdateCompanionBuilder = SyncPositionsCompanion Function({
  Value<int> id,
  Value<int> cursor,
  Value<DateTime> syncedAt,
});

class $$SyncPositionsTableFilterComposer extends Composer<_$PhoneDatabase, $SyncPositionsTable> {
  $$SyncPositionsTableFilterComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnFilters<int> get id => $composableBuilder(column: $table.id, builder: (column) => ColumnFilters(column));

  ColumnFilters<int> get cursor =>
      $composableBuilder(column: $table.cursor, builder: (column) => ColumnFilters(column));

  ColumnFilters<DateTime> get syncedAt =>
      $composableBuilder(column: $table.syncedAt, builder: (column) => ColumnFilters(column));
}

class $$SyncPositionsTableOrderingComposer extends Composer<_$PhoneDatabase, $SyncPositionsTable> {
  $$SyncPositionsTableOrderingComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  ColumnOrderings<int> get id => $composableBuilder(column: $table.id, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<int> get cursor =>
      $composableBuilder(column: $table.cursor, builder: (column) => ColumnOrderings(column));

  ColumnOrderings<DateTime> get syncedAt =>
      $composableBuilder(column: $table.syncedAt, builder: (column) => ColumnOrderings(column));
}

class $$SyncPositionsTableAnnotationComposer extends Composer<_$PhoneDatabase, $SyncPositionsTable> {
  $$SyncPositionsTableAnnotationComposer({
    required super.$db,
    required super.$table,
    super.joinBuilder,
    super.$addJoinBuilderToRootComposer,
    super.$removeJoinBuilderFromRootComposer,
  });
  GeneratedColumn<int> get id => $composableBuilder(column: $table.id, builder: (column) => column);

  GeneratedColumn<int> get cursor => $composableBuilder(column: $table.cursor, builder: (column) => column);

  GeneratedColumn<DateTime> get syncedAt => $composableBuilder(column: $table.syncedAt, builder: (column) => column);
}

class $$SyncPositionsTableTableManager
    extends
        RootTableManager<
          _$PhoneDatabase,
          $SyncPositionsTable,
          SyncPosition,
          $$SyncPositionsTableFilterComposer,
          $$SyncPositionsTableOrderingComposer,
          $$SyncPositionsTableAnnotationComposer,
          $$SyncPositionsTableCreateCompanionBuilder,
          $$SyncPositionsTableUpdateCompanionBuilder,
          (SyncPosition, BaseReferences<_$PhoneDatabase, $SyncPositionsTable, SyncPosition>),
          SyncPosition,
          PrefetchHooks Function()
        > {
  $$SyncPositionsTableTableManager(_$PhoneDatabase db, $SyncPositionsTable table)
    : super(
        TableManagerState(
          db: db,
          table: table,
          createFilteringComposer: () => $$SyncPositionsTableFilterComposer($db: db, $table: table),
          createOrderingComposer: () => $$SyncPositionsTableOrderingComposer($db: db, $table: table),
          createComputedFieldComposer: () => $$SyncPositionsTableAnnotationComposer($db: db, $table: table),
          updateCompanionCallback: ({
            Value<int> id = const Value.absent(),
            Value<int> cursor = const Value.absent(),
            Value<DateTime> syncedAt = const Value.absent(),
          }) => SyncPositionsCompanion(id: id, cursor: cursor, syncedAt: syncedAt),
          createCompanionCallback: ({
            Value<int> id = const Value.absent(),
            required int cursor,
            required DateTime syncedAt,
          }) => SyncPositionsCompanion.insert(id: id, cursor: cursor, syncedAt: syncedAt),
          withReferenceMapper: (p0) => p0
              .map(
                (e) => (
                  e.readTable<$SyncPositionsTable, SyncPosition>(table),
                  BaseReferences<_$PhoneDatabase, $SyncPositionsTable, SyncPosition>(db, table, e),
                ),
              )
              .toList(),
          prefetchHooksCallback: null,
        ),
      );
}

typedef $$SyncPositionsTableProcessedTableManager =
    ProcessedTableManager<
      _$PhoneDatabase,
      $SyncPositionsTable,
      SyncPosition,
      $$SyncPositionsTableFilterComposer,
      $$SyncPositionsTableOrderingComposer,
      $$SyncPositionsTableAnnotationComposer,
      $$SyncPositionsTableCreateCompanionBuilder,
      $$SyncPositionsTableUpdateCompanionBuilder,
      (SyncPosition, BaseReferences<_$PhoneDatabase, $SyncPositionsTable, SyncPosition>),
      SyncPosition,
      PrefetchHooks Function()
    >;

class $PhoneDatabaseManager {
  final _$PhoneDatabase _db;
  $PhoneDatabaseManager(this._db);
  $$RecordsTableTableManager get records => $$RecordsTableTableManager(_db, _db.records);
  $$OperationsTableTableManager get operations => $$OperationsTableTableManager(_db, _db.operations);
  $$SyncPositionsTableTableManager get syncPositions => $$SyncPositionsTableTableManager(_db, _db.syncPositions);
}
