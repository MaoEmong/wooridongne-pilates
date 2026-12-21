import 'package:flutter/services.dart';
import 'package:material_ui/material_ui.dart';

import 'design.dart';
import 'studio_api.dart';

class LoginView extends StatefulWidget {
  const LoginView({super.key, required this.onLogin});
  final Future<void> Function(String memberId) onLogin;

  @override
  State<LoginView> createState() => _LoginViewState();
}

class _LoginViewState extends State<LoginView> {
  final number = TextEditingController();
  bool checking = false;
  String? error;

  @override
  void dispose() {
    number.dispose();
    super.dispose();
  }

  Future<void> submit() async {
    if (checking) return;
    final id = number.text.trim().toUpperCase();
    if (id.isEmpty) {
      setState(() => error = '회원 번호를 입력해 주세요.');
      return;
    }
    FocusScope.of(context).unfocus();
    setState(() {
      checking = true;
      error = null;
    });
    try {
      await widget.onLogin(id);
      // 로그인 화면으로 돌아왔을 때 직전 회원의 번호를 남기지 않는다.
      if (mounted) number.clear();
    } catch (e) {
      if (mounted) setState(() => error = errorText(e));
    } finally {
      if (mounted) setState(() => checking = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return AnnotatedRegion<SystemUiOverlayStyle>(
      value: SystemUiOverlayStyle.dark.copyWith(
        statusBarColor: Colors.transparent,
        systemNavigationBarColor: paper,
        systemNavigationBarIconBrightness: Brightness.dark,
      ),
      child: Scaffold(
        backgroundColor: headerBackground,
        body: SafeArea(
          bottom: false,
          child: ColoredBox(
            color: paper,
            child: ListView(
              padding: EdgeInsets.zero,
              children: [
                ColoredBox(
                  color: headerBackground,
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(24, 36, 24, 32),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        const CustomPaint(
                          size: Size(27, 24),
                          painter: LogoPainter(),
                        ),
                        const SizedBox(height: 24),
                        Text('우리동네 필라테스', style: face(29, weight: 760)),
                      ],
                    ),
                  ),
                ),
                Padding(
                  padding: const EdgeInsets.fromLTRB(24, 36, 24, 28),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      Text('회원 로그인', style: face(22, weight: 720)),
                      const SizedBox(height: 26),
                      Text('회원 번호', style: face(15, weight: 640)),
                      const SizedBox(height: 9),
                      TextField(
                        controller: number,
                        enabled: !checking,
                        textCapitalization: TextCapitalization.characters,
                        textInputAction: TextInputAction.done,
                        keyboardType: TextInputType.text,
                        autocorrect: false,
                        enableSuggestions: false,
                        style: face(18, weight: 600),
                        decoration: InputDecoration(
                          hintText: '예) HJ001',
                          hintStyle: face(16, color: muted),
                          errorText: error,
                          errorMaxLines: 3,
                          border: OutlineInputBorder(
                            borderRadius: BorderRadius.circular(9),
                          ),
                          contentPadding: const EdgeInsets.symmetric(
                            horizontal: 16,
                            vertical: 16,
                          ),
                        ),
                        onChanged: (_) {
                          if (error != null) setState(() => error = null);
                        },
                        onSubmitted: (_) => submit(),
                      ),
                      const SizedBox(height: 18),
                      FilledButton(
                        onPressed: checking ? null : submit,
                        style: FilledButton.styleFrom(
                          minimumSize: const Size.fromHeight(52),
                        ),
                        child: Text(
                          checking ? '확인 중…' : '로그인',
                          style: face(16, weight: 670, color: paper),
                        ),
                      ),
                      const SizedBox(height: 18),
                      Text(
                        '예시 회원 번호  HJ001 ~ HJ007',
                        style: face(14, color: muted),
                        textAlign: TextAlign.center,
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
