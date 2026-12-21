# 테스트 실행 결과

2026년 12월 21일에 **서버 92건과 앱 14건이 모두 통과**했다. 앱 테스트는 Chrome에서도 같은 14건을 실행했다. 아래 두 표의 출석 시각과 취소 요청 시각은 각 상황을 재현하기 위해 테스트 안에서 설정한 시간이다.

| 구분 | 결과 | 실행 기록 |
| --- | --- | --- |
| Spring Boot · H2 | 92건 통과, 실패·오류·건너뜀 0건 | [전체 테스트 이름, 실행 시간, 출석·취소 출력](test-results/backend.xml) |
| Flutter | 14건 통과, 코드 검사 이상 없음, Android 앱 빌드 성공 | [앱 검사와 테스트 실행 기록](test-results/app.txt) |
| 웹 | Chrome에서 14건 통과, 웹 화면을 포함한 Spring Boot 빌드 성공 | [웹 테스트와 빌드 기록](test-results/web.txt) |
| Windows x64 | ZIP 압축 해제, 내장 Java 사용, 브라우저 자동 실행, 예약 및 서버 종료 확인 | [실행 기록](test-results/windows.txt) |

## 1. 같은 예약에 두 번 출석해도 한 번만 차감

각 테스트는 회원 `HJ001`의 이용권이 7회 남고 1번 예약에 아직 출석하지 않은 상태에서 시작했다.

| 요청 방법 | 남은 횟수 | 확인 결과 |
| --- | --- | --- |
| 첫 요청에서 5분 후 재요청 | 7회 → 6회 → 6회 | 두 응답 모두 최초 출석 시각 22:50:04를 반환했다. |
| 같은 예약에 두 요청을 동시에 전송 | 7회 → 6회 | 두 응답이 같고 저장된 출석 시각도 두 응답과 일치했다. |

[출석 테스트 코드](../backend/src/test/java/com/wooridongne/pilates/reservation/AttendanceApiTest.java)에서 요청을 보낸 뒤 실제 저장된 잔여 횟수와 출석 시각을 확인했다. [서버 실행 기록](test-results/backend.xml)에서 `ATTEND`를 검색하면 두 경우의 측정값을 볼 수 있다.

## 2. 수업 시작까지 3시간 미만이면 취소 거절

회원 `HJ001`의 19시 수업(5번 예약)을 기준으로 확인했다. 매번 예약이 있는 같은 상태에서 시작해 요청 시각만 바꿨다. 과제의 ‘3시간 전까지’를 마감 시각인 16시 정각까지 포함하는 것으로 해석했다.

| 취소 요청 | 서버 응답 | 5번 예약 | 수업 빈자리 |
| --- | --- | --- | ---: |
| 15:59:59 | 204 취소 성공 | 삭제 | 6석 |
| 16:00:00 | 204 취소 성공 | 삭제 | 6석 |
| 16:00:01 | 409 취소 거절 | 유지 | 5석 |
| 16:01:00 | 409 취소 거절 | 유지 | 5석 |
| 18:59:59 | 409 취소 거절 | 유지 | 5석 |

[예약 취소 테스트 코드](../backend/src/test/java/com/wooridongne/pilates/reservation/ReservationCancellationApiTest.java)에서 거절 사유가 `CANCELLATION_CLOSED`인지 확인했다. 다섯 경우 모두 이용권은 7회였다. [서버 실행 기록](test-results/backend.xml)의 `CANCEL` 줄에서 `reservationRows=1`은 해당 예약이 남았다는 뜻이다.

## 수업 일정 확인

[수업 목록 테스트](../backend/src/test/java/com/wooridongne/pilates/schedule/ClassApiTest.java)에서 모레부터 다음 주 일요일까지 하루 네 수업이 시간순으로 나오고 그다음 월요일은 비어 있는지 확인했다. 별도로 H2에서 시작일을 2026년 12월 21일부터 27일까지 하루씩 바꿔 7일 모두 확인했다. 각 날짜에 07:00:30, 17:01:00, 23:58:00에 시작해도 2027년 1월 3일까지 매일 수업이 있었고 같은 날 같은 분에 수업이 겹치지 않았다.

