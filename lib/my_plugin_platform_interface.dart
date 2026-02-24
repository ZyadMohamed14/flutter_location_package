import 'package:plugin_platform_interface/plugin_platform_interface.dart';

import 'enums/location_permission.dart';
import 'models/location_settings.dart';
import 'models/position.dart';
import 'my_plugin.dart';
import 'my_plugin_method_channel.dart';

abstract class MyPluginPlatform extends PlatformInterface {
  /// Constructs a MyPluginPlatform.
  MyPluginPlatform() : super(token: _token);

  static final Object _token = Object();

  static MyPluginPlatform _instance = MethodChannelMyPlugin();

  /// The default instance of [MyPluginPlatform] to use.
  ///
  /// Defaults to [MethodChannelMyPlugin].
  static MyPluginPlatform get instance => _instance;

  /// Platform-specific implementations should set this with their own
  /// platform-specific class that extends [MyPluginPlatform] when
  /// they register themselves.
  static set instance(MyPluginPlatform instance) {
    PlatformInterface.verifyToken(instance, _token);
    _instance = instance;
  }


  // permissions — typed enum now
  Future<LocationPermission> checkPermission();
  Future<LocationPermission> requestPermission();

  // location — same but Position is now imported from src/
  Future<Position?> getCurrentPosition();
  Future<Position?> getLastKnownPosition();
  Stream<Position> getPositionStream({LocationSettings? settings});

  // service status
  Future<bool> isLocationServiceEnabled();
  Stream<bool> getLocationServiceStream();
  Future<void> openLocationSettings();
}

