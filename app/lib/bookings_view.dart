import 'package:material_ui/material_ui.dart';

import 'design.dart';
import 'studio_api.dart';
import 'studio_date.dart';

class BookingsView extends StatelessWidget {
  const BookingsView({super.key, required this.bookings, required this.cancel});
  final List<Booking> bookings;
  final ValueChanged<Booking> cancel;

  @override
  Widget build(BuildContext context) {
    if (bookings.isEmpty) {
      return Center(
        child: Text('예약한 수업이 없어요.', style: face(16, color: muted)),
      );
    }
    // 서버가 시간순으로 보낸 예약을 날짜별로 묶는다.
    final byDay = <DateTime, List<Booking>>{};
    for (final item in bookings) {
      (byDay[dayOf(item.start)] ??= []).add(item);
    }

    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: 22),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          for (final group in byDay.entries) ...[
            const SizedBox(height: 24),
            Wrap(
              spacing: 9,
              crossAxisAlignment: WrapCrossAlignment.center,
              children: [
                Text(dayTitle(group.key), style: face(17, weight: 720)),
                if (group.key == today())
                  Text('오늘', style: face(14, weight: 620, color: accent)),
              ],
            ),
            for (final item in group.value) ...[
              const SizedBox(height: 19),
              _row(item),
              const SizedBox(height: 21),
              const Divider(),
            ],
          ],
          Padding(
            padding: const EdgeInsets.symmetric(vertical: 20),
            child: Text(
              '수업 시작 3시간 전까지 취소할 수 있어요.',
              style: face(14, color: muted),
            ),
          ),
        ],
      ),
    );
  }

  Widget _row(Booking item) {
    final deadline = cutoffText(item.start, item.cancelUntil);
    return Row(
      children: [
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Wrap(
                spacing: 12,
                crossAxisAlignment: WrapCrossAlignment.center,
                children: [
                  Text(hourMinute(item.start), style: face(22, weight: 650)),
                  Text('${item.instructor} 강사', style: face(15, weight: 570)),
                ],
              ),
              const SizedBox(height: 9),
              Row(
                children: [
                  const Icon(Icons.schedule, size: 16, color: muted),
                  const SizedBox(width: 6),
                  Flexible(
                    child: Text(
                      item.cancellable
                          ? '$deadline까지 취소 가능'
                          : '$deadline 취소 마감',
                      style: face(14, color: muted),
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
        const SizedBox(width: 6),
        if (item.cancellable)
          OutlinedButton(
            key: ValueKey('cancel-${item.id}'),
            onPressed: () => cancel(item),
            child: const Text('예약 취소'),
          )
        else
          SizedBox(
            width: 82,
            child: Text(
              '취소 불가',
              textAlign: TextAlign.center,
              style: face(14, color: muted),
            ),
          ),
      ],
    );
  }
}