## 앱에서 확인한 내용

[앱 테스트](../app/test/studio_test.dart)에서는 빈 번호와 등록되지 않은 번호로 로그인할 수 없는지, 로그아웃 후 다른 회원의 이용권과 예약이 표시되는지 확인했다. 앱 테스트에서는 서버 응답을 미리 준비해 사용했다.

| 빈자리가 있는 수업에서 확인한 조건 | 결과 |
| --- | --- |
| 이용권 잔여 0회 | ‘예약 불가’를 표시하고 눌러도 예약 요청을 보내지 않았다. |
| 만료된 이용권에 3회 남음 | ‘이용권 만료’를 표시하고 눌러도 예약 요청을 보내지 않았다. |
| 만료일 전후 | 한국 시간 기준 만료일 23:59:59에 시작하는 수업은 예약 버튼이 보였고 다음 날 00:00:00 수업은 ‘만료일 이후’로 표시됐다. |
| 마지막 1회로 예약 후 취소 | 이미 예약한 수업은 ‘예약됨’, 다른 수업은 ‘예약 불가’로 바뀌었다. 취소 후 다른 수업의 예약 확인창을 다시 열 수 있었다. |

실제 서버와 연결한 Android 11 에뮬레이터에서도 `HJ002`로 로그인해 다음 날 오전 9시 수업을 예약하고 취소했다. 예약 가능 횟수는 **1회 → 0회 → 1회**, 수업 빈자리는 **6석 → 5석 → 6석**으로 변했다. 출석 전이라 이용권은 1회 그대로였다.

같은 환경에서 [HJ003의 잔여 0회 화면](images/app-no-uses.png)과 [HJ004의 이용권 만료 화면](images/app-expired.png)을 확인했다. 빈자리가 있는 오전 9시 수업의 안내 문구를 눌러도 예약 확인창이 열리지 않았고, 서버에서 조회한 두 회원의 예약은 각각 0건이었다.

## Chrome에서 Spring Boot에 연결해 확인한 내용

실제 서버 두 개를 서로 다른 포트에서 실행해 각각 초기 데이터로 확인했다. 브라우저가 외부 서버로 보내는 요청을 차단한 상태에서도 화면과 한글 글꼴이 정상적으로 표시됐다.

| 실행 방법 | 확인한 내용 |
| --- | --- |
| 웹 화면이 포함된 JAR 파일 | `HJ002`로 로그인해 다음 날 오전 9시 수업을 예약하고 내 예약에서 취소했다. 예약 응답은 201, 취소 응답은 204였다. 예약 가능 횟수는 1회 → 0회 → 1회, 빈자리는 6석 → 5석 → 6석으로 바뀌었고 이용권은 1회 그대로였다. |
| 같은 JAR 파일에서 창 너비 변경 | 가로 1,100픽셀에서는 가운데에 430픽셀 너비로 표시됐다. 로그아웃한 뒤 창 너비를 360픽셀로 줄이고 `HJ003`으로 로그인하자 빈자리가 있는 수업에 ‘예약 불가’가 표시됐다. |
| 소스에서 `bootRun -Pweb` 실행 | `HJ001`로 로그인한 뒤 1번 예약의 출석 요청 두 건을 서버에 동시에 보냈다. 두 응답 모두 15:57:43을 반환했다. 내 이용권 탭을 다시 열자 잔여 6회, 예약 중 1건, 예약 가능 5회가 표시됐다. |

[예약 직후](images/web-reserved.png) · [취소 후](images/web-restored.png) · [중복 출석 처리 후](images/web-attended.png)

## Windows 실행 파일 확인

