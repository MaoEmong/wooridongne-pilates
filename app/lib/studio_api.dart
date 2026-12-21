import 'dart:async';
import 'dart:convert';

import 'package:http/http.dart' as http;

import 'studio_date.dart';

typedef Json = Map<String, dynamic>;

class Pass {
  Pass(Json data)
    : remaining = data['remainingCount'] as int,
      expiresOn = DateTime.parse(data['expiresOn'] as String),
      expired = data['expired'] as bool;

  final int remaining;
  final DateTime expiresOn;
  final bool expired;

  // 출석 전 예약은 잔여 횟수에 포함되므로 새로 예약할 수 있는 횟수에서 뺀다.
  int availableUses(int pending) => (remaining - pending).clamp(0, remaining);

  String bookingLabel(int pending) {
    if (expired) return '이용권 만료';
    return '예약 가능 ${availableUses(pending)}회';
  }
}

class Lesson {
  Lesson(Json data)
    : id = data['classId'] as int,
      start = seoulTime(DateTime.parse(data['startsAt'] as String)),
      instructor = data['instructor'] as String,
      capacity = data['capacity'] as int,
      seats = data['remainingSeats'] as int,
      reserved = data['reserved'] as bool;

  final int id, capacity, seats;
  final String instructor;
  final DateTime start;
  final bool reserved;
}

class Booking {
  Booking(Json data)
    : id = data['reservationId'] as int,
      start = seoulTime(DateTime.parse(data['startsAt'] as String)),
      instructor = data['instructor'] as String,
      cancelUntil = seoulTime(DateTime.parse(data['cancelUntil'] as String)),
      cancellable = data['cancellable'] as bool;

  final int id;
  final String instructor;
  final DateTime start, cancelUntil;
  final bool cancellable;
}

class ApiError implements Exception {
  const ApiError(this.message);
  final String message;
}

String errorText(Object? error) =>
    error is ApiError ? error.message : '서버 응답을 확인할 수 없어요.';

// 회원용 화면에서 쓰는 다섯 요청에 같은 회원 번호를 보낸다.
class StudioApi {
  StudioApi(this.client, {required this.server, required this.memberId});

  final http.Client client;
  final String server, memberId;

  Future<Pass> pass() async => Pass(await _send('GET', '/pass') as Json);

  Future<List<Lesson>> lessons(DateTime date) async {
    final data = await _send('GET', '/classes?date=${dateKey(date)}') as List;
    return data.cast<Json>().map(Lesson.new).toList();
  }

  Future<List<Booking>> bookings() async {
    final data = await _send('GET', '/reservations') as List;
    return data.cast<Json>().map(Booking.new).toList();
  }

  Future<void> reserve(int classId) async {
    await _send('POST', '/reservations', {'classId': classId});
  }

  Future<void> cancel(int reservationId) async {
    await _send('DELETE', '/reservations/$reservationId');
  }

  Future<Object?> _send(String method, String path, [Json? body]) async {
    final request = http.Request(method, Uri.parse('$server/api$path'));
    request.headers['X-Member-Id'] = memberId;
    if (body != null) {
      request.headers['Content-Type'] = 'application/json';
      request.body = jsonEncode(body);
    }
    try {
      final response = await client
          .send(request)
          .then(http.Response.fromStream)
          .timeout(const Duration(seconds: 10));
      // 취소 성공 시 서버가 응답 본문을 보내지 않는다.
      if (response.statusCode == 204) return null;
      final data = jsonDecode(utf8.decode(response.bodyBytes));
      if (response.statusCode >= 400) {
        throw ApiError(data['message'] as String? ?? '요청을 처리할 수 없어요.');
      }
      return data;
    } on TimeoutException {
      throw const ApiError('응답이 늦어지고 있어요. 목록을 다시 확인해 주세요.');
    } on http.ClientException {
      throw const ApiError('서버에 연결할 수 없어요. 연결 상태를 확인해 주세요.');
    }
  }
}
