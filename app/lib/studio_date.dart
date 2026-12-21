// 기기의 시간대와 관계없이 수업과 날짜 선택은 한국의 달력 기준으로 맞춘다.
// UTC 형태의 값에 한국 시각을 담아 날짜 계산 중 기기의 시차가 더해지지 않게 한다.
DateTime seoulTime(DateTime instant) =>
    instant.toUtc().add(const Duration(hours: 9));

DateTime dayOf(DateTime date) => DateTime.utc(date.year, date.month, date.day);
DateTime today() => dayOf(seoulTime(DateTime.now()));

const weekdays = ['월', '화', '수', '목', '금', '토', '일'];
String dateKey(DateTime date) => date.toIso8601String().split('T').first;
String monthDay(DateTime date) => '${date.month}월 ${date.day}일';
String fullDate(DateTime date) => '${date.year}년 ${monthDay(date)}';
String dayTitle(DateTime date) =>
    '${monthDay(date)} ${weekdays[date.weekday - 1]}요일';
String hourMinute(DateTime time) =>
    "${time.hour.toString().padLeft(2, '0')}:${time.minute.toString().padLeft(2, '0')}";

// 새벽 수업은 취소 마감일이 전날일 수 있어 날짜도 함께 보여준다.
String cutoffText(DateTime start, DateTime cutoff) =>
    dayOf(start) == dayOf(cutoff)
    ? hourMinute(cutoff)
    : '${monthDay(cutoff)} ${hourMinute(cutoff)}';
