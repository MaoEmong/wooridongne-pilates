import 'package:flutter/foundation.dart';
import 'package:material_ui/material_ui.dart';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;

import 'bookings_view.dart';
import 'calendar.dart';
import 'design.dart';
import 'login_view.dart';
import 'pass_view.dart';
import 'schedule_view.dart';
import 'studio_api.dart';
import 'studio_date.dart';

// 웹은 페이지를 열어 준 Spring Boot 서버에 요청하므로 별도 주소 설정이 필요 없다.
String apiBaseUrl() {
  const server = String.fromEnvironment('API_BASE_URL');
  if (server.isNotEmpty) return server;
  if (kIsWeb) return Uri.base.origin;
  // Android 에뮬레이터에서 10.0.2.2는 개발 PC를 가리킨다.
  return defaultTargetPlatform == TargetPlatform.android
      ? 'http://10.0.2.2:8080'
      : 'http://127.0.0.1:8080';
}

void main() {
  runApp(PilatesApp(client: http.Client(), server: apiBaseUrl()));
}

class PilatesApp extends StatelessWidget {
  const PilatesApp({super.key, required this.client, required this.server});
  final http.Client client;
  final String server;

  // 회원 번호를 서버에서 확인한 뒤 이 회원의 데이터만 사용하는 화면을 연다.
  Future<void> login(BuildContext context, String memberId) async {
    final api = StudioApi(client, server: server, memberId: memberId);
    final pass = await api.pass();
    if (!context.mounted) return;
    Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) => StudioHome(api: api, initialPass: pass),
      ),
    );
  }

  @override
  Widget build(BuildContext context) => MaterialApp(
    debugShowCheckedModeBanner: false,
    title: '우리동네 필라테스',
    theme: studioTheme(),
    locale: const Locale('ko'),
    supportedLocales: const [Locale('ko')],
    localizationsDelegates: GlobalMaterialLocalizations.delegates,
    home: Builder(
      builder: (context) => LoginView(onLogin: (id) => login(context, id)),
    ),
  );
}

class StudioHome extends StatefulWidget {
  const StudioHome({super.key, required this.api, required this.initialPass});
  final StudioApi api;
  final Pass initialPass;

  @override
  State<StudioHome> createState() => _StudioHomeState();
}

class _StudioHomeState extends State<StudioHome> {
  int tab = 0;
  DateTime selected = today();
  Pass? pass;
  List<Lesson> lessons = [];
  List<Booking> bookings = [];
  String? error;
  bool loading = true;
  bool saving = false;
  int requestNumber = 0;

  @override
  void initState() {
    super.initState();
    load(initialPass: widget.initialPass);
  }

  // 날짜나 탭을 빠르게 바꾸면 마지막으로 선택한 화면의 응답만 반영한다.
  Future<void> load({Pass? initialPass}) async {
    final request = ++requestNumber;
    setState(() {
      loading = true;
      error = null;
    });
    try {
      final api = widget.api;
      final balance = initialPass ?? await api.pass();
      if (!mounted || request != requestNumber) return;
      // 모든 탭에서 잔여 횟수와 예약 중인 건수를 구분해서 보여준다.
      final mine = await api.bookings();
      if (!mounted || request != requestNumber) return;
      final schedule = tab == 1 ? await api.lessons(selected) : <Lesson>[];
      if (!mounted || request != requestNumber) return;
      setState(() {
        pass = balance;
        lessons = schedule;
        bookings = mine;
        loading = false;
      });
    } catch (e) {
      if (mounted && request == requestNumber) {
        setState(() {
          loading = false;
          error = errorText(e);
        });
      }
    }
  }

  void selectTab(int index) {
    tab = index;
    load();
  }

  // 예약 전에는 3시간 기준을 안내하고, 내 예약에서는 서버가 판단한 취소 가능 여부를 따른다.
  Future<void> reserve(Lesson lesson) {
    final deadline = lesson.start.subtract(const Duration(hours: 3));
    final notice = seoulTime(DateTime.now()).isAfter(deadline)
        ? '취소 기한이 지나 예약 후 취소할 수 없어요.'
        : '${cutoffText(lesson.start, deadline)}까지 취소할 수 있어요.';
    return confirm(
      start: lesson.start,
      instructor: lesson.instructor,
      title: '이 수업을 예약할까요?',
      notice: notice,
      action: '예약하기',
      submit: () => widget.api.reserve(lesson.id),
      success: '수업을 예약했어요.',
    );
  }

