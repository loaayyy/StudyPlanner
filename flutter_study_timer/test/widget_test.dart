import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';

import 'package:flutter_study_timer/main.dart';

/// Starts the timer and lets the whole current mode run out.
Future<void> runFullSession(WidgetTester tester, Duration length) async {
  await tester.ensureVisible(find.text('Start'));
  await tester.pump();
  await tester.tap(find.text('Start'));
  await tester.pump();
  await tester.pump(length);
  await tester.pump();
}

void main() {
  testWidgets('Starts in Focus mode at 25:00', (tester) async {
    await tester.pumpWidget(const StudyTimerApp());

    expect(find.text('25:00'), findsOneWidget);
    expect(find.text('Focus sessions: 0'), findsOneWidget);
    expect(find.text('What are you studying?'), findsOneWidget);
  });

  testWidgets('Start / Pause is one button and Reset restores the time',
      (tester) async {
    await tester.pumpWidget(const StudyTimerApp());

    await tester.tap(find.text('Start'));
    await tester.pump(const Duration(seconds: 3));
    expect(find.text('24:57'), findsOneWidget);

    await tester.tap(find.text('Pause'));
    await tester.pump(const Duration(seconds: 5));
    expect(find.text('24:57'), findsOneWidget);
    expect(find.text('Start'), findsOneWidget);

    await tester.tap(find.text('Reset'));
    await tester.pump();
    expect(find.text('25:00'), findsOneWidget);
  });

  testWidgets('Skip goes to the next mode without counting a session',
      (tester) async {
    await tester.pumpWidget(const StudyTimerApp());

    await tester.tap(find.text('Skip'));
    await tester.pump();

    expect(find.text('05:00'), findsOneWidget);
    expect(find.text('Focus sessions: 0'), findsOneWidget);
  });

  testWidgets('Pausing keeps the part of a second already counted',
      (tester) async {
    await tester.pumpWidget(const StudyTimerApp());

    // 1.5 s, pause, then 0.5 s more = exactly 2 s in total.
    await tester.tap(find.text('Start'));
    await tester.pump(const Duration(milliseconds: 1500));
    await tester.tap(find.text('Pause'));
    await tester.pump();
    await tester.tap(find.text('Start'));
    await tester.pump(const Duration(milliseconds: 500));
    await tester.tap(find.text('Pause'));
    await tester.pump();

    expect(find.text('24:58'), findsOneWidget);
  });

  testWidgets('Full Focus -> Short break cycle with SnackBar',
      (tester) async {
    await tester.pumpWidget(const StudyTimerApp());
    await tester.enterText(find.byType(TextField), 'Math');
    FocusManager.instance.primaryFocus?.unfocus();
    await tester.pump();

    await runFullSession(tester, const Duration(minutes: 25));
    expect(find.text('Focus sessions: 1'), findsOneWidget);
    expect(find.text('05:00'), findsOneWidget);
    expect(find.text('Math: Focus done! Time for a short break'),
        findsOneWidget);

    await runFullSession(tester, const Duration(minutes: 5));
    expect(find.text('25:00'), findsOneWidget);
    expect(find.text('Short break over! Time to focus'), findsOneWidget);
  });

  testWidgets('Every 4th Focus is followed by a Long break', (tester) async {
    await tester.pumpWidget(const StudyTimerApp());

    for (var i = 0; i < 3; i++) {
      await runFullSession(tester, const Duration(minutes: 25));
      await runFullSession(tester, const Duration(minutes: 5));
    }
    await runFullSession(tester, const Duration(minutes: 25));

    expect(find.text('Focus sessions: 4'), findsOneWidget);
    expect(find.text('15:00'), findsOneWidget);
    expect(find.text('Focus done! Time for a long break'), findsOneWidget);
  });
}
