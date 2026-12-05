import 'dart:convert';

import 'package:path/path.dart' as p;
import 'package:sqflite/sqflite.dart';

class CachedData {
  const CachedData({required this.data, required this.updatedAt});

  final Object? data;
  final DateTime updatedAt;
}

class LocalDatabase {
  LocalDatabase._();

  static final LocalDatabase instance = LocalDatabase._();

  Future<Database>? _database;
  int _cacheRevision = 0;

  int get cacheRevision => _cacheRevision;

  Future<Database> get database => _database ??= _openDatabase().onError((
    Object error,
    StackTrace stackTrace,
  ) {
    _database = null;
    Error.throwWithStackTrace(error, stackTrace);
  });

  Future<Database> _openDatabase() async {
    final directory = await getDatabasesPath();

    final path = p.join(directory, 'tasklink_local.db');

    return openDatabase(
      path,
      version: 1,
      onCreate: (db, version) async {
        await db.execute('''
          CREATE TABLE academic_cache (
            user_uid TEXT NOT NULL,
            user_role TEXT NOT NULL,
            cache_key TEXT NOT NULL,
            payload TEXT NOT NULL,
            updated_at INTEGER NOT NULL,
            PRIMARY KEY (
              user_uid,
              user_role,
              cache_key
            )
          )
        ''');
      },
    );
  }

  Future<void> save({
    required String uid,
    required String role,
    required String key,
    required Object? data,
    int? expectedRevision,
  }) async {
    final db = await database;
    if (expectedRevision != null && expectedRevision != _cacheRevision) return;

    await db.insert('academic_cache', {
      'user_uid': uid,
      'user_role': role,
      'cache_key': key,
      'payload': jsonEncode(data),
      'updated_at': DateTime.now().millisecondsSinceEpoch,
    }, conflictAlgorithm: ConflictAlgorithm.replace);
  }

  Future<CachedData?> read({
    required String uid,
    required String role,
    required String key,
  }) async {
    final db = await database;

    final records = await db.query(
      'academic_cache',
      where: '''
        user_uid = ?
        AND user_role = ?
        AND cache_key = ?
      ''',
      whereArgs: [uid, role, key],
      limit: 1,
    );

    if (records.isEmpty) return null;

    final record = records.first;

    return CachedData(
      data: jsonDecode(record['payload'] as String),
      updatedAt: DateTime.fromMillisecondsSinceEpoch(
        record['updated_at'] as int,
      ),
    );
  }

  Future<void> clearUser(String uid) async {
    _cacheRevision++;
    final db = await database;

    await db.delete('academic_cache', where: 'user_uid = ?', whereArgs: [uid]);
  }

  Future<void> clearAll() async {
    _cacheRevision++;
    final db = await database;

    await db.delete('academic_cache');
  }
}
