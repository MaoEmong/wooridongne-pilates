# API 명세

아래 6개 요청을 구현했다. [예시 데이터](04-database.md)를 **2026년 12월 21일 14시**에 불러온 경우를 가정했다. 실제 수업일과 만료일은 실행 날짜에 따라 달라진다. 각 예시는 별도 안내가 없으면 초기 상태에서 시작한다.

| 기능 | 요청 방법 | 주소 | 성공 응답 |
| --- | --- | --- | --- |
| 내 이용권 조회 | GET | `/api/pass` | 200 이용권 |
| 수업 목록 조회 | GET | `/api/classes?date={date}` | 200 수업 목록 |
| 수업 예약 | POST | `/api/reservations` | 201 새 예약 번호 |
| 내 예약 조회 | GET | `/api/reservations` | 200 예약 목록 |
| 예약 취소 | DELETE | `/api/reservations/{reservationId}` | 204 본문 없음 |
| 출석 처리 | PUT | `/api/reservations/{reservationId}/attendance` | 200 최초 출석 기록 |

## 공통 기준

- 로그인할 때 입력한 회원 번호를 `X-Member-Id`에 담아 `GET /api/pass`로 이용권을 조회한다. 조회에 성공하면 같은 회원 번호를 앞의 다섯 요청에 사용한다. 등록되지 않은 번호는 로그인 화면에서 오류를 안내한다. 비밀번호 확인은 없다.
- 출석은 예약 번호로 서버에 직접 요청한다. 회원용 앱에 출석 화면은 없다.
- `classId`는 수업 번호, `reservationId`는 한 회원이 그 수업에 신청한 예약 번호다. 둘 다 양의 정수다.
- 날짜와 시각은 한국 시간으로 표시한다. 목록은 수업 시작 순으로 정렬하며 결과가 없으면 `200`과 빈 배열 `[]`을 돌려준다.
- 응답 본문은 JSON 형식이다. 각 요청에서 발생할 수 있는 오류는 아래 표에 모았다.

## 1. 내 이용권 조회

```http
GET /api/pass
X-Member-Id: HJ001
```

**200** · 남은 횟수와 만료일을 반환한다. 만료된 이용권도 조회할 수 있다. 예약 중인 2건은 아직 차감하지 않아 잔여 횟수는 7회다.

```json
{
  "remainingCount": 7,
  "expiresOn": "2027-01-20",
  "expired": false
}
```

## 2. 수업 목록 조회

`date`에 조회할 하루를 `YYYY-MM-DD` 형식으로 넣는다.

```http
GET /api/classes?date=2026-12-22
X-Member-Id: HJ001
```

**200** · `remainingSeats`는 정원에서 예약 건수를 뺀 값이다. `reserved`는 요청한 회원의 예약 여부다. 11시 수업은 마감이고 19시 수업은 이미 예약했다.

```json
[
  {
    "classId": 2,
    "startsAt": "2026-12-22T09:00:00+09:00",
    "instructor": "한서윤",
    "capacity": 6,
    "remainingSeats": 6,
    "reserved": false
  },
  {
    "classId": 3,
    "startsAt": "2026-12-22T11:00:00+09:00",
    "instructor": "이유진",
    "capacity": 2,
    "remainingSeats": 0,
    "reserved": false
  },
  {
    "classId": 4,
    "startsAt": "2026-12-22T15:00:00+09:00",
    "instructor": "김하늘",
    "capacity": 2,
    "remainingSeats": 1,
    "reserved": false
  },
  {
    "classId": 5,
    "startsAt": "2026-12-22T19:00:00+09:00",
    "instructor": "박지민",
    "capacity": 6,
    "remainingSeats": 5,
    "reserved": true
  }
]
```

## 3. 수업 예약

