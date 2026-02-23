import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:my_plugin/my_plugin.dart';

import 'models/position.dart';
import 'my_plugin_platform_interface.dart';

/// An implementation of [MyPluginPlatform] that uses method channels.
class MethodChannelMyPlugin extends MyPluginPlatform {
  /// The method channel used to interact with the native platform.
  @visibleForTesting
  final methodChannel = const MethodChannel('my_plugin');

  final eventChannel = const EventChannel('my_plugin/location_stream');
  final locationServiceEventChannel = const EventChannel('my_plugin/location_service_stream');

  @override
  Future<String?> checkPermission() {
    return methodChannel.invokeMethod<String>('checkPermission');
  }

  @override
  Future<String?> requestPermission() {
    return methodChannel.invokeMethod<String>('requestPermission');
  }

  @override
  Future<Position?> getCurrentPosition() async {
    final raw = await methodChannel.invokeMethod('getCurrentPosition');
    if (raw == null) return null;
    return Position.fromMap(raw as Map<dynamic, dynamic>);
  }

  @override
  Future<Position?> getLastKnownPosition() async {
    final raw = await methodChannel.invokeMethod('getLastKnownPosition');
    if (raw == null) return null;
    return Position.fromMap(raw as Map<dynamic, dynamic>);
  }

  @override
  Stream<Position> getPositionStream() {
    return eventChannel.receiveBroadcastStream().map(
      (event) => Position.fromMap(Map<String, dynamic>.from(event)),
    );
  }
  @override
  Future<bool?> isLocationServiceEnabled() async {
    return await methodChannel.invokeMethod<bool>('isLocationServiceEnabled');
  }

  @override
  Stream<bool> getLocationServiceStream() {
    return locationServiceEventChannel
        .receiveBroadcastStream()
        .map((event) => event as bool);
  }

  @override
  Future<void> openLocationSettings() async {
    await methodChannel.invokeMethod('openLocationSettings');
  }
}
