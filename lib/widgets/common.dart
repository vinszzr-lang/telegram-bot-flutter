import 'package:flutter/material.dart';
import '../core/theme.dart';

class BrandHeader extends StatelessWidget {
  final String subtitle;
  final String badge;
  const BrandHeader({super.key, this.subtitle = 'HOME DASHBOARD', this.badge = '1 / 3'});
  @override Widget build(BuildContext context) => Row(children: [
    Container(width: 44, height: 44, decoration: BoxDecoration(
      borderRadius: BorderRadius.circular(14), gradient: const LinearGradient(begin: Alignment.topLeft, end: Alignment.bottomRight, colors: [Color(0xFF9333EA), Color(0xFF6D28D9)]),
      border: Border.all(color: Colors.white.withOpacity(.16)), boxShadow: [BoxShadow(color: purple.withOpacity(.35), blurRadius: 18, offset: const Offset(0, 5))]),
      alignment: Alignment.center, child: const Text('X', style: TextStyle(fontSize: 22, fontWeight: FontWeight.w900, color: Colors.white))),
    const SizedBox(width: 13), Expanded(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
      const Text('Smart X', style: TextStyle(fontSize: 21, fontWeight: FontWeight.w800, letterSpacing: -.3)),
      Text(subtitle, style: const TextStyle(color: glowPurple, fontSize: 9.5, fontWeight: FontWeight.w700, letterSpacing: 1.35)),
    ])),
    Container(padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 7), decoration: BoxDecoration(color: const Color(0xFF18122C), borderRadius: BorderRadius.circular(30), border: Border.all(color: purple.withOpacity(.34))),
      child: Row(children: [Container(width: 7, height: 7, decoration: const BoxDecoration(color: green, shape: BoxShape.circle, boxShadow: [BoxShadow(color: green, blurRadius: 7)])), const SizedBox(width: 7), Text(badge, style: const TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: Colors.white70))]))
  ]);
}

class SectionTitle extends StatelessWidget { final String text; const SectionTitle(this.text, {super.key}); @override Widget build(BuildContext context) => Text(text.toUpperCase(), style: const TextStyle(color: glowPurple, fontSize: 10, fontWeight: FontWeight.w700, letterSpacing: 1.45)); }

class SectionPanel extends StatelessWidget {
  final String title; final IconData icon; final Widget child; final Widget? trailing;
  const SectionPanel({super.key, required this.title, required this.icon, required this.child, this.trailing});
  @override Widget build(BuildContext context) => Container(padding: const EdgeInsets.all(16), decoration: glass(radius: 22), child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
    Row(children: [Icon(icon, size: 18, color: glowPurple), const SizedBox(width: 9), Expanded(child: Text(title, style: const TextStyle(fontSize: 14, fontWeight: FontWeight.w700))), if (trailing != null) trailing!]),
    const SizedBox(height: 15), child,
  ]));
}

class TinyBadge extends StatelessWidget { final String text; final Color color; const TinyBadge(this.text, {super.key, this.color = glowPurple}); @override Widget build(BuildContext context) => Container(padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 5), decoration: BoxDecoration(color: color.withOpacity(.10), border: Border.all(color: color.withOpacity(.28)), borderRadius: BorderRadius.circular(30)), child: Text(text, style: TextStyle(color: color, fontSize: 8.5, fontWeight: FontWeight.w800, letterSpacing: .6))); }

class FeatureTile extends StatelessWidget { final IconData icon; final String title, desc; final VoidCallback? onTap; final bool muted; const FeatureTile({super.key, required this.icon, required this.title, required this.desc, this.onTap, this.muted = false}); @override Widget build(BuildContext context) => InkWell(onTap: onTap, borderRadius: BorderRadius.circular(22), child: Container(padding: const EdgeInsets.all(16), decoration: glass(radius: 22, borderColor: muted ? Colors.white.withOpacity(.08) : purple.withOpacity(.30)), child: Column(crossAxisAlignment: CrossAxisAlignment.start, mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [Container(width: 48, height: 48, decoration: BoxDecoration(color: purple.withOpacity(.15), borderRadius: BorderRadius.circular(15), border: Border.all(color: purple.withOpacity(.27))), child: Icon(icon, color: muted ? Colors.white38 : glowPurple, size: 25)), Column(crossAxisAlignment: CrossAxisAlignment.start, children: [Text(title, style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700, color: muted ? Colors.white54 : Colors.white)), const SizedBox(height: 5), Text(desc, style: const TextStyle(color: Colors.white54, fontSize: 10, height: 1.4))])]))); }

void showInfo(BuildContext context, String message) => showDialog<void>(context: context, builder: (ctx) => AlertDialog(backgroundColor: panel, content: Text(message, style: const TextStyle(height: 1.5)), actions: [TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK'))]));

class PlatformTile extends StatelessWidget {
  final IconData icon; final Color color; final String title, subtitle; final VoidCallback onTap;
  const PlatformTile({super.key,required this.icon,required this.color,required this.title,required this.subtitle,required this.onTap});
  @override Widget build(BuildContext context)=>Container(margin:const EdgeInsets.only(bottom:12),decoration:glass(radius:18),child:ListTile(onTap:onTap,contentPadding:const EdgeInsets.symmetric(horizontal:16,vertical:8),leading:Container(width:46,height:46,decoration:BoxDecoration(color:color.withOpacity(.14),borderRadius:BorderRadius.circular(14)),child:Icon(icon,color:color)),title:Text(title,style:const TextStyle(fontWeight:FontWeight.bold)),subtitle:Text(subtitle,style:const TextStyle(color:Colors.white54,fontSize:11)),trailing:const Icon(Icons.chevron_right,color:Colors.white54)));
}
