import 'dart:math' as math;

import 'package:material_ui/material_ui.dart';

// 로그인과 세 화면에 적용하는 스카이 블루 C안의 색과 글자 모양.
const paper = Color(0xfffefeff);
const headerBackground = Color(0xffeaf2fc);
const ink = Color(0xff152439);
const accent = Color(0xff2254c4);
const ticket = Color(0xff224eb2);
const detail = Color(0xff30435d);
const lastSeat = Color(0xffac4219);
const muted = Color(0xff50617b);
const rule = Color(0xffdfe6f1);
const brand = Color(0xff1d49ab);
const ticketText = Color(0xffeaf4ff);
const ticketLine = Color(0xbda9d4ff);
const tabNames = ['내 이용권', '수업 목록', '내 예약'];

TextStyle face(double size, {int weight = 500, Color color = ink}) => TextStyle(
  fontFamily: 'Pretendard',
  fontSize: size,
  color: color,
  height: 1.32,
  letterSpacing: -size * .026,
  fontVariations: [FontVariation('wght', weight.toDouble())],
);

ThemeData studioTheme() {
  final shape = RoundedRectangleBorder(borderRadius: BorderRadius.circular(9));
  return ThemeData(
    fontFamily: 'Pretendard',
    scaffoldBackgroundColor: paper,
    colorScheme: ColorScheme.fromSeed(seedColor: accent)
        .copyWith(primary: accent, surface: paper),
    dividerTheme: const DividerThemeData(space: 1, thickness: 1, color: rule),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        backgroundColor: accent,
        foregroundColor: paper,
        shape: shape,
        textStyle: face(14, weight: 680),
        padding: const EdgeInsets.symmetric(horizontal: 12),
        minimumSize: const Size(72, 44),
        tapTargetSize: MaterialTapTargetSize.shrinkWrap,
      ),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: OutlinedButton.styleFrom(
        side: const BorderSide(color: Color(0xffa5b5ce)),
        foregroundColor: detail,
        shape: shape,
        textStyle: face(14, weight: 630),
        minimumSize: const Size(82, 44),
        padding: const EdgeInsets.symmetric(horizontal: 11),
        tapTargetSize: MaterialTapTargetSize.shrinkWrap,
      ),
    ),
    snackBarTheme: const SnackBarThemeData(
      backgroundColor: ticket,
      behavior: SnackBarBehavior.floating,
    ),
  );
}

// 상단 로고의 두 고리와 이용권에 반복되는 고리를 같은 모양으로 그린다.
void drawRing(Canvas canvas, Offset center, Size size, Paint paint) {
  canvas.save();
  canvas.translate(center.dx, center.dy);
  canvas.rotate(34 * math.pi / 180);
  canvas.drawOval(Offset(-size.width / 2, -size.height / 2) & size, paint);
  canvas.restore();
}

class LogoPainter extends CustomPainter {
  const LogoPainter();

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = brand
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.7;
    for (final x in [9.5, 17.5]) {
      drawRing(canvas, Offset(x, 12), const Size(12, 22.5), paint);
    }
  }

  @override
  bool shouldRepaint(LogoPainter oldDelegate) => false;
}

class StudioHeading extends StatelessWidget {
  const StudioHeading({
    super.key,
    required this.tab,
    required this.memberId,
    this.balance,
    this.calendar,
  });
  final int tab;
  final String memberId;
  final String? balance;
  final Widget? calendar;

  @override
  Widget build(BuildContext context) {
    return ColoredBox(
      color: headerBackground,
      child: Padding(
        padding: EdgeInsets.fromLTRB(22, 21, 22, calendar == null ? 20 : 14),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                const CustomPaint(size: Size(27, 24), painter: LogoPainter()),
                const SizedBox(width: 6),
                Expanded(
                  child: Text(
                    '우리동네 필라테스',
                    style: face(14, weight: 690, color: brand),
                  ),
                ),
                if (tab == 0)
                  InkWell(
                    onTap: () {
                      ScaffoldMessenger.of(context).clearSnackBars();
                      Navigator.of(context).pop();
                    },
                    child: Padding(
                      padding: const EdgeInsets.symmetric(vertical: 8),
                      child: Row(
                        children: [
                          Text(
                            memberId,
                            style: face(14, weight: 650, color: brand),
                          ),
                          const SizedBox(width: 9),
                          Text('로그아웃', style: face(13, color: muted)),
                        ],
                      ),
                    ),
                  )
                else if (balance != null) ...[
                  const Icon(
                    Icons.confirmation_number_outlined,
                    size: 17,
                    color: brand,
                  ),
                  const SizedBox(width: 6),
                  Text(balance!, style: face(14, weight: 600, color: brand)),
                ],
              ],
            ),
            const SizedBox(height: 19),
            Text(tabNames[tab], style: face(27, weight: 770)),
            ?calendar,
          ],
        ),
      ),
    );
  }
}

class StudioTabs extends StatelessWidget {
  const StudioTabs({super.key, required this.tab, required this.select});
  final int tab;
  final ValueChanged<int> select;
  static const icons = [
    Icons.confirmation_number_outlined,
    Icons.calendar_month_outlined,
    Icons.bookmark_added_outlined,
  ];

  @override
  Widget build(BuildContext context) {
    return Material(
      color: paper,
      child: SafeArea(
        top: false,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Divider(),
            Row(
              children: [
                for (int i = 0; i < tabNames.length; i++)
                  Expanded(
                    child: Semantics(
                      selected: tab == i,
                      button: true,
                      child: InkWell(
                        onTap: () => select(i),
                        child: Padding(
                          padding: const EdgeInsets.symmetric(vertical: 12),
                          child: Column(
                            children: [
                              Icon(
                                icons[i],
                                size: 22,
                                color: tab == i ? accent : muted,
                              ),
                              const SizedBox(height: 5),
                              Text(
                                tabNames[i],
                                style: face(
                                  13,
                                  weight: tab == i ? 730 : 480,
                                  color: tab == i ? accent : muted,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ),
                  ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
