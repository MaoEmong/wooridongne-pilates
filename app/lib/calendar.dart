import 'package:material_ui/material_ui.dart';

import 'design.dart';
import 'studio_date.dart';

// 평소에는 한 주만 보이고 연월을 누르면 해당 월을 펼친다.
class ScheduleCalendar extends StatefulWidget {
  const ScheduleCalendar({
    super.key,
    required this.selected,
    required this.select,
  });
  final DateTime selected;
  final ValueChanged<DateTime> select;

  @override
  State<ScheduleCalendar> createState() => _ScheduleCalendarState();
}

class _ScheduleCalendarState extends State<ScheduleCalendar> {
  DateTime? openMonth;

  void choose(DateTime day) {
    setState(() => openMonth = null);
    widget.select(day);
  }

  void move(int step) {
    final month = openMonth;
    if (month == null) {
      choose(widget.selected.add(Duration(days: 7 * step)));
    } else {
      setState(() => openMonth = DateTime.utc(month.year, month.month + step));
    }
  }

  @override
  Widget build(BuildContext context) {
    final selected = widget.selected;
    final month = openMonth ?? selected;
    final expanded = openMonth != null;
    final first = expanded ? DateTime.utc(month.year, month.month) : selected;
    final monday = first.subtract(Duration(days: first.weekday - 1));
    final last = DateTime.utc(month.year, month.month + 1, 0);
    final rows = expanded ? last.difference(monday).inDays ~/ 7 + 1 : 1;
    final current = today();
    return Column(
      children: [
        Row(
          children: [
            Expanded(
              child: InkWell(
                onTap: () =>
                    setState(() => openMonth = expanded ? null : month),
                child: ConstrainedBox(
                  constraints: const BoxConstraints(minHeight: 46),
                  child: Row(
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Flexible(
                        child: Text(
                          '${month.year}년 ${month.month}월',
                          style: face(17, weight: 660),
                        ),
                      ),
                      Icon(
                        expanded
                            ? Icons.keyboard_arrow_up
                            : Icons.keyboard_arrow_down,
                        size: 19,
                        color: ink,
                      ),
                    ],
                  ),
                ),
              ),
            ),
            TextButton(
              style: TextButton.styleFrom(
                minimumSize: const Size(45, 44),
                padding: EdgeInsets.zero,
              ),
              onPressed: () => choose(current),
              child: Text(
                '오늘',
                style: face(
                  14,
                  weight: 560,
                  color: detail,
                ).copyWith(decoration: TextDecoration.underline),
              ),
            ),
            for (final step in [-1, 1])
              IconButton(
                tooltip: '${step == -1 ? "이전" : "다음"} ${expanded ? "달" : "주"}',
                constraints: const BoxConstraints.tightFor(
                  width: 40,
                  height: 44,
                ),
                style: IconButton.styleFrom(
                  tapTargetSize: MaterialTapTargetSize.shrinkWrap,
                ),
                onPressed: () => move(step),
                icon: Icon(
                  step == -1 ? Icons.chevron_left : Icons.chevron_right,
                  size: 21,
                  color: detail,
                ),
              ),
          ],
        ),
        const SizedBox(height: 6),
        Row(
          children: [
            for (final name in weekdays)
              Expanded(
                child: Center(
                  child: Text(name, style: face(13, color: muted)),
                ),
              ),
          ],
        ),
        const SizedBox(height: 5),
        for (int row = 0; row < rows; row++)
          Row(
            children: [
              for (int col = 0; col < 7; col++)
                Expanded(
                  child: _day(
                    monday.add(Duration(days: row * 7 + col)),
                    current,
                    expanded ? month.month : null,
                  ),
                ),
            ],
          ),
      ],
    );
  }

  Widget _day(DateTime day, DateTime current, int? visibleMonth) {
    if (visibleMonth != null && day.month != visibleMonth) {
      return const SizedBox.shrink();
    }
    final active = day == widget.selected;
    return Semantics(
      label: fullDate(day),
      selected: active,
      button: true,
      child: InkWell(
        onTap: () => choose(day),
        child: Container(
          height: 44,
          alignment: Alignment.center,
          child: Container(
            width: 39,
            height: 39,
            alignment: Alignment.center,
            decoration: BoxDecoration(
              shape: BoxShape.circle,
              color: active ? accent : null,
              border: !active && day == current
                  ? Border.all(color: accent)
                  : null,
            ),
            child: Text(
              '${day.day}',
              style: face(
                17,
                weight: active ? 700 : 580,
                color: active ? paper : ink,
              ),
            ),
          ),
        ),
      ),
    );
  }
}
