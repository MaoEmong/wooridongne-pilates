# 우리동네 필라테스

회원 번호로 로그인한 뒤 **내 이용권**, **수업 목록**, **내 예약** 세 화면에서 10회권을 확인하고 수업을 예약하거나 취소합니다. 예약하면 추가로 예약할 수 있는 횟수가 줄고, 이용권은 출석할 때 1회 차감됩니다.

**[Windows 실행용 ZIP 다운로드 · v1.0.1](https://github.com/MaoEmong/wooridongne-pilates/releases/download/v1.0.1/wooridongne-pilates-windows-x64.zip)** · [예시 회원 7명](#예시-회원-7명) · [예약과 취소 확인](#예약과-취소-확인) · [출석 확인](#출석과-중복-차감-확인)

[Spring Boot 서버](backend/src/main) · [Flutter 앱](app/lib) · [데이터 표 설계](docs/04-database.md) · [API 명세와 오류 응답](docs/05-api.md) · [테스트 실행 결과](docs/06-test-results.md) · [AI 사용 내역](#ai-사용-내역) · [작업 시간](#작업-시간)

| 로그인 | 내 이용권 | 수업 목록 | 내 예약 |
| --- | --- | --- | --- |
| ![회원 번호 입력](docs/images/app-login.png) | ![잔여 7회, 예약 중 2건, 예약 가능 5회](docs/images/app-pass.png) | ![날짜별 수업과 남은 자리](docs/images/app-schedule.png) | ![수업별 취소 마감 시각](docs/images/app-bookings.png) |

## 1. Windows 실행 파일로 열기

Windows 64비트(x64)에서는 실행용 ZIP에 Java와 Flutter 웹 화면이 포함되어 있어 별도 설치가 필요 없습니다. GitHub의 **Code → Download ZIP**은 아래 2번에서 사용하는 소스 코드입니다.

1. [Windows 실행용 ZIP](https://github.com/MaoEmong/wooridongne-pilates/releases/download/v1.0.1/wooridongne-pilates-windows-x64.zip)을 내려받아 압축을 모두 풉니다. [GitHub Releases](https://github.com/MaoEmong/wooridongne-pilates/releases/tag/v1.0.1)에서도 같은 파일을 받을 수 있습니다.
2. `우리동네 필라테스` 폴더에서 **우리동네 필라테스.exe**를 두 번 클릭합니다. `app`과 `runtime` 폴더를 실행 파일과 함께 두세요.
3. 서버가 준비되면 기본 브라우저가 열립니다. 회원 번호 `HJ001`을 입력하고 **로그인**을 누릅니다. 브라우저가 열리지 않으면 실행 창의 **브라우저 열기**를 누르거나 표시된 주소를 복사해 접속합니다.
4. 사용을 마치면 **실행 창의 종료 또는 X**를 누릅니다. 서버도 함께 종료되고 다음 실행 시 예시 데이터로 돌아갑니다. 브라우저 탭만 닫으면 서버는 계속 실행됩니다.

실행 파일은 이 PC에서만 접속할 수 있는 주소와 빈 포트를 자동으로 사용합니다. 출석을 직접 요청하려면 실행 창에 표시된 주소를 사용합니다.

<details>
<summary>Windows 실행용 ZIP을 직접 만드는 방법</summary>

Windows x64에서 JDK 21과 Flutter SDK를 준비합니다. `JAVA_HOME`을 JDK 21 폴더로 지정하고 `flutter` 명령을 사용할 수 있는지 확인합니다. 기존 실행 창이 열려 있다면 먼저 종료합니다. 저장소 최상위 폴더에서 PowerShell을 열고 실행합니다.

```powershell
cd backend
.\gradlew.bat windowsZip -Pweb
```

웹 화면과 서버를 빌드한 뒤 JDK의 `jpackage`로 Java 실행 환경을 포함합니다. 결과물은 `backend/build/distributions/wooridongne-pilates-windows-x64.zip`입니다.

</details>

## 2. 프로젝트를 내려받아 실행하기

[저장소](https://github.com/MaoEmong/wooridongne-pilates)에서 **Code → Download ZIP**으로 내려받아 압축을 풀거나 다음 명령을 실행합니다.

```shell
git clone https://github.com/MaoEmong/wooridongne-pilates.git
cd wooridongne-pilates
```

JDK 21과 Flutter SDK를 설치하고 터미널에서 `java -version`과 `flutter --version`이 동작하는지 확인합니다. Flutter 3.50.1, Dart 3.14.0, Spring Boot 3.5.16으로 검증했습니다. 처음 빌드할 때는 인터넷 연결이 필요합니다. 데이터베이스는 H2 메모리 방식을 사용해 설치할 필요가 없고, 서버를 재시작하면 [예시 데이터](backend/src/main/resources/data.sql)로 초기화됩니다.

### 브라우저에서 실행

저장소 최상위 폴더에서 PowerShell을 열고 실행합니다. Android SDK와 에뮬레이터는 필요 없습니다.

```powershell
cd backend
.\gradlew.bat bootRun -Pweb
```

macOS와 Linux에서는 `backend` 폴더에서 `sh gradlew bootRun -Pweb`을 실행합니다. 서버 시작 메시지가 보이면 [http://localhost:8080](http://localhost:8080)을 엽니다. 터미널에서 **Ctrl+C**를 누르면 서버가 종료됩니다.

`-Pweb`을 붙이면 Flutter 웹 화면을 빌드해 Spring Boot가 화면과 API를 같은 주소에서 제공합니다. 화면 코드 변경 후에는 명령을 다시 실행합니다. 8080번 포트를 이미 사용 중이라면 아래처럼 포트를 바꾸고 [http://localhost:18080](http://localhost:18080)을 엽니다.

```powershell
.\gradlew.bat bootRun -Pweb --args="--server.port=18080"
```

<details>
<summary>웹 화면과 서버를 하나의 JAR 파일로 빌드하기</summary>

`backend` 폴더에서 실행합니다. JAR 파일에 화면과 글꼴, 화면을 그리는 데 필요한 파일이 함께 들어갑니다. 빌드가 끝나면 JDK 21이 있는 PC에서 두 번째 명령만으로 실행할 수 있습니다.

```powershell
.\gradlew.bat bootJar -Pweb
java -jar build/libs/wooridongne-pilates-0.0.1-SNAPSHOT.jar
```

macOS와 Linux에서는 첫 줄을 `sh gradlew bootJar -Pweb`으로 바꿉니다. 브라우저에서 [http://localhost:8080](http://localhost:8080)을 엽니다.

</details>

### 서버 실행

Android 앱으로 확인하거나 서버만 실행할 때 사용합니다. 위에서 웹 서버를 이미 실행했다면 이 단계를 건너뜁니다. 서버만 실행할 때는 JDK 21만 필요합니다.

```powershell
cd backend
.\gradlew.bat bootRun
```

macOS와 Linux에서는 `backend` 폴더에서 `sh gradlew bootRun`을 실행합니다. 서버는 8080번 포트를 사용합니다.

### Flutter 앱 실행

Android SDK 36과 Android 11 에뮬레이터에서 확인했습니다. 서버를 실행한 상태에서 Android 에뮬레이터를 켜고 저장소 최상위 폴더에 새 터미널을 엽니다.

```shell
cd app
flutter pub get
flutter run
```

기기가 여러 개면 Android 에뮬레이터를 선택합니다. 기본 서버 주소는 `http://10.0.2.2:8080`입니다. 주소를 변경할 때는 `flutter run --dart-define=API_BASE_URL=http://호스트:포트`를 사용합니다. 주소 끝에 `/api`를 붙이지 않습니다. iOS 빌드는 검증하지 않았습니다.

## 예시 회원 7명

비밀번호 없이 회원 번호만 입력하면 됩니다. **내 이용권** 오른쪽 위에서 로그아웃하면 다른 회원으로 바꿀 수 있습니다.

아래는 [서버를 처음 켰을 때의 상태](backend/src/main/resources/data.sql)입니다. 날짜는 서버를 시작한 날의 한국 시간 기준입니다. `HJ004`를 제외한 회원의 이용권은 모두 30일 뒤에 만료됩니다.

| 회원 번호 | 잔여 횟수 | 예약 중 | 추가 예약 가능 | 확인할 내용 |
| --- | ---: | ---: | ---: | --- |
| `HJ001` | 7회 | 2건 | 5회 | 서버 시작 2시간 뒤 수업은 취소 기한이 지났고, 내일 19시 수업은 취소할 수 있습니다. |
| `HJ002` | 1회 | 0건 | 1회 | 마지막 1회를 예약하면 다른 수업에 ‘예약 불가’가 표시됩니다. 취소하면 다시 예약할 수 있습니다. |
| `HJ003` | 0회 | 0건 | 0회 | 이용권을 모두 써서 빈자리가 있어도 예약할 수 없습니다. |
| `HJ004` | 3회 | 0건 | 만료 | 어제 만료된 이용권입니다. 3회가 남아 있어도 ‘이용권 만료’가 표시됩니다. |
| `HJ005` | 10회 | 1건 | 9회 | 내일 11시 수업을 예약했습니다. 이 회원에게는 ‘예약됨’, 예약하지 않은 회원에게는 ‘마감’으로 표시됩니다. |
| `HJ006` | 10회 | 1건 | 9회 | `HJ005`와 함께 내일 11시 수업의 정원 2명을 채웠습니다. 예약을 취소하면 한 자리가 생깁니다. |
| `HJ007` | 10회 | 1건 | 9회 | 내일 15시 수업을 예약했습니다. 정원 2명 중 한 자리가 남아 있어 다른 회원으로 마지막 자리를 예약해 볼 수 있습니다. |

회원끼리 수업의 빈자리를 공유합니다. 로그인할 회원을 바꿔도 예약과 취소가 유지되며, 서버를 다시 시작하면 위 상태로 돌아갑니다.

## 예약과 취소 확인

서버를 시작한 날부터 **다음 주 일요일까지** 매일 9시, 11시, 15시, 19시 수업이 있습니다. 날짜는 한국 시간 기준으로 정해집니다. 수업 목록에서 달력 오른쪽의 **›** 버튼을 누르면 다음 주로 이동합니다. 예를 들어 2026년 12월 23일에 실행하면 2027년 1월 3일까지 예약해 볼 수 있습니다.

1. `HJ001`로 로그인합니다. 초기 상태는 잔여 7회, 예약 중 2건, 예약 가능 5회입니다.
2. **수업 목록**에서 서버를 시작한 날의 다음 날을 선택합니다. 오전 9시 수업을 예약하면 예약 가능 횟수가 4회로 줄어듭니다.
3. **내 예약**에서 같은 수업을 취소하면 예약 가능 횟수가 다시 5회가 됩니다. 아직 출석하지 않아 이용권은 7회 그대로입니다.

## 출석과 중복 차감 확인

회원용 앱에는 출석 버튼이 없습니다. 서버를 새로 시작한 뒤 `HJ001`의 1번 예약에 같은 출석 요청을 두 번 보내고 이용권을 조회합니다.

Windows 실행 파일을 사용한다면 아래 명령의 `http://localhost:8080`을 실행 창에 표시된 주소로 바꿉니다. 주소 끝의 `/`는 제외합니다. macOS와 Linux에서는 `curl.exe`를 `curl`로 바꿉니다.

```powershell
curl.exe -X PUT http://localhost:8080/api/reservations/1/attendance
curl.exe -X PUT http://localhost:8080/api/reservations/1/attendance
curl.exe -H "X-Member-Id: HJ001" http://localhost:8080/api/pass
```

두 응답의 출석 시각이 같고, 마지막 조회에서 `remainingCount`가 7에서 6으로 한 번만 줄어듭니다.

### 중복 차감을 막은 방법

1. [출석 처리 코드](backend/src/main/java/com/wooridongne/pilates/reservation/ReservationService.java)에서 예약 한 건을 잠급니다. 같은 예약에 대한 두 번째 요청은 첫 번째 요청이 끝날 때까지 기다립니다.
2. 출석 시각이 비어 있으면 이용권을 잠그고 1회를 차감합니다. 차감과 출석 시각을 함께 저장해 한쪽이 실패하면 둘 다 되돌립니다.
3. 이미 출석 시각이 있으면 처음 기록한 시각을 그대로 반환합니다. 마지막 1회를 사용한 뒤 재요청해도 같은 결과를 받습니다.

## 처리 기준

- **로그인과 이용권**은 회원 번호만으로 확인합니다. 7명 모두 이미 10회권을 구입한 것으로 가정했습니다. 로그인할 때 입력한 번호로 이용권을 조회하고, 이후에도 같은 번호로 본인의 예약을 구분합니다.
- **예약 가능 횟수**는 잔여 횟수에서 출석 전 예약 건수를 뺀 값입니다. 마지막 1회로 여러 수업을 예약하거나 여러 회원이 마지막 한 자리를 차지하지 않도록 서버는 이용권과 수업을 차례로 잠근 뒤 다시 확인합니다.
- **정원과 중복 예약**은 서버에서 확인합니다. 정원이 찼거나 이미 예약한 수업에는 예약 버튼을 표시하지 않습니다. 취소하면 자리가 돌아오고 출석한 자리는 계속 사용 중으로 계산합니다.
- **만료 후 남은 예약**은 자동으로 취소하지 않습니다. 한국 시간으로 만료일 당일까지 시작하는 수업만 예약할 수 있습니다. 만료 후에는 잔여 횟수가 남아도 새 예약을 받지 않습니다. 이미 예약한 수업은 출석 요청이 늦게 도착해도 수업 시작일에 이용권이 유효했다면 한 번만 차감합니다.
- **취소**는 서버가 요청을 받은 시각을 기준으로 수업 시작 3시간 전까지 허용합니다. 19시 수업은 16시 정각까지 취소할 수 있습니다.
- **예약과 출석 시각**에 별도 제한을 두지 않았습니다. 수업 시작 후에도 신규 예약이 가능하며, 시연할 때는 수업 시작 전에도 출석을 요청할 수 있습니다.

## 테스트

서버는 `backend` 폴더에서 `.\gradlew.bat test` 또는 `sh gradlew test`를 실행합니다. 앱은 `app` 폴더에서 `flutter analyze`와 `flutter test`를 실행합니다.

2026년 12월 21일에 **서버 92건과 앱 14건이 모두 통과**했습니다. [실행 기록과 재현 방법](docs/06-test-results.md)에 측정값과 Chrome에서 실제 서버에 연결해 확인한 결과를 남겼습니다.

| 검증 항목 | 확인 결과 |
| --- | --- |
| [중복 출석](backend/src/test/java/com/wooridongne/pilates/reservation/AttendanceApiTest.java) | 5분 뒤 재요청 시 7회 → 6회 → 6회, 동시 요청 두 건도 7회 → 6회로 한 번만 차감됐습니다. |
| [취소 기한](backend/src/test/java/com/wooridongne/pilates/reservation/ReservationCancellationApiTest.java) | 19시 수업은 16시 정각에 취소됐고, 16시 1초에는 거절되어 예약이 유지됐습니다. |
| [앱 예약 버튼](app/test/studio_test.dart) | 횟수 소진, 이용권 만료, 만료일 이후 수업은 예약할 수 없고 마지막 예약을 취소하면 다시 예약할 수 있습니다. |

## 제안

- 수업 시작 시점에 신규 예약을 마감하면 진행 중인 수업에 예약하는 일을 막을 수 있습니다.
- 수업이 끝나도 미출석 예약이 남으면 그만큼 추가 예약 가능 횟수가 줄어듭니다. 결석 시 차감 여부와 예약 종료 기준을 정하면 다음 예약에 쓸 수 있는 횟수를 정확히 안내할 수 있습니다.
- 현재는 예약 번호만으로 출석을 처리합니다. 실제 운영 시에는 스튜디오 직원 등 권한을 가진 사람만 출석을 처리하도록 제한하면 임의 차감을 막을 수 있습니다.

## AI 사용 내역

| 구분 | 내용 |
| --- | --- |
| 직접 결정 | 구현 범위, H2 사용, 예약 가능 횟수와 만료일 기준, 회원 번호 형식, 스카이 블루 디자인 |
| 직접 검토 | 앱을 실행해 회원 번호 입력 화면이 빠진 것을 확인했습니다. 잔여 횟수와 예약 가능 횟수를 구분하고, 예약할 수 없으면 사유를 표시하도록 요청했습니다. Windows 실행 파일을 직접 확인한 뒤 다음 주까지 예약을 시험할 수 있도록 수업 기간을 늘리기로 했습니다. |
| AI가 작성·수정 | Codex가 Spring Boot 서버, Flutter 앱, 웹 빌드와 서버 연결, Windows 실행 프로그램, 데이터 표와 예시 데이터, 자동 테스트, 실행 문서를 작성하고 검토 의견을 반영했습니다. 화면 시안 제작에는 Hallmark를 활용했습니다. |
| 직접 작성·수정한 코드 | 없음 |

### 픽셀 오피스를 사용하지 않은 이유

제가 개발한 픽셀 오피스는 여러 AI에 작업을 나눠 개발을 자동화하는 도구입니다. 이번 과제는 규모가 작고 면접에서 직접 코드를 설명하고 수정해야 하므로, 평소 사용하는 Codex로 기능을 하나씩 구현하며 검토하는 방식을 선택했습니다.

## 작업 시간

12월 18일에 과제 범위와 화면 시안을 검토하고, 12월 21일에 구현과 테스트를 진행했습니다. [개발 기록](docs/02-records.md#개발-기록)을 기준으로 **약 1시간 30분**이 걸렸습니다. 서버와 앱 구현에 약 1시간, 웹·Windows 실행 환경 준비와 추가 검증에 약 30분을 썼습니다. 사전 기획과 시안 제작, 코드 설명 시간은 합산에서 제외했습니다.
