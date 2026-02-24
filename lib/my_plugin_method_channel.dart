import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

import 'enums/location_permission.dart';
import 'models/location_settings.dart';
import 'models/position.dart';
import 'my_plugin_platform_interface.dart';

class MethodChannelMyPlugin extends MyPluginPlatform {

  @visibleForTesting
  final methodChannel = const MethodChannel('my_plugin');
  final eventChannel = const EventChannel('my_plugin/location_stream');
  final locationServiceEventChannel =
  const EventChannel('my_plugin/location_service_stream');

  // ── Permissions ──────────────────────────────────────────────

  @override
  Future<LocationPermission> checkPermission() async {
    final status = await methodChannel.invokeMethod<String>('checkPermission');
    return _toLocationPermission(status);
  }

  @override
  Future<LocationPermission> requestPermission() async {
    final status = await methodChannel.invokeMethod<String>('requestPermission');
    return _toLocationPermission(status);
  }

  LocationPermission _toLocationPermission(String? status) {
    switch (status) {
      case 'granted': return LocationPermission.whileInUse;
      case 'deniedForever': return LocationPermission.deniedForever;
      default: return LocationPermission.denied;
    }
  }

  // ── Location ─────────────────────────────────────────────────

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
  Stream<Position> getPositionStream({LocationSettings? settings}) {
    return eventChannel
        .receiveBroadcastStream(settings?.toMap())
        .map((event) => Position.fromMap(event as Map<dynamic, dynamic>));
  }

  // ── Location Service ─────────────────────────────────────────

  @override
  Future<bool> isLocationServiceEnabled() async {
    return await methodChannel.invokeMethod<bool>('isLocationServiceEnabled')
        ?? false;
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
