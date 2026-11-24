import 'package:flutter/material.dart';

const bg = Color(0xFF06040B);
const panel = Color(0xFF171229);
const purple = Color(0xFF9B70FF);
const glowPurple = Color(0xFFC084FC);
const cyan = Color(0xFF43C8FF);
const green = Color(0xFF34D399);
const gold = Color(0xFFFDE68A);

ThemeData smartXTheme() => ThemeData.dark(useMaterial3: true).copyWith(
  scaffoldBackgroundColor: bg,
  colorScheme: const ColorScheme.dark(primary: purple, secondary: cyan, surface: panel),
  appBarTheme: const AppBarTheme(backgroundColor: bg, foregroundColor: Colors.white, elevation: 0),
  textSelectionTheme: const TextSelectionThemeData(cursorColor: glowPurple, selectionColor: purple),
  inputDecorationTheme: InputDecorationTheme(
    filled: true, fillColor: const Color(0xFF0B0816),
    hintStyle: const TextStyle(color: Colors.white38, fontSize: 12),
    contentPadding: const EdgeInsets.symmetric(horizontal: 15, vertical: 15),
    border: OutlineInputBorder(borderRadius: BorderRadius.circular(15), borderSide: BorderSide(color: Colors.white.withOpacity(.08))),
    enabledBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(15), borderSide: BorderSide(color: Colors.white.withOpacity(.08))),
    focusedBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(15), borderSide: const BorderSide(color: purple)),
  ),
);

BoxDecoration glass({double radius = 22, Color? borderColor}) => BoxDecoration(
  borderRadius: BorderRadius.circular(radius),
  gradient: const LinearGradient(begin: Alignment.topLeft, end: Alignment.bottomRight, colors: [Color(0xE61C1730), Color(0xF20B0915)]),
  border: Border.all(color: borderColor ?? purple.withOpacity(.27)),
  boxShadow: [BoxShadow(color: Colors.black.withOpacity(.28), blurRadius: 20, offset: const Offset(0, 10))],
);

BoxDecoration subGlass({double radius = 16}) => BoxDecoration(
  color: const Color(0xFF0B0816).withOpacity(.78), borderRadius: BorderRadius.circular(radius),
  border: Border.all(color: Colors.white.withOpacity(.055)),
);
