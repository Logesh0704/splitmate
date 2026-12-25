import 'package:flutter/material.dart';
import 'api.dart';
import 'sign_in_screen.dart';

void main() => runApp(const SplitMateApp());

class SplitMateApp extends StatelessWidget {
  const SplitMateApp({super.key});

  @override
  Widget build(BuildContext context) => MaterialApp(
        title: 'SplitMate',
        theme: ThemeData(colorSchemeSeed: Colors.teal),
        home: SignInScreen(api: Api()),
      );
}
