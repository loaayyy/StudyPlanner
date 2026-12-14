import 'package:flutter_test/flutter_test.dart';

import 'package:flutter_study_timer/main.dart';

void main() {
  testWidgets('App shows the Study Timer title', (WidgetTester tester) async {
    await tester.pumpWidget(const StudyTimerApp());

    expect(find.text('Study Timer'), findsOneWidget);
  });
}
