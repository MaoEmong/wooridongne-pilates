import 'dart:convert';

import 'package:flutter/foundation.dart';
import 'package:material_ui/material_ui.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

import 'package:pilates/main.dart';
import 'package:pilates/studio_api.dart';
import 'package:pilates/studio_date.dart';

http.Response reply(Object body, [int status = 200]) =>
    http.Response.bytes(utf8.encode(jsonEncode(body)), status);

StudioApi testApi(MockClientHandler handler) =>
    StudioApi(MockClient(handler), server: 'http://test', memberId: 'HJ001');

const pass = {'remainingCount': 7, 'expiresOn': '2027-01-20', 'expired': false};

Map<String, Object> lesson(int id, {bool reserved = false, int seats = 1}) => {
  'classId': id,
  'startsAt': '2026-12-22T09:00:00+09:00',
  'instructor': '한서윤',
  'capacity': 6,
  'reserved': reserved,
  'remainingSeats': seats,
};

Map<String, Object> booking(int id, {bool cancellable = true}) => {
  'reservationId': id,
  'classId': 2,
  'startsAt': '2026-12-22T09:00:00+09:00',
  'instructor': '한서윤',
  'cancelUntil': '2026-12-22T06:00:00+09:00',
  'cancellable': cancellable,
};

Future<void> openApp(
  WidgetTester tester,
  StudioApi api, {
  bool login = true,
}) async {
  tester.view.physicalSize = const Size(360, 740);
  tester.view.devicePixelRatio = 1;
  addTearDown(tester.view.resetPhysicalSize);
  addTearDown(tester.view.resetDevicePixelRatio);
  await tester.pumpWidget(PilatesApp(client: api.client, server: api.server));
  await tester.pumpAndSettle();
  if (login) await signIn(tester, api.memberId);
}

Future<void> signIn(WidgetTester tester, String id) async {
  await tester.enterText(find.byType(TextField), id);
  await tap(tester, '로그인');
}

Future<void> tap(WidgetTester tester, String label) async {
  final target = find.text(label).last;
  await tester.ensureVisible(target);
  await tester.tap(target);
  await tester.pumpAndSettle();
}