  Future<void> cancel(Booking item) => confirm(
    start: item.start,
    instructor: item.instructor,
    title: '예약을 취소할까요?',
    notice: '이용권 횟수는 그대로 유지돼요.',
    action: '예약 취소하기',
    submit: () => widget.api.cancel(item.id),
    success: '예약을 취소했어요.',
  );

  Future<void> confirm({
    required DateTime start,
    required String instructor,
    required String title,
    required String notice,
    required String action,
    required Future<void> Function() submit,
    required String success,
  }) async {
    if (saving) return;
    final agreed = await showModalBottomSheet<bool>(
      context: context,
      backgroundColor: paper,
      showDragHandle: true,
      useSafeArea: true,
      builder: (sheet) => SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(22, 0, 22, 22),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(title, style: face(22, weight: 730)),
              const SizedBox(height: 18),
              Text(
                '${dayTitle(start)}  ${hourMinute(start)}',
                style: face(18, weight: 650),
              ),
              Text('$instructor 강사', style: face(15, color: muted)),
              const SizedBox(height: 14),
              Text(notice, style: face(15)),
              const SizedBox(height: 24),
              Row(
                children: [
                  Expanded(
                    child: OutlinedButton(
                      onPressed: () => Navigator.pop(sheet, false),
                      child: const Text('닫기'),
                    ),
                  ),
                  const SizedBox(width: 10),
                  Expanded(
                    flex: 2,
                    child: FilledButton(
                      onPressed: () => Navigator.pop(sheet, true),
                      child: Text(action),
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
    if (agreed != true || !mounted || saving) return;
    setState(() => saving = true);
    String message = success;
    try {
      await submit();
    } catch (e) {
      message = errorText(e);
    }
    if (!mounted) return;
    // 마감이나 중복 예약으로 거절된 경우에도 최신 좌석과 예약을 읽는다.
    await load();
    if (!mounted) return;
    setState(() => saving = false);
    ScaffoldMessenger.of(context)
      ..clearSnackBars()
      ..showSnackBar(
        SnackBar(content: Text(message), duration: const Duration(seconds: 2)),
      );
  }

  Widget content() {
    if (loading) {
      return const Center(child: CircularProgressIndicator(strokeWidth: 2));
    }
    if (error != null) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(error!, textAlign: TextAlign.center, style: face(16)),
              const SizedBox(height: 18),
              OutlinedButton(onPressed: load, child: const Text('다시 시도')),
            ],
          ),
        ),
      );
    }
    return switch (tab) {
      0 => PassView(
        pass: pass!,
        pending: bookings.length,
        openSchedule: () => selectTab(1),
      ),
      1 => ScheduleView(
        date: selected,
        lessons: lessons,
        pass: pass!,
        pending: bookings.length,
        reserve: reserve,
      ),
      _ => BookingsView(bookings: bookings, cancel: cancel),
    };
  }

  @override
  Widget build(BuildContext context) {
    return AnnotatedRegion<SystemUiOverlayStyle>(
      value: SystemUiOverlayStyle.dark.copyWith(
        statusBarColor: Colors.transparent,
        systemNavigationBarColor: paper,
        systemNavigationBarIconBrightness: Brightness.dark,
      ),
      child: AbsorbPointer(
        absorbing: saving,
        child: Scaffold(
          bottomNavigationBar: StudioTabs(tab: tab, select: selectTab),
          body: ColoredBox(
            color: headerBackground,
            child: SafeArea(
              bottom: false,
              child: ColoredBox(
                color: paper,
                child: Stack(
                  children: [
                    RefreshIndicator(
                      onRefresh: load,
                      child: LayoutBuilder(
                        builder: (context, space) {
                          return SingleChildScrollView(
                            key: ValueKey(tab),
                            physics: const AlwaysScrollableScrollPhysics(),
                            child: ConstrainedBox(
                              constraints: BoxConstraints(
                                minHeight: space.maxHeight,
                              ),
                              child: IntrinsicHeight(
                                child: Column(
                                  crossAxisAlignment:
                                      CrossAxisAlignment.stretch,
                                  children: [
                                    StudioHeading(
                                      tab: tab,
                                      memberId: widget.api.memberId,
                                      balance: error == null
                                          ? pass?.bookingLabel(bookings.length)
                                          : null,
                                      calendar: tab == 1
                                          ? ScheduleCalendar(
                                              selected: selected,
                                              select: (day) {
                                                selected = day;
                                                load();
                                              },
                                            )
                                          : null,
                                    ),
                                    Expanded(child: content()),
                                  ],
                                ),
                              ),
                            ),
                          );
                        },
                      ),
                    ),
                    if (saving) const LinearProgressIndicator(minHeight: 3),
                  ],
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}
