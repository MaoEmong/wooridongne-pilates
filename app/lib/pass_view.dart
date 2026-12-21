import 'package:material_ui/material_ui.dart';

import 'design.dart';
import 'studio_api.dart';
import 'studio_date.dart';

class PassView extends StatelessWidget {
  const PassView({
    super.key,
    required this.pass,
    required this.pending,
    required this.openSchedule,
  });
  final Pass pass;
  final int pending;
  final VoidCallback openSchedule;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(22, 24, 22, 18),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          ClipRRect(
            borderRadius: BorderRadius.circular(14),
            child: ColoredBox(
              color: ticket,
              child: Column(
                children: [
                  CustomPaint(
                    painter: const _TicketPattern(),
                    child: Padding(
                      padding: const EdgeInsets.fromLTRB(22, 24, 22, 15),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            '필라테스 10회권',
                            style: face(17, weight: 710, color: ticketText),
                          ),
                          const SizedBox(height: 17),
                          Row(
                            crossAxisAlignment: CrossAxisAlignment.baseline,
                            textBaseline: TextBaseline.alphabetic,
                            children: [
                              Text(
                                '${pass.remaining}',
                                style: face(
                                  68,
                                  weight: 670,
                                  color: paper,
                                ).copyWith(height: 1.16),
                              ),
                              const SizedBox(width: 7),
                              Flexible(
                                child: Text(
                                  '회 남음',
                                  style: face(21, weight: 650, color: paper),
                                ),
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                  ),
                  const SizedBox(
                    width: double.infinity,
                    height: 1,
                    child: CustomPaint(painter: _Perforation()),
                  ),
                  Padding(
                    padding: const EdgeInsets.symmetric(
                      horizontal: 22,
                      vertical: 17,
                    ),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          '만료일',
                          style: face(15, weight: 580, color: ticketText),
                        ),
                        const SizedBox(width: 10),
                        Flexible(
                          child: Text(
                            fullDate(pass.expiresOn),
                            style: face(15, weight: 620, color: paper),
                          ),
                        ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: 22),
          Wrap(
            alignment: WrapAlignment.spaceBetween,
            spacing: 10,
            children: [
              Text('예약 중 $pending건', style: face(16, weight: 600)),
              Text(
                pass.bookingLabel(pending),
                style: face(16, weight: 700, color: accent),
              ),
            ],
          ),
          const SizedBox(height: 9),
          Text(
            pass.expired
                ? '만료된 이용권이에요.'
                : pass.remaining == 0
                ? '이용권을 모두 사용했어요.'
                : '수업에 출석하면 1회씩 차감돼요.',
            style: face(14, color: pass.expired ? lastSeat : muted),
          ),
          const Spacer(),
          const SizedBox(height: 30),
          SizedBox(
            height: 48,
            child: OutlinedButton(
              onPressed: openSchedule,
              child: const Text('수업 목록 보기'),
            ),
          ),
        ],
      ),
    );
  }
}

class _TicketPattern extends CustomPainter {
  const _TicketPattern();
  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..style = PaintingStyle.stroke
      ..color = ticketLine
      ..strokeWidth = .85;
    final scale = (size.width / 336).clamp(.7, 1.2);
    for (int i = 0; i < 10; i++) {
      drawRing(
        canvas,
        Offset(size.width - (98 - i * 12) * scale, size.height / 2),
        Size(82 * scale, 172 * scale),
        paint,
      );
    }
  }

  @override
  bool shouldRepaint(_TicketPattern oldDelegate) => false;
}

// 이용권 양쪽의 홈과 절취선.
class _Perforation extends CustomPainter {
  const _Perforation();
  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()..color = paper;
    canvas.drawCircle(Offset.zero, 8, paint);
    canvas.drawCircle(Offset(size.width, 0), 8, paint);
    paint
      ..color = ticketLine
      ..strokeWidth = 1;
    for (double x = 22; x < size.width - 22; x += 5) {
      canvas.drawLine(Offset(x, 0), Offset(x + 2.5, 0), paint);
    }
  }

  @override
  bool shouldRepaint(_Perforation oldDelegate) => false;
}
