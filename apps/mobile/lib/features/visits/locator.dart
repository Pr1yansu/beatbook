import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:geolocator/geolocator.dart';

typedef Place = ({double latitude, double longitude, double accuracyMetres});

/// Finds the phone once, at check-in. Nothing follows the rep between visits.
final locatorProvider = Provider<Future<Place?> Function()>((ref) => _findPhone);

/// Null if the rep said no, location is off, or there was no fix in time.
Future<Place?> _findPhone() async {
  try {
    if (!await Geolocator.isLocationServiceEnabled()) {
      return null;
    }
    var permission = await Geolocator.checkPermission();
    if (permission == LocationPermission.denied) {
      permission = await Geolocator.requestPermission();
    }
    if (permission == LocationPermission.denied || permission == LocationPermission.deniedForever) {
      return null;
    }
    final position = await Geolocator.getCurrentPosition(
      locationSettings: AndroidSettings(
        // Google's location service can interrupt check-in with a consent screen. Android's own never does.
        forceLocationManager: true,
        timeLimit: const Duration(seconds: 20),
      ),
    );
    return (latitude: position.latitude, longitude: position.longitude, accuracyMetres: position.accuracy);
  } on Exception {
    return null;
  }
}
