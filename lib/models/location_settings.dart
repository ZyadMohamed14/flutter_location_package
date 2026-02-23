import '../enums/location_accuracy.dart';

class LocationSettings {
  final LocationAccuracy accuracy;
  final int intervalMs;           // how often to update in milliseconds
  final double distanceFilter;    // min meters moved before update

  const LocationSettings({
    this.accuracy = LocationAccuracy.best,
    this.intervalMs = 5000,
    this.distanceFilter = 0,
  });

  Map<String, dynamic> toMap() {
    return {
      'accuracy': accuracy.name,
      'intervalMs': intervalMs,
      'distanceFilter': distanceFilter,
    };
  }
}