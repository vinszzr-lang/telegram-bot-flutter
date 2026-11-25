import 'package:flutter/material.dart';
import 'core/theme.dart';
import 'screens/home.dart';

void main() => runApp(const SmartXApp());

class SmartXApp extends StatelessWidget {
  const SmartXApp({super.key});
  @override Widget build(BuildContext context) => MaterialApp(
    title: 'Smart X', debugShowCheckedModeBanner: false, theme: smartXTheme(), home: const SmartXShell());
}

class SmartXShell extends StatefulWidget { const SmartXShell({super.key}); @override State<SmartXShell> createState()=>_SmartXShellState(); }
class _SmartXShellState extends State<SmartXShell> {
  int index = 0;
  final controller = PageController();

  @override
  void dispose() {
    controller.dispose();
    super.dispose();
  }

  void go(int value) {
    setState(() => index = value);
    controller.animateToPage(value, duration: const Duration(milliseconds: 360), curve: Curves.easeOutCubic);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: bg,
      body: Stack(children: [
        const Positioned.fill(child: ColoredBox(color: bg)),
        SafeArea(
          bottom: false,
          child: PageView(
            controller: controller,
            onPageChanged: (value) => setState(() => index = value),
            children: const [HomeTab(), ToolsPage(), CreditsPage()],
          ),
        ),
        Positioned(
          left: 0, right: 0, bottom: 12,
          child: SafeArea(
            top: false,
            child: Center(
              child: Row(mainAxisSize: MainAxisSize.min, children: [
              Container(
                width: 250, height: 60, padding: const EdgeInsets.all(6),
                decoration: BoxDecoration(
                  color: const Color(0xE916252F), borderRadius: BorderRadius.circular(30),
                  border: Border.all(color: Colors.white.withOpacity(.12)),
                  boxShadow: [BoxShadow(color: Colors.black.withOpacity(.5), blurRadius: 22, offset: const Offset(0, 8))],
                ),
                child: Stack(children: [
                  AnimatedAlign(
                    alignment: index == 0 ? Alignment.centerLeft : index == 1 ? Alignment.center : Alignment.centerRight,
                    duration: const Duration(milliseconds: 300), curve: Curves.easeOutCubic,
                    child: Container(
                      width: 78, height: 46,
                      decoration: BoxDecoration(color: cyan.withOpacity(.12), borderRadius: BorderRadius.circular(24), border: Border.all(color: cyan.withOpacity(.35))),
                    ),
                  ),
                  Row(children: [
                    _navButton(0, Icons.home_outlined, Icons.home_rounded, 'Home'),
                    _navButton(1, Icons.grid_view_outlined, Icons.grid_view_rounded, 'Menu'),
                    _navButton(2, Icons.info_outline_rounded, Icons.info_rounded, 'Info'),
                  ]),
                ]),
              ),
              const SizedBox(width: 8),
              Container(height: 48, padding: const EdgeInsets.symmetric(horizontal: 10), decoration: BoxDecoration(color: const Color(0xE916252F), borderRadius: BorderRadius.circular(26), border: Border.all(color: Colors.white.withOpacity(.12))), child: const Row(mainAxisSize: MainAxisSize.min, children: [Icon(Icons.monitor_heart_outlined, size: 15, color: green), SizedBox(width: 5), Text('ONLINE', style: TextStyle(color: green, fontSize: 8, fontWeight: FontWeight.w800))])),
              ]),
            ),
          ),
        ),
      ]),
    );
  }

  Widget _navButton(int i, IconData off, IconData on, String label) => Expanded(
    child: InkWell(onTap: () => go(i), borderRadius: BorderRadius.circular(24),
      child: SizedBox(height: 46, child: Row(mainAxisAlignment: MainAxisAlignment.center, children: [
        Icon(index == i ? on : off, color: index == i ? cyan : Colors.white60, size: 20),
        if (index == i) ...[const SizedBox(width: 7), Text(label, style: const TextStyle(color: cyan, fontSize: 11, fontWeight: FontWeight.w800))],
      ])),
    ),
  );
}

class HomeTab extends StatelessWidget { const HomeTab({super.key}); @override Widget build(BuildContext context)=>const HomePage(); }

class AmbientPainter extends CustomPainter {
  const AmbientPainter();
  @override void paint(Canvas canvas,Size size){
    final p=Paint();
    p.shader=RadialGradient(colors:[cyan.withOpacity(.055),Colors.transparent],radius:.85).createShader(Rect.fromCircle(center:Offset(size.width*.82,0),radius:size.width*.75));canvas.drawRect(Offset.zero&size,p);
    p.shader=null;
  }
  @override bool shouldRepaint(covariant CustomPainter oldDelegate)=>false;
}
