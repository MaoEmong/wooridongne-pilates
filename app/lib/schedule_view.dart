import 'package:material_ui/material_ui.dart';

import 'design.dart';
import 'studio_api.dart';
import 'studio_date.dart';

class ScheduleView extends StatelessWidget {
  const ScheduleView({
    super.key,
    required this.date,
    required this.lessons,
    required this.pass,
    required this.pending,
    required this.reserve,
  });
  final DateTime date;
  final List<Lesson> lessons;
  final Pass pass;
  final int pending;
  final ValueChanged<Lesson> reserve;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(22, 24, 22, 16),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Text('${monthDay(date)} 수업', style: face(17, weight: 700)),
          const SizedBox(height: 8),
          if (lessons.isEmpty)
            Padding(
              padding: const EdgeInsets.symmetric(vertical: 55),
              child: Text(
                '이날은 수업이 없어요.',
                textAlign: TextAlign.center,
                style: face(15, color: muted),
              ),
            ),
          for (final lesson in lessons) ...[
            if (lesson != lessons.first) const Divider(),
            ConstrainedBox(
              constraints: const BoxConstraints(minHeight: 88),
              child: Padding(
                padding: const EdgeInsets.symmetric(vertical: 12),
                child: Row(
                  children: [
                    SizedBox(
                      width: 77,
                      child: Align(
                        alignment: Alignment.centerLeft,
                        child: FittedBox(
                          fit: BoxFit.scaleDown,
                          child: Text(
                            hourMinute(lesson.start),
                            style: face(22, weight: 650).copyWith(
                              fontFeatures: const [
                                FontFeature.tabularFigures(),
                              ],
                            ),
                          ),
                        ),
                      ),
                    ),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            '${lesson.instructor} 강사',
                            style: face(16, weight: 650),
                          ),
                          const SizedBox(height: 5),
                          Wrap(
                            spacing: 8,
                            children: [
                              if (lesson.seats > 0)
                                Text(
                                  '${lesson.seats}자리 남음',
                                  style: face(
                                    13,
                                    weight: 620,
                                    color: lesson.seats == 1
                                        ? lastSeat
                                        : accent,
                                  ),
                                ),
                              Text(
                                '정원 ${lesson.capacity}명',
                                style: face(13, color: muted),
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                    const SizedBox(width: 4),
                    SizedBox(width: 72, child: _action(lesson)),
                  ],
                ),
              ),
            ),
          ],
        ],
      ),
    );
  }

  // 마감된 수업이라도 본인이 예약했다면 예약됨을 먼저 표시한다.
  Widget _action(Lesson lesson) {
    if (lesson.reserved) {
      return Wrap(
        alignment: WrapAlignment.center,
        crossAxisAlignment: WrapCrossAlignment.center,
        spacing: 3,
        children: [
          const Icon(Icons.check, size: 16, color: accent),
          Text('예약됨', style: face(14, weight: 620, color: accent)),
        ],
      );
    }
    // 예약할 수 없는 행에는 버튼 대신 사유를 표시한다. 서버도 저장 전에 다시 확인한다.
    if (lesson.seats <= 0) return _status('마감');
    if (pass.expired) return _status('이용권 만료');
    if (dayOf(lesson.start).isAfter(dayOf(pass.expiresOn))) {
      return _status('만료일 이후');
    }
    if (pass.availableUses(pending) == 0) return _status('예약 불가');
    return FilledButton(
      key: ValueKey('reserve-${lesson.id}'),
      onPressed: () => reserve(lesson),
      child: const Text('예약'),
    );
  }

  Widget _status(String label) => Text(
    label,
    textAlign: TextAlign.center,
    style: face(14, color: muted),
  );
}
