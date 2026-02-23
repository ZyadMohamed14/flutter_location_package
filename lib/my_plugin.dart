import 'package:flutter/services.dart';

import 'models/position.dart';
import 'my_plugin_platform_interface.dart';

class MyPlugin {


  ////  permission request
  Future<String?> checkPermission() async {
    return MyPluginPlatform.instance.checkPermission();
  }

  Future<String?> requestPermission() async {
    return MyPluginPlatform.instance.requestPermission();
  }
  Future<Position?> getCurrentPosition() async {
    return MyPluginPlatform.instance.getCurrentPosition();
  }

  Future<Position?> getLastKnownPosition() async {
    return MyPluginPlatform.instance.getLastKnownPosition();
  }

  Stream<Position> getPositionStream() {
    return MyPluginPlatform.instance.getPositionStream();
  }
  Future<bool?> isLocationServiceEnabled() async {
    return MyPluginPlatform.instance.isLocationServiceEnabled();
  }
  Stream<bool> getLocationServiceStream() {
    return MyPluginPlatform.instance.getLocationServiceStream();
  }
  Future<void> openLocationSettings() async {
    return MyPluginPlatform.instance.openLocationSettings();
  }



}


