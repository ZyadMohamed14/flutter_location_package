import 'package:flutter/material.dart';
import 'dart:async';

import 'package:flutter/services.dart';
import 'package:my_plugin/enums/location_accuracy.dart';
import 'package:my_plugin/enums/location_permission.dart';
import 'package:my_plugin/models/location_settings.dart';
import 'package:my_plugin/models/position.dart';
import 'package:my_plugin/my_plugin.dart';

void main() {
  runApp(const MyApp());
}

class MyApp extends StatefulWidget {
  const MyApp({super.key});

  @override
  State<MyApp> createState() => _MyAppState();
}

class _MyAppState extends State<MyApp> {
  final _myPlugin = MyPlugin();
  String permissionStatus = '';
  Position? position;
  StreamSubscription<Position>? _positionSubscription;
  Stream<Position>? _positionStream;
  Stream<bool>? _locationServiceStream;

  Future<void> checkPermission() async {
    try {
      final permission = await _myPlugin.checkPermission();
      permissionStatus = switch (permission) {
        LocationPermission.whileInUse => '✅ Permission granted',
        LocationPermission.always => '✅ Permission always granted',
        LocationPermission.deniedForever => '❌ Permission permanently denied',
        LocationPermission.denied => '⚠️ Permission denied',
      };
    } on PlatformException catch (e) {
      permissionStatus = 'Fail to check permission $e';
    }
    setState(() {});
  }

  Future<void> requestPermission() async {
    try {
      final permission = await _myPlugin.requestPermission();
      permissionStatus = switch (permission) {
        LocationPermission.whileInUse => '✅ Permission granted',
        LocationPermission.always => '✅ Permission always granted',
        LocationPermission.deniedForever => '❌ Permission permanently denied',
        LocationPermission.denied => '⚠️ Permission denied',
      };
    } on PlatformException catch (e) {
      permissionStatus = 'Fail to request Permission $e';
    }
    setState(() {});
  }

  Future<void> getLastKnownPosition() async {
    try {
      position = await _myPlugin.getLastKnownPosition();
      if (position == null) {
        print('POSITION IS NULL - no error thrown');
      }
    } on PlatformException catch (e) {
      // Show the REAL error
      setState(() {
        permissionStatus = 'ERROR: ${e.code} — ${e.message}';
      });
    }
    setState(() {});
  }

  Future<void> getCurrentPosition() async {
    try {
      position = await _myPlugin.getCurrentPosition();
    } on PlatformException catch (e) {
      setState(() {
        permissionStatus = switch (e.code) {
          'LOCATION_SERVICE_DISABLED' =>
            '📍 Please turn on GPS in your device settings',
          'PERMISSION_DENIED' => '🔒 Location permission denied',
          'LOCATION_ERROR' => '❌ Location error: ${e.message}',
          _ => '❌ Unknown error: ${e.message}',
        };
      });
    }
    setState(() {});
  }

  void listenToPositionStream() {
    final locationSettings = LocationSettings(
      accuracy: LocationAccuracy.best,
      intervalMs: 5000,
      distanceFilter: 0,
    );
    setState(() {
      _positionStream = _myPlugin.getPositionStream(

      ); // ← set stream once here
    });
  }

  void stopLocationUpdates() {
    _positionSubscription?.cancel();
    setState(() {
      _positionStream = null;
    });
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      home: Scaffold(
        appBar: AppBar(title: const Text('Plugin example app')),
        body: Center(
          child: Column(
            children: [
              Text(permissionStatus),
              Text(position?.toString() ?? 'There is no position detect yet'),
              ElevatedButton(
                onPressed: () {
                  getLastKnownPosition();
                },
                child: Text('getLastKnownPosition'),
              ),
              ElevatedButton(
                onPressed: () {
                  getCurrentPosition();
                },
                child: Text('getCurrentPosition'),
              ),

              StreamBuilder<Position>(
                stream: _positionStream,
                builder: (context, snapshot) {
                  if (snapshot.hasData) {
                    return Text(snapshot.data.toString());
                  } else if (snapshot.hasError) {
                    return Text('Error: ${snapshot.error}');
                  } else {
                    return Text('Waiting for position...');
                  }
                },
              ),
              ElevatedButton(
                onPressed: listenToPositionStream,
                child: const Text('Start Location Stream'),
              ),

              ElevatedButton(
                onPressed: stopLocationUpdates,
                child: const Text('Stop Location Stream'),
              ),
              StreamBuilder<bool>(
                stream: _locationServiceStream,
                builder: (context, snapshot) {
                  final isEnabled = snapshot.data;
                  return Text(
                    isEnabled == null
                        ? 'GPS status unknown'
                        : isEnabled
                        ? '✅ GPS is ON'
                        : '❌ GPS is OFF',
                  );
                },
              ),
              ElevatedButton(
                onPressed: () {
                  setState(() {
                    _locationServiceStream = _myPlugin
                        .getLocationServiceStream();
                  });
                },
                child: Text('Monitor GPS Status'),
              ),

              ElevatedButton(
                onPressed: () => _myPlugin.openLocationSettings(),
                child: Text('Open Location Settings'),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
