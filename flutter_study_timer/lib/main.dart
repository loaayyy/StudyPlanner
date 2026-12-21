import 'dart:async';

import 'package:clock/clock.dart';
import 'package:material_ui/material_ui.dart';

void main() {
  runApp(const StudyTimerApp());
}

class StudyTimerApp extends StatelessWidget {
  const StudyTimerApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Study Timer',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorScheme: ColorScheme.fromSeed(seedColor: Colors.deepPurple),
        useMaterial3: true,
      ),
      home: const TimerScreen(),
    );
  }
}

/// The three Pomodoro modes and how long each one lasts.
enum TimerMode {
  focus('Focus', 25),
  shortBreak('Short break', 5),
  longBreak('Long break', 15);

  const TimerMode(this.label, this.minutes);

  final String label;
  final int minutes;

  Duration get duration => Duration(minutes: minutes);
}

class TimerScreen extends StatefulWidget {
  const TimerScreen({super.key});

  @override
  State<TimerScreen> createState() => _TimerScreenState();
}

class _TimerScreenState extends State<TimerScreen> {
  final TextEditingController _subjectController = TextEditingController();

  TimerMode _mode = TimerMode.focus;
  Duration _remaining = TimerMode.focus.duration;
  int _focusSessions = 0;
  Timer? _timer;

  /// When the running mode ends. The time left is worked out from this on
  /// every tick instead of counting ticks, so the countdown stays right even
  /// if ticks come late (phone locked, app in the background).
  DateTime? _endTime;

  bool get _isRunning => _timer != null;

  @override
  void dispose() {
    _timer?.cancel();
    _subjectController.dispose();
    super.dispose();
  }

  void _selectMode(TimerMode mode) {
    _stopTimer();
    setState(() {
      _mode = mode;
      _remaining = mode.duration;
    });
  }

  /// One button does both: start when paused, pause when running.
  void _toggleStartPause() {
    if (_isRunning) {
      // Keep the exact time left, including the part of a second.
      final left = _timeLeft();
      _stopTimer();
      setState(() => _remaining = left);
    } else {
      setState(() {
        _endTime = clock.now().add(_remaining);
        _timer = Timer.periodic(
            const Duration(milliseconds: 200), (_) => _tick());
      });
    }
  }

  void _stopTimer() {
    _timer?.cancel();
    _timer = null;
    _endTime = null;
  }

  Duration _timeLeft() {
    final left = _endTime!.difference(clock.now());
    return left.isNegative ? Duration.zero : left;
  }

  void _tick() {
    setState(() => _remaining = _timeLeft());
    if (_remaining == Duration.zero) {
      _completeSession();
    }
  }

  /// Puts the current mode back to its full time.
  void _reset() {
    _stopTimer();
    setState(() => _remaining = _mode.duration);
  }

  /// Jumps to the next mode without waiting for the time to run out.
  void _skip() => _completeSession(skipped: true);

  /// Ends the current mode and moves on.
  ///
  /// After every Focus comes a Short break, and after every 4th finished
  /// Focus a Long break. After any break comes Focus again. A skipped Focus
  /// is not counted as a finished session.
  void _completeSession({bool skipped = false}) {
    _stopTimer();
    final finished = _mode;
    if (finished == TimerMode.focus && !skipped) {
      _focusSessions++;
    }

    final TimerMode next;
    if (finished == TimerMode.focus) {
      final longBreakDue = !skipped && _focusSessions % 4 == 0;
      next = longBreakDue ? TimerMode.longBreak : TimerMode.shortBreak;
    } else {
      next = TimerMode.focus;
    }

    setState(() {
      _mode = next;
      _remaining = next.duration;
    });

    if (!skipped) {
      _showFinishedMessage(finished, next);
    }
  }

  void _showFinishedMessage(TimerMode finished, TimerMode next) {
    if (!mounted) return;
    final subject = _subjectController.text.trim();
    var message = switch (next) {
      TimerMode.shortBreak => 'Focus done! Time for a short break',
      TimerMode.longBreak => 'Focus done! Time for a long break',
      TimerMode.focus => '${finished.label} over! Time to focus',
    };
    if (finished == TimerMode.focus && subject.isNotEmpty) {
      message = '$subject: $message';
    }
    ScaffoldMessenger.of(context)
      ..hideCurrentSnackBar()
      ..showSnackBar(SnackBar(content: Text(message)));
  }

  /// Formats the time left as mm:ss, e.g. 25 minutes -> 25:00.
  /// A part of a second counts as a whole one, so 00:00 only shows at the end.
  String _format(Duration time) {
    final totalSeconds =
        (time.inMicroseconds / Duration.microsecondsPerSecond).ceil();
    final minutes = (totalSeconds ~/ 60).toString().padLeft(2, '0');
    final seconds = (totalSeconds % 60).toString().padLeft(2, '0');
    return '$minutes:$seconds';
  }

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    final progress =
        _remaining.inMicroseconds / _mode.duration.inMicroseconds;

    return Scaffold(
      appBar: AppBar(
        title: const Text('Study Timer'),
        centerTitle: true,
      ),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(24),
          child: Column(
            children: [
              SegmentedButton<TimerMode>(
                segments: [
                  for (final mode in TimerMode.values)
                    ButtonSegment(value: mode, label: Text(mode.label)),
                ],
                selected: {_mode},
                showSelectedIcon: false,
                onSelectionChanged: (selection) => _selectMode(selection.first),
              ),
              const SizedBox(height: 32),
              SizedBox(
                width: 260,
                height: 260,
                child: Stack(
                  fit: StackFit.expand,
                  children: [
                    CircularProgressIndicator(
                      value: progress,
                      strokeWidth: 12,
                      backgroundColor: colors.surfaceContainerHighest,
                    ),
                    Center(
                      child: Column(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Text(
                            _format(_remaining),
                            style: Theme.of(context)
                                .textTheme
                                .displayLarge
                                ?.copyWith(fontWeight: FontWeight.bold),
                          ),
                          Text(
                            _mode.label,
                            style: Theme.of(context).textTheme.titleMedium,
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 32),
              Wrap(
                spacing: 12,
                runSpacing: 12,
                alignment: WrapAlignment.center,
                children: [
                  FilledButton.icon(
                    onPressed: _toggleStartPause,
                    icon: Icon(_isRunning ? Icons.pause : Icons.play_arrow),
                    label: Text(_isRunning ? 'Pause' : 'Start'),
                  ),
                  OutlinedButton.icon(
                    onPressed: _reset,
                    icon: const Icon(Icons.replay),
                    label: const Text('Reset'),
                  ),
                  OutlinedButton.icon(
                    onPressed: _skip,
                    icon: const Icon(Icons.skip_next),
                    label: const Text('Skip'),
                  ),
                ],
              ),
              const SizedBox(height: 32),
              TextField(
                controller: _subjectController,
                textCapitalization: TextCapitalization.sentences,
                decoration: const InputDecoration(
                  labelText: 'What are you studying?',
                  prefixIcon: Icon(Icons.menu_book),
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 24),
              Text(
                'Focus sessions: $_focusSessions',
                style: Theme.of(context).textTheme.titleMedium,
              ),
            ],
          ),
        ),
      ),
    );
  }
}
