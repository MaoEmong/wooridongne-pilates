# ZIP을 별도 폴더에 풀고 기본 브라우저가 열린 뒤 창을 닫아 서버 종료까지 확인한다.
$ErrorActionPreference = 'Stop'
$build = (Resolve-Path "$PSScriptRoot/../../../build").Path
$zip = Join-Path $build 'distributions/wooridongne-pilates-windows-x64.zip'
$check = Join-Path $build ("windows/test " + [guid]::NewGuid())
Add-Type -AssemblyName System.IO.Compression.FileSystem
[IO.Compression.ZipFile]::ExtractToDirectory($zip, $check)
$exe = Get-ChildItem -Path "$check/*/*.exe" | Select-Object -First 1

# 이 프로세스에서만 설치된 Java와 Flutter를 경로에서 제외한다.
$start = [Diagnostics.ProcessStartInfo]::new($exe.FullName)
$start.WorkingDirectory = $exe.DirectoryName
$start.UseShellExecute = $false
foreach ($key in 'JAVA_HOME','JRE_HOME','JDK_HOME','CLASSPATH','JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS','FLUTTER_ROOT') {
    $start.EnvironmentVariables.Remove($key)
}
$start.EnvironmentVariables['Path'] = "$env:SystemRoot\System32;$env:SystemRoot"
$start.EnvironmentVariables['SERVER_TOMCAT_BASEDIR'] = "$check/server"
$start.EnvironmentVariables['SERVER_TOMCAT_ACCESSLOG_ENABLED'] = 'true'
$start.EnvironmentVariables['SERVER_TOMCAT_ACCESSLOG_BUFFERED'] = 'false'
$launcher = [Diagnostics.Process]::Start($start)

try {
    # 직접 요청하기 전에 기본 브라우저가 웹 앱을 내려받았는지 확인한다.
    $deadline = (Get-Date).AddSeconds(60)
    do {
        Start-Sleep -Milliseconds 500
        $requests = Get-Content "$check/server/logs/*.log" -ErrorAction SilentlyContinue
        if ($launcher.HasExited -or (Get-Date) -gt $deadline) { throw 'Browser did not load the app' }
    } until ($requests -match 'GET /main\.dart\.js HTTP/.* 200 ')
    'PASS: default browser loaded main.dart.js'

    # jpackage는 실행 파일과 창을 담당하는 자식 프로세스를 함께 만든다.
    $window = Get-Process -Name $exe.BaseName | Where-Object {
        $_.Path -eq $exe.FullName -and $_.MainWindowHandle -ne 0
    } | Select-Object -First 1
    $jvm = $window.Modules | Where-Object ModuleName -eq 'jvm.dll'
    if ($jvm.FileName -ne "$($exe.DirectoryName)\runtime\bin\server\jvm.dll") { throw 'Unexpected JVM' }
    'PASS: bundled runtime/bin/server/jvm.dll'
    $listener = Get-NetTCPConnection -State Listen -OwningProcess $window.Id
    if ($listener.LocalAddress -ne '127.0.0.1') { throw 'Unexpected server address' }
    $port = $listener.LocalPort
    $url = "http://127.0.0.1:$port/api"
    $headers = @{'X-Member-Id'='HJ002'}
    $pass = Invoke-RestMethod "$url/pass" -Headers $headers
    $before = Invoke-RestMethod "$url/reservations" -Headers $headers
    if ($pass.remainingCount -ne 1 -or $before.Count -ne 0) { throw 'Unexpected initial data' }
    # 한국 날짜 기준으로 다음 주 일요일의 마지막 수업까지 예약하고 취소할 수 있어야 한다.
    $today = [DateTimeOffset]::UtcNow.ToOffset([TimeSpan]::FromHours(9)).Date
    $lastDay = $today.AddDays(7 + (7 - [int]$today.DayOfWeek) % 7).ToString('yyyy-MM-dd')
    $schedule = "$url/classes?date=$lastDay"
    $classes = Invoke-RestMethod $schedule -Headers $headers
    if ($classes.Count -ne 4 -or $classes[3].remainingSeats -ne 6) { throw 'Unexpected Sunday schedule' }
    $body = @{classId=$classes[3].classId} | ConvertTo-Json
    $new = Invoke-RestMethod "$url/reservations" -Method Post -Headers $headers -ContentType 'application/json' -Body $body
    $after = Invoke-RestMethod "$url/reservations" -Headers $headers
    if ($after.Count -ne 1 -or $after[0].reservationId -ne $new.reservationId) { throw 'Booking failed' }
    if ((Invoke-RestMethod $schedule -Headers $headers)[3].remainingSeats -ne 5) { throw 'Seat not taken' }
    $null = Invoke-RestMethod "$url/reservations/$($new.reservationId)" -Method Delete -Headers $headers
    if ((Invoke-RestMethod $schedule -Headers $headers)[3].remainingSeats -ne 6) { throw 'Seat not restored' }
    "PASS: HJ002 booked and cancelled on $lastDay at 19:00, seats 6 -> 5 -> 6"
} finally {
    # 같은 이름의 다른 실행 창은 건드리지 않는다.
    Get-Process -Name $exe.BaseName -ErrorAction SilentlyContinue |
        Where-Object { $_.Path -eq $exe.FullName -and $_.MainWindowHandle -ne 0 } |
        ForEach-Object { $null = $_.CloseMainWindow() }
}
if (!$launcher.WaitForExit(15000) -or !$window.WaitForExit(15000)) { throw 'App did not stop' }
if (Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue) { throw 'Server still running' }
'PASS: window closed, app exited and server port released'