void main() {
  test('웹은 브라우저의 서버 주소를 쓰고 Android 에뮬레이터는 개발 PC에 연결한다', () {
    if (kIsWeb) {
      expect(apiBaseUrl(), Uri.base.origin);
      return;
    }
    addTearDown(() => debugDefaultTargetPlatformOverride = null);
    debugDefaultTargetPlatformOverride = TargetPlatform.android;
    expect(apiBaseUrl(), 'http://10.0.2.2:8080');
    debugDefaultTargetPlatformOverride = TargetPlatform.iOS;
    expect(apiBaseUrl(), 'http://127.0.0.1:8080');
  });

  testWidgets('회원 번호를 입력하기 전에는 서버에 요청하지 않고 미등록 회원은 거절한다', (tester) async {
    int calls = 0;
    await openApp(
      tester,
      testApi((r) async {
        calls++;
        return reply({
          'code': 'MEMBER_NOT_FOUND',
          'message': '등록된 회원을 찾을 수 없습니다.',
        }, 404);
      }),
      login: false,
    );
    expect(find.text('내 이용권'), findsNothing);
    await signIn(tester, '   ');
    expect(calls, 0);
    expect(find.text('회원 번호를 입력해 주세요.'), findsOneWidget);
    await signIn(tester, 'HJ999');
    expect(calls, 1);
    expect(find.text('등록된 회원을 찾을 수 없습니다.'), findsOneWidget);
    expect(find.text('내 이용권'), findsNothing);
  });

  testWidgets('로그아웃 후 다른 번호로 로그인하면 이용권과 예약이 회원별로 바뀐다', (tester) async {
    final api = testApi((r) async {
      final id = r.headers['X-Member-Id'];
      if (r.url.path == '/api/pass') {
        return reply({...pass, 'remainingCount': id == 'HJ001' ? 7 : 1});
      }
      return reply(id == 'HJ001' ? [booking(1), booking(2)] : []);
    });
    await openApp(tester, api);
    expect(find.text('예약 가능 5회'), findsOneWidget);
    await tap(tester, '로그아웃');
    expect(
      tester.widget<TextField>(find.byType(TextField)).controller!.text,
      isEmpty,
    );
    await signIn(tester, '  hj002 ');
    expect(find.text('HJ002'), findsOneWidget);
    expect(find.text('예약 중 0건'), findsOneWidget);
    expect(find.text('예약 가능 1회'), findsOneWidget);
    expect(find.text('7'), findsNothing);
    await tap(tester, '내 예약');
    expect(find.text('예약한 수업이 없어요.'), findsOneWidget);
  });

  test('한국 시간으로 다음 날인 수업과 전날 취소 마감 시각을 구분한다', () {
    final start = seoulTime(DateTime.parse('2026-12-31T16:00:00Z'));
    expect(dateKey(start), '2027-01-01');
    expect(hourMinute(start), '01:00');
    expect(
      cutoffText(start, start.subtract(const Duration(hours: 3))),
      '12월 31일 22:00',
    );
  });

  test('회원 번호, 조회 날짜, 수업 번호와 예약 번호를 구분해서 전송한다', () async {
    final requests = <http.Request>[];
    final api = testApi((r) async {
      requests.add(r);
      if (r.method == 'DELETE') return http.Response('', 204);
      if (r.method == 'POST') {
        return reply({'reservationId': 6, 'classId': 2}, 201);
      }
      return reply(r.url.path == '/api/pass' ? pass : []);
    });
    await api.pass();
    await api.lessons(DateTime.utc(2026, 12, 22));
    await api.reserve(2);
    await api.bookings();
    await api.cancel(6);
    expect(requests.map((r) => '${r.method} ${r.url.path}'), [
      'GET /api/pass',
      'GET /api/classes',
      'POST /api/reservations',
      'GET /api/reservations',
      'DELETE /api/reservations/6',
    ]);
    expect(requests.every((r) => r.headers['X-Member-Id'] == 'HJ001'), isTrue);
    expect(requests[1].url.queryParameters['date'], '2026-12-22');
    expect(jsonDecode(requests[2].body), {'classId': 2});
  });

  testWidgets('이용권, 예약 확인, 내 예약 취소 후 수업 목록의 빈자리까지 갱신한다', (tester) async {
    var booked = false;
    final api = testApi((r) async {
      if (r.url.path == '/api/pass') return reply(pass);
      if (r.url.path == '/api/classes') {
        return reply([lesson(2, reserved: booked, seats: booked ? 0 : 1)]);
      }
      if (r.method == 'POST') {
        booked = true;
        return reply({'reservationId': 6, 'classId': 2}, 201);
      }
      if (r.method == 'DELETE') {
        booked = false;
        return http.Response('', 204);
      }
      return reply(booked ? [booking(6)] : []);
    });
    await openApp(tester, api);
    expect(find.text('7'), findsOneWidget);
    expect(find.text('예약 가능 7회'), findsOneWidget);
    expect(find.text('2027년 1월 20일'), findsOneWidget);
    await tap(tester, '수업 목록 보기');
    expect(find.text('1자리 남음'), findsOneWidget);
    await tap(tester, '예약');
    expect(booked, isFalse);
    await tap(tester, '예약하기');
    expect(find.text('예약됨'), findsOneWidget);
    expect(find.text('예약 가능 6회'), findsOneWidget);
    await tester.pump(const Duration(seconds: 3));
    await tester.pumpAndSettle();
    await tap(tester, '내 예약');
    expect(find.text('06:00까지 취소 가능'), findsOneWidget);
    await tap(tester, '예약 취소');
    await tap(tester, '예약 취소하기');
    expect(find.text('예약한 수업이 없어요.'), findsOneWidget);
    expect(find.text('예약 가능 7회'), findsOneWidget);
    await tap(tester, '수업 목록');
    expect(find.text('1자리 남음'), findsOneWidget);
  });

  for (final expired in [false, true]) {
    final reason = expired ? '이용권 만료' : '예약 불가';
    testWidgets('$reason 상태에서는 빈자리가 있어도 예약을 요청할 수 없다', (tester) async {
      var posts = 0;
      await openApp(
        tester,
        testApi((r) async {
          if (r.method == 'POST') posts++;
          if (r.url.path == '/api/pass') {
            return reply({
              ...pass,
              'remainingCount': expired ? 3 : 0,
              'expired': expired,
            });
          }
          if (r.url.path == '/api/classes') return reply([lesson(2)]);
          return reply([]);
        }),
      );
      await tap(tester, '수업 목록');
      expect(find.text('1자리 남음'), findsOneWidget);
      expect(find.byKey(const ValueKey('reserve-2')), findsNothing);
      // 만료 안내는 상단에도 있으므로 수업 행의 문구를 누른다.
      await tap(tester, reason);
      expect(find.text('예약하기'), findsNothing);
      expect(posts, 0);
    });
  }

  testWidgets('한국 시간으로 만료일 마지막 수업은 예약할 수 있고 다음 날부터는 불가하다', (tester) async {
    final expiry = today();
    await openApp(
      tester,
      testApi((r) async {
        if (r.url.path == '/api/pass') {
          return reply({...pass, 'expiresOn': dateKey(expiry)});
        }
        if (r.url.path == '/api/classes') {
          final date = r.url.queryParameters['date'];
          final time = date == dateKey(expiry) ? '23:59:59' : '00:00:00';
          return reply([
            {...lesson(2), 'startsAt': '${date}T$time+09:00'},
          ]);
        }
        return reply([]);
      }),
    );
    await tap(tester, '수업 목록');
    expect(find.byKey(const ValueKey('reserve-2')), findsOneWidget);
    final next = expiry.add(const Duration(days: 1));
    if (next.weekday == DateTime.monday) {
      await tester.tap(find.byTooltip('다음 주'));
      await tester.pumpAndSettle();
    }
    await tap(tester, '${next.day}');
    expect(find.text('만료일 이후'), findsOneWidget);
    expect(find.byKey(const ValueKey('reserve-2')), findsNothing);
  });

  testWidgets('마지막 1회를 예약하면 다른 수업은 막히고 취소하면 다시 예약할 수 있다', (tester) async {
    var booked = false;
    final requests = <String>[];
    await openApp(
      tester,
      testApi((r) async {
        if (r.url.path == '/api/pass') {
          return reply({...pass, 'remainingCount': 1});
        }
        if (r.url.path == '/api/classes') {
          return reply([lesson(2, reserved: booked), lesson(4)]);
        }
        if (r.method == 'POST') {
          requests.add('예약 ${jsonDecode(r.body)['classId']}');
          booked = true;
          return reply({'reservationId': 6, 'classId': 2}, 201);
        }
        if (r.method == 'DELETE') {
          requests.add('취소 ${r.url.pathSegments.last}');
          booked = false;
          return http.Response('', 204);
        }
        return reply(booked ? [booking(6)] : []);
      }),
    );
    await tap(tester, '수업 목록');
    final other = find.byKey(const ValueKey('reserve-4'));
    expect(other, findsOneWidget);
    await tester.tap(find.byKey(const ValueKey('reserve-2')));
    await tester.pumpAndSettle();
    await tap(tester, '예약하기');
    expect(find.text('예약 가능 0회'), findsOneWidget);
    expect(find.text('예약됨'), findsOneWidget);
    expect(other, findsNothing);
    await tap(tester, '예약 불가');
    expect(find.text('예약하기'), findsNothing);
    await tap(tester, '내 예약');
    await tap(tester, '예약 취소');
    await tap(tester, '예약 취소하기');
    await tap(tester, '수업 목록');
    expect(find.text('예약 가능 1회'), findsOneWidget);
    await tester.tap(other);
    await tester.pumpAndSettle();
    expect(find.text('예약하기'), findsOneWidget);
    expect(requests, ['예약 2', '취소 6']);
  });

  testWidgets('마감, 예약됨, 취소 불가 상태는 동작 버튼을 제공하지 않는다', (tester) async {
    await openApp(
      tester,
      testApi((r) async {
        if (r.url.path == '/api/pass') return reply(pass);
        if (r.url.path == '/api/classes') {
          return reply([
            lesson(3, seats: 0),
            lesson(5, seats: 0, reserved: true),
          ]);
        }
        return reply([booking(1, cancellable: false)]);
      }),
    );
    await tap(tester, '수업 목록');
    expect(find.text('마감'), findsOneWidget);
    expect(find.text('예약됨'), findsOneWidget);
    expect(find.text('예약'), findsNothing);
    await tap(tester, '내 예약');
    expect(find.text('취소 불가'), findsOneWidget);
    expect(find.text('예약 취소'), findsNothing);
  });

  testWidgets('주간 달력 이동과 월간 달력 선택에 맞춰 수업을 다시 조회한다', (tester) async {
    String? date;
    await openApp(
      tester,
      testApi((r) async {
        if (r.url.path == '/api/pass') return reply(pass);
        if (r.url.path == '/api/classes') date = r.url.queryParameters['date'];
        return reply([]);
      }),
    );
    await tap(tester, '수업 목록');
    expect(date, dateKey(today()));
    expect(find.text('이날은 수업이 없어요.'), findsOneWidget);
    await tester.tap(find.byTooltip('다음 주'));
    await tester.pumpAndSettle();
    final next = today().add(const Duration(days: 7));
    expect(date, dateKey(next));
    await tap(tester, '${next.year}년 ${next.month}월');
    await tap(tester, '15');
    expect(date, dateKey(DateTime.utc(next.year, next.month, 15)));
    await tap(tester, '오늘');
    expect(date, dateKey(today()));
  });

  testWidgets('취소 요청이 마감 후 거절되면 서버의 안내를 보여주고 목록을 다시 읽는다', (tester) async {
    var closed = false;
    const message = '수업 시작 3시간 전까지만 취소할 수 있습니다.';
    await openApp(
      tester,
      testApi((r) async {
        if (r.url.path == '/api/pass') return reply(pass);
        if (r.method == 'DELETE') {
          closed = true;
          return reply({
            'message': message,
            'code': 'CANCELLATION_CLOSED',
          }, 409);
        }
        return reply([booking(6, cancellable: !closed)]);
      }),
    );
    await tap(tester, '내 예약');
    await tap(tester, '예약 취소');
    await tap(tester, '예약 취소하기');
    expect(find.text(message), findsOneWidget);
    expect(find.text('취소 불가'), findsOneWidget);
  });

  testWidgets('연결 실패 후 다시 시도하면 만료된 이용권도 남은 횟수와 함께 표시한다', (tester) async {
    int calls = 0;
    await openApp(
      tester,
      testApi((r) async {
        if (calls++ == 0) throw http.ClientException('offline');
        if (r.url.path == '/api/reservations') return reply([]);
        return reply({...pass, 'expired': true});
      }),
    );
    expect(find.text('서버에 연결할 수 없어요. 연결 상태를 확인해 주세요.'), findsOneWidget);
    await tap(tester, '로그인');
    expect(find.text('만료된 이용권이에요.'), findsOneWidget);
    expect(find.text('7'), findsOneWidget);
  });
}
