import 'package:flutter_test/flutter_test.dart';
import 'package:splitmate/main.dart';

void main() {
  testWidgets('shows the sign-in button', (tester) async {
    await tester.pumpWidget(const SplitMateApp());
    expect(find.text('Sign in'), findsOneWidget);
  });
}