본문에 예약할 수업 번호를 넣는다. 서버는 같은 수업의 중복 예약 여부, 빈자리, [남은 횟수와 만료일](02-records.md#예약-가능-횟수)을 확인한다.

```http
POST /api/reservations
X-Member-Id: HJ001
Content-Type: application/json

{"classId": 2}
```

**201** · 처음 등록한 예약 5건에 이어 새로 생긴 예약 번호를 반환한다. 이 시점에 2번 수업의 빈자리는 6석에서 5석으로 줄고 이용권은 7회 그대로다.

```json
{"reservationId": 6, "classId": 2}
```

## 4. 내 예약 조회

```http
GET /api/reservations
X-Member-Id: HJ001
```

**200** · 해당 회원의 출석 전 예약을 반환한다. `cancelUntil`은 취소할 수 있는 마지막 시각이고 `cancellable`은 조회 시점에 취소할 수 있는지 표시한다.

```json
[
  {
    "reservationId": 1,
    "classId": 1,
    "startsAt": "2026-12-21T16:00:00+09:00",
    "instructor": "한서윤",
    "cancelUntil": "2026-12-21T13:00:00+09:00",
    "cancellable": false
  },
  {
    "reservationId": 5,
    "classId": 5,
    "startsAt": "2026-12-22T19:00:00+09:00",
    "instructor": "박지민",
    "cancelUntil": "2026-12-22T16:00:00+09:00",
    "cancellable": true
  }
]
```

## 5. 예약 취소

주소에 본인의 예약 번호를 넣는다. 요청 본문은 없다.

```http
DELETE /api/reservations/5
X-Member-Id: HJ001
```

**204** · 예약을 삭제하고 응답 본문을 비운다. 수업 자리는 한 자리 늘고 이용권 횟수는 바뀌지 않는다.

같은 예약을 다시 취소하면 이미 삭제되어 `404 RESERVATION_NOT_FOUND`를 반환한다. 빈자리는 처음 취소할 때만 늘어난다.

서버가 취소 요청을 받을 때 시간을 다시 확인한다. 19시 수업은 16시 정각까지 취소할 수 있고, 그 시각을 넘기면 거절한다. 예시의 1번 예약은 시작까지 2시간만 남아 취소할 수 없다.

```json
{"code": "CANCELLATION_CLOSED", "message": "수업 시작 3시간 전까지만 취소할 수 있습니다."}
```

## 6. 출석 처리

주소에 예약 번호를 넣는다. 회원 번호, 출석 시각, 요청 본문은 필요 없다.

```http
PUT /api/reservations/1/attendance
```

**200** · 1번 예약에 대한 첫 요청이 16시에 처리됐다면 아래 기록을 반환한다. 같은 요청을 다시 보내도 최초 출석 시각을 그대로 반환한다.

```json
{"reservationId": 1, "attendedAt": "2026-12-21T16:00:00+09:00"}
```

같은 예약에 요청이 동시에 도착해도 출석 시각을 처음 저장한 요청만 차감한다. 출석 기록과 차감은 함께 저장한다. 두 번 요청한 뒤 `GET /api/pass`로 `HJ001`을 조회하면 잔여 횟수는 6회다.

## 오류 응답

오류 본문에는 앱이 구분할 `code`와 회원에게 보여줄 `message`를 담는다. 아래 표의 상황별로 같은 형식을 쓴다.

| 상태 | 적용 요청 | code | message |
| --- | --- | --- | --- |
| 400 | 회원 번호가 필요한 요청 | `MEMBER_ID_REQUIRED` | 회원 번호를 입력해 주세요. |
| 400 | 수업 조회, 예약, 취소, 출석 | `INVALID_REQUEST` | 요청한 날짜 또는 번호를 확인해 주세요. |
| 404 | 회원 번호가 필요한 요청 | `MEMBER_NOT_FOUND` | 등록된 회원을 찾을 수 없습니다. |
| 404 | 이용권 조회, 예약, 출석 | `PASS_NOT_FOUND` | 이용권을 찾을 수 없습니다. |
| 404 | 예약 | `CLASS_NOT_FOUND` | 수업을 찾을 수 없습니다. |
| 404 | 취소, 출석 | `RESERVATION_NOT_FOUND` | 예약을 찾을 수 없습니다. |
| 409 | 예약 | `ALREADY_RESERVED` | 이미 예약한 수업입니다. |
| 409 | 예약 | `CLASS_FULL` | 남은 자리가 없습니다. |
| 409 | 예약 | `PASS_EXPIRED` | 이용권이 만료되었습니다. |
| 409 | 예약, 출석 | `CLASS_AFTER_EXPIRY` | 이용권 만료일 이후의 수업입니다. |
| 409 | 예약 | `NO_AVAILABLE_USES` | 추가로 예약할 수 있는 횟수가 없습니다. |
| 409 | 최초 출석 | `NO_AVAILABLE_USES` | 이용권에 남은 횟수가 없습니다. |
| 409 | 취소 | `CANCELLATION_CLOSED` | 수업 시작 3시간 전까지만 취소할 수 있습니다. |
| 409 | 취소 | `ALREADY_ATTENDED` | 이미 출석한 수업은 취소할 수 없습니다. |

다른 회원의 예약을 취소하려 하면 본인의 예약을 찾을 수 없으므로 `404`를 반환한다. 취소로 삭제된 예약의 출석 요청도 `404`다. 두 경우 모두 이용권 횟수는 그대로다.
