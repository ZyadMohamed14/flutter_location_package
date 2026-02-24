import 'package:flutter/services.dart';

import 'enums/location_permission.dart';
import 'models/location_settings.dart';
import 'models/position.dart';
import 'my_plugin_platform_interface.dart';

import 'my_plugin_platform_interface.dart';

class MyPlugin {

  // ── Permissions ──────────────────────────────────────────────

  Future<LocationPermission> checkPermission() {
    return MyPluginPlatform.instance.checkPermission();
  }

  Future<LocationPermission> requestPermission() {
    return MyPluginPlatform.instance.requestPermission();
  }

  // ── Location ─────────────────────────────────────────────────

  Future<Position?> getCurrentPosition() {
    return MyPluginPlatform.instance.getCurrentPosition();
  }

  Future<Position?> getLastKnownPosition() {
    return MyPluginPlatform.instance.getLastKnownPosition();
  }

  Stream<Position> getPositionStream({LocationSettings? settings}) {
    return MyPluginPlatform.instance.getPositionStream(settings: settings);
  }

  // ── Location Service ─────────────────────────────────────────

  Future<bool> isLocationServiceEnabled() {
    return MyPluginPlatform.instance.isLocationServiceEnabled();
  }

  Stream<bool> getLocationServiceStream() {
    return MyPluginPlatform.instance.getLocationServiceStream();
  }

  Future<void> openLocationSettings() {
    return MyPluginPlatform.instance.openLocationSettings();
  }
}


