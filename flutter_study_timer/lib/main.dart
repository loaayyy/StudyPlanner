import 'dart:async';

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

  int get seconds => minutes * 60;
}

class TimerScreen extends StatefulWidget {
  const TimerScreen({super.key});

  @override
  State<TimerScreen> createState() => _TimerScreenState();
}

class _TimerScreenState extends State<TimerScreen> {
  TimerMode _mode = TimerMode.focus;
  int _remaining = TimerMode.focus.seconds;
  Timer? _timer;

  bool get _isRunning => _timer != null;

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  void _selectMode(TimerMode mode) {
    _stopTimer();
    setState(() {
      _mode = mode;
      _remaining = mode.seconds;
    });
  }

  /// One button does both: start when paused, pause when running.
  void _toggleStartPause() {
    if (_isRunning) {
      _stopTimer();
      setState(() {});
    } else {
      setState(() {
        _timer = Timer.periodic(const Duration(seconds: 1), (_) => _tick());
      });
    }
  }

  void _stopTimer() {
    _timer?.cancel();
    _timer = null;
  }

  void _tick() {
    setState(() => _remaining--);
    if (_remaining <= 0) {
      _stopTimer();
      setState(() {});
    }
  }

  /// Formats a number of seconds as mm:ss, e.g. 1500 -> 25:00.
  String _format(int totalSeconds) {
    final minutes = (totalSeconds ~/ 60).toString().padLeft(2, '0');
    final seconds = (totalSeconds % 60).toString().padLeft(2, '0');
    return '$minutes:$seconds';
  }

  @override
  Widget build(BuildContext context) {
    final colors = Theme.of(context).colorScheme;
    final progress = _remaining / _mode.seconds;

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
              FilledButton.icon(
                onPressed: _toggleStartPause,
                icon: Icon(_isRunning ? Icons.pause : Icons.play_arrow),
                label: Text(_isRunning ? 'Pause' : 'Start'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
