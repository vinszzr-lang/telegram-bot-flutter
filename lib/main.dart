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
        const Positioned.fill(child: CustomPaint(painter: AmbientPainter())),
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
              child: Container(
                width: 184, height: 58, padding: const EdgeInsets.all(6),
                decoration: BoxDecoration(
                  color: const Color(0xE6171227), borderRadius: BorderRadius.circular(30),
                  border: Border.all(color: purple.withOpacity(.32)),
                  boxShadow: [BoxShadow(color: Colors.black.withOpacity(.5), blurRadius: 22, offset: const Offset(0, 8))],
                ),
                child: Stack(children: [
                  AnimatedAlign(
                    alignment: index == 0 ? Alignment.centerLeft : index == 1 ? Alignment.center : Alignment.centerRight,
                    duration: const Duration(milliseconds: 300), curve: Curves.easeOutCubic,
                    child: Container(
                      width: 52, height: 46,
                      decoration: BoxDecoration(color: purple.withOpacity(.20), borderRadius: BorderRadius.circular(24), border: Border.all(color: purple.withOpacity(.28))),
                    ),
                  ),
                  Row(children: [
                    _navButton(0, Icons.home_outlined, Icons.home_rounded),
                    _navButton(1, Icons.grid_view_outlined, Icons.grid_view_rounded),
                    _navButton(2, Icons.info_outline_rounded, Icons.info_rounded),
                  ]),
                ]),
              ),
            ),
          ),
        ),
      ]),
    );
  }

  Widget _navButton(int i, IconData off, IconData on) => Expanded(
    child: InkWell(
      onTap: () => go(i), borderRadius: BorderRadius.circular(24),
      child: SizedBox(height: 46, child: Icon(index == i ? on : off, color: index == i ? glowPurple : Colors.white54, size: 22)),
    ),
  );
}

class HomeTab extends StatelessWidget { const HomeTab({super.key}); @override Widget build(BuildContext context)=>const HomePage(); }

class AmbientPainter extends CustomPainter {
  const AmbientPainter();
  @override void paint(Canvas canvas,Size size){
    final p=Paint();
    p.shader=RadialGradient(colors:[purple.withOpacity(.20),purple.withOpacity(0)],radius:.8).createShader(Rect.fromCircle(center:Offset(size.width*.22,0),radius:size.width*.72));canvas.drawRect(Offset.zero&size,p);
    p.shader=RadialGradient(colors:[const Color(0xFF581C87).withOpacity(.15),Colors.transparent],radius:.8).createShader(Rect.fromCircle(center:Offset(size.width*.9,size.height*.32),radius:size.width*.75));canvas.drawRect(Offset.zero&size,p);
    p.shader=RadialGradient(colors:[const Color(0xFF7C3AED).withOpacity(.14),Colors.transparent],radius:.8).createShader(Rect.fromCircle(center:Offset(size.width*.5,size.height),radius:size.width*.75));canvas.drawRect(Offset.zero&size,p);
    p..shader=null..color=Colors.white.withOpacity(.018)..strokeWidth=.5;
    for(double x=0;x<size.width;x+=28){canvas.drawLine(Offset(x,0),Offset(x,size.height),p);}
    for(double y=0;y<size.height;y+=28){canvas.drawLine(Offset(0,y),Offset(size.width,y),p);}
  }
  @override bool shouldRepaint(covariant CustomPainter oldDelegate)=>false;
}
