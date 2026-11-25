import 'package:flutter/material.dart';

const bg = Color(0xFF07111A);
const panel = Color(0xFF14212C);
const purple = Color(0xFF1D9FB5); // retained name for existing feature widgets
const glowPurple = Color(0xFF43C8D8);
const cyan = Color(0xFF36C6D8);
const green = Color(0xFF39D6A0);
const gold = Color(0xFFE6C879);

ThemeData smartXTheme() => ThemeData.dark(useMaterial3: true).copyWith(
  scaffoldBackgroundColor: bg,
  colorScheme: const ColorScheme.dark(primary: cyan, secondary: green, surface: panel),
  appBarTheme: const AppBarTheme(backgroundColor: bg, foregroundColor: Colors.white, elevation: 0),
  textSelectionTheme: const TextSelectionThemeData(cursorColor: cyan, selectionColor: cyan),
  inputDecorationTheme: InputDecorationTheme(
    filled: true, fillColor: const Color(0xFF0C1822),
    hintStyle: const TextStyle(color: Colors.white38, fontSize: 12),
    contentPadding: const EdgeInsets.symmetric(horizontal: 15, vertical: 15),
    border: OutlineInputBorder(borderRadius: BorderRadius.circular(15), borderSide: BorderSide(color: Colors.white.withOpacity(.08))),
    enabledBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(15), borderSide: BorderSide(color: Colors.white.withOpacity(.08))),
    focusedBorder: OutlineInputBorder(borderRadius: BorderRadius.circular(15), borderSide: const BorderSide(color: cyan)),
  ),
);

BoxDecoration glass({double radius = 22, Color? borderColor}) => BoxDecoration(
  borderRadius: BorderRadius.circular(radius),
  gradient: const LinearGradient(begin: Alignment.topLeft, end: Alignment.bottomRight, colors: [Color(0xE6192834), Color(0xF20B151E)]),
  border: Border.all(color: borderColor ?? const Color(0xFF3B5261).withOpacity(.65)),
  boxShadow: [BoxShadow(color: Colors.black.withOpacity(.28), blurRadius: 20, offset: const Offset(0, 10))],
);

BoxDecoration subGlass({double radius = 16}) => BoxDecoration(
  color: const Color(0xFF0C1822).withOpacity(.86), borderRadius: BorderRadius.circular(radius),
  border: Border.all(color: Colors.white.withOpacity(.07)),
);
