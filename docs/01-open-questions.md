# 구현 전 확인할 내용

[과제 범위](00-overview.md)와 [결정 기록](02-records.md)을 기준으로 아래 항목을 정한다.

| 항목 | 확인할 내용 |
| --- | --- |
| 실행 환경 | Java 21과 Spring Boot 3.5.16으로 서버를 실행하고 Flutter 3.50.1과 Android 11 에뮬레이터로 앱을 검증했다. |
| 서버 연결 | [H2 데이터 표와 예시 데이터](04-database.md)를 서버 실행 시 불러오고 예시 회원 7명의 이용권을 조회했다. |
| API | [API 명세](05-api.md)의 요청 6개를 구현하고 검증했다. |

## 과제에서 요구한 테스트

[테스트 실행 결과](06-test-results.md)에 실제 측정값과 실행 기록을 남겼다.

- **중복 출석** — [출석 테스트](../backend/src/test/java/com/wooridongne/pilates/reservation/AttendanceApiTest.java)에서 같은 예약에 두 요청을 순서대로 보낼 때와 동시에 보낼 때 모두 7회에서 6회로 한 번만 줄고 최초 출석 시각이 유지되는 것을 확인했다.
- **취소 기한** — [예약 취소 테스트](../backend/src/test/java/com/wooridongne/pilates/reservation/ReservationCancellationApiTest.java)에서 19시 수업을 16시 정각에 취소할 수 있고 16시 1초와 16시 1분에는 거절되며 예약이 유지되는 것을 확인했다.