Windows x64에서 [실행용 ZIP](../README.md#1-windows-실행-파일로-열기)을 빌드하고 새 폴더에 풀어 검증했다. 이 PC에는 JDK가 설치되어 있어 테스트 프로세스의 Java 관련 환경 변수를 제거하고 실행 경로를 Windows 시스템 폴더로 한정했다. 실제로 불러온 Java 파일이 ZIP에 포함된 `runtime/bin/server/jvm.dll`인지도 확인했다.

| 확인 항목 | 결과 |
| --- | --- |
| 자동 실행 | 서버가 빈 포트에서 시작된 후 기본 브라우저인 Chrome이 화면 파일을 요청해 정상 응답을 받았다. |
| 다음 주 예약과 취소 | `HJ002`로 2027년 1월 3일 일요일 19시 수업을 예약하고 취소했다. 빈자리가 6석 → 5석 → 6석으로 바뀌었다. |
| 창 닫기 | X로 실행 창을 닫자 실행 프로그램과 서버가 모두 종료되고 해당 주소로 다시 접속할 수 없었다. |
| 재실행 | 한글과 공백이 있는 동일한 폴더에서 다시 실행하자 `HJ002`는 잔여 1회, 예약 0건으로 초기화됐다. |
| 종료 버튼 | 실행 창의 ‘종료’를 누른 뒤 실행 프로그램과 서버가 종료되고 포트가 해제됐다. |

ZIP을 만든 뒤 PowerShell에서 `backend` 폴더의 `.\src\test\windows\verify.ps1`을 실행하면 [자동 확인 코드](../backend/src/test/windows/verify.ps1)가 별도 폴더에 압축을 풀고 기본 브라우저를 연다. 다음 주 일요일의 마지막 수업을 예약하고 취소한 뒤 실행 창을 자동으로 닫고 서버 종료를 확인한다. 재실행과 ‘종료’ 버튼은 첫 배포 버전에서 별도로 확인했다.

## 다시 실행하는 방법

저장소 최상위 폴더에서 다음 명령을 실행한다. 서버 테스트는 별도의 H2 메모리 데이터베이스를 사용한다.

```powershell
cd backend
.\gradlew.bat --console=plain test --rerun-tasks
cd ../app
flutter pub get
flutter analyze
flutter test -r expanded
```

macOS와 Linux에서는 두 번째 줄을 `sh gradlew --console=plain test --rerun-tasks`로 바꾼다.

### Chrome에서 앱 테스트 실행

Windows에서 사용한 Flutter 3.50.1의 테스트 서버가 화면을 그리는 파일(CanvasKit)을 찾지 못해 첫 실행이 시간 초과됐다. 아래처럼 [웹 빌드](../README.md#브라우저에서-실행) 후 테스트용 복사본에 해당 파일을 두고 다시 실행했다. 실제 앱을 브라우저로 열 때는 이 단계가 필요 없다.

```powershell
# app 폴더에서 실행
$copy = New-Item -ItemType Directory -Path (Join-Path $env:TEMP ([guid]::NewGuid().ToString()))
Copy-Item lib,test,assets,web,pubspec.yaml,pubspec.lock -Destination $copy.FullName -Recurse
Copy-Item build/web/canvaskit -Destination (Join-Path $copy.FullName 'test') -Recurse
Push-Location $copy.FullName
flutter pub get
flutter test --platform chrome -r expanded
Pop-Location
```

### 결과 파일

- 새 서버 결과는 `backend/build/reports/tests/test/index.html`에서 볼 수 있다. 해당 테스트 이름을 누르고 출력 탭에서 출석과 취소 기록을 확인한다.
- 여기 첨부한 서버 기록은 `backend/build/test-results/test/`의 XML 파일 7개를 하나로 합친 것이다. 컴퓨터 이름과 서버 시작 로그 등은 제외했다. 시각 뒤의 `Z`는 세계 표준시를 뜻한다.
- 앱 기록은 실행 명령과 출력을 담았다. 테스트 파일 경로는 앱 폴더 기준으로 줄였다. 다시 실행해도 이 문서에 첨부한 기록은 유지된다.
