class Position {
  final double latitude;
  final double longitude;
  final double accuracy;
  final double altitude;
  final double speed;
  final double bearing;
  final double timestamp;

  Position({
    required this.latitude,
    required this.longitude,
    required this.accuracy,
    required this.altitude,
    required this.speed,
    required this.bearing,
    required this.timestamp,
  });

  // Factory constructor — builds Position from the Map that came from Kotlin
  factory Position.fromMap(Map<dynamic, dynamic> map) {
    return Position(
      latitude: map['latitude'],
      longitude: map['longitude'],
      accuracy: map['accuracy'],
      altitude: map['altitude'],
      speed: map['speed'],
      bearing: map['bearing'],
      timestamp: map['timestamp'],
    );
  }

  @override
  String toString() {
    return 'lat: $latitude, lng: $longitude, accuracy: ${accuracy}m';
  }
}