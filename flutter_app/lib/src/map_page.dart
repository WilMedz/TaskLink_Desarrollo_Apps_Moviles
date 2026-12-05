import 'dart:async';

import 'package:flutter/services.dart';
import 'package:geolocator/geolocator.dart';
import 'package:google_maps_flutter/google_maps_flutter.dart';
import 'package:material_ui/material_ui.dart';
import 'package:shared_preferences/shared_preferences.dart';

class MapPage extends StatefulWidget {
  const MapPage({required this.uid, super.key});
  final String uid;
  @override
  State<MapPage> createState() => _MapPageState();
}

class _MapPageState extends State<MapPage> with WidgetsBindingObserver {
  static const _platform = MethodChannel('pe.tasklink.mobile/maps');
  static const _center = LatLng(-7.1714604, -78.5006754);
  // Approximate indoor reference points around the user-provided campus pin.
  static final _places = {
    const Marker(
      markerId: MarkerId('aula'),
      position: LatLng(-7.1713804, -78.5007754),
      infoWindow: InfoWindow(title: 'Aula 301'),
    ),
    const Marker(
      markerId: MarkerId('laboratorio'),
      position: LatLng(-7.1715104, -78.5005554),
      infoWindow: InfoWindow(title: 'Laboratorio de Sistemas'),
    ),
    const Marker(
      markerId: MarkerId('biblioteca'),
      position: LatLng(-7.1715804, -78.5007254),
      infoWindow: InfoWindow(title: 'Biblioteca Central'),
    ),
  };

  final _preferences = SharedPreferencesAsync();
  StreamSubscription<Position>? _location;
  GoogleMapController? _controller;
  Position? _position;
  bool _consent = false;
  bool _foreground = true;
  bool _ready = false;
  bool _mapsConfigured = false;
  bool _granted = false;
  String? _error;
  int _refresh = 0;
  String get _consentKey => 'location_consent_${widget.uid}';

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    unawaited(_loadPreferences());
  }

  Future<void> _loadPreferences() async {
    try {
      final consent = await _preferences.getBool(_consentKey) ?? false;
      final configured =
          await _platform.invokeMethod<bool>('configured') ?? false;
      if (!mounted) return;
      setState(() {
        _consent = consent;
        _mapsConfigured = configured;
        _ready = true;
      });
      await _sync();
    } on Exception {
      if (mounted) {
        setState(() {
          _ready = true;
          _error = 'No se pudo cargar el mapa.';
        });
      }
    }
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    _foreground = state == AppLifecycleState.resumed;
    unawaited(_sync());
  }

  Future<void> _sync({bool request = false}) async {
    final refresh = ++_refresh;
    final previous = _location;
    _location = null;
    await previous?.cancel();
    if (!mounted || refresh != _refresh) return;
    if (!_ready || !_mapsConfigured || !_foreground || !_consent) {
      setState(() {
        _granted = false;
        _position = null;
        _error = null;
      });
      return;
    }
    try {
      var permission = await Geolocator.checkPermission();
      if (request && permission == LocationPermission.denied) {
        permission = await Geolocator.requestPermission();
      }
      final granted =
          permission == LocationPermission.always ||
          permission == LocationPermission.whileInUse;
      final enabled = granted && await Geolocator.isLocationServiceEnabled();
      if (!mounted || refresh != _refresh) return;
      setState(() {
        _granted = enabled;
        _position = null;
        _error = switch (permission) {
          LocationPermission.deniedForever =>
            'Activa el permiso de ubicación en Ajustes.',
          LocationPermission.denied =>
            'Autoriza la ubicación para centrar el mapa en tu posición.',
          _ when !enabled => 'Activa la ubicación del dispositivo.',
          _ => null,
        };
      });
      if (!enabled) return;
      _location =
          Geolocator.getPositionStream(
            locationSettings: const LocationSettings(
              accuracy: LocationAccuracy.medium,
              distanceFilter: 10,
            ),
          ).listen(
            (position) {
              if (mounted && refresh == _refresh) {
                setState(() => _position = position);
              }
            },
            onError: (Object error) {
              if (mounted && refresh == _refresh) {
                setState(() {
                  _granted = false;
                  _position = null;
                  _error = 'No se pudo obtener la ubicación.';
                });
              }
            },
          );
    } on Exception {
      if (mounted && refresh == _refresh) {
        setState(() {
          _granted = false;
          _position = null;
          _error = 'No se pudo comprobar el permiso de ubicación.';
        });
      }
    }
  }

  Future<void> _setConsent(bool enabled) async {
    setState(() => _consent = enabled);
    unawaited(_sync(request: enabled));
    try {
      await _preferences.setBool(_consentKey, enabled);
    } on Exception {
      if (mounted) {
        setState(
          () => _error = 'No se pudo guardar la preferencia de ubicación.',
        );
      }
    }
  }

  @override
  void dispose() {
    _refresh++;
    unawaited(_location?.cancel());
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    if (!_ready) return const Center(child: CircularProgressIndicator());
    if (!_mapsConfigured) {
      return Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Text(
            _error ?? 'Configura la clave de Google Maps en Android para abrir el mapa.',
            textAlign: TextAlign.center,
          ),
        ),
      );
    }
    final position = _position;
    return Stack(
      children: [
        Positioned.fill(
          child: GoogleMap(
            initialCameraPosition: const CameraPosition(
              target: _center,
              zoom: 15,
            ),
            onMapCreated: (controller) => _controller = controller,
            markers: _places,
            myLocationEnabled: _consent && _granted && _foreground,
            myLocationButtonEnabled: false,
          ),
        ),
        Positioned(
          top: 8,
          left: 12,
          right: 12,
          child: SafeArea(
            bottom: false,
            child: Card(
              elevation: 5,
              shadowColor: Colors.black26,
              shape: RoundedRectangleBorder(
                borderRadius: BorderRadius.circular(20),
              ),
              clipBehavior: Clip.antiAlias,
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  SwitchListTile.adaptive(
                    title: const Text('Mostrar mi ubicación'),
                    subtitle: const Text(
                      'Tu posición solo se usa en el mapa mientras lo tengas abierto.',
                    ),
                    value: _consent,
                    onChanged: _setConsent,
                  ),
                  if (_error != null)
                    Padding(
                      padding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            _error!,
                            style: TextStyle(
                              color: Theme.of(context).colorScheme.error,
                            ),
                          ),
                          Wrap(
                            spacing: 4,
                            children: [
                              TextButton(
                                onPressed: () => _sync(request: true),
                                child: const Text('Reintentar'),
                              ),
                              TextButton(
                                onPressed: Geolocator.openAppSettings,
                                child: const Text('Ajustes de la app'),
                              ),
                              TextButton(
                                onPressed: Geolocator.openLocationSettings,
                                child: const Text('Ajustes de ubicación'),
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                ],
              ),
            ),
          ),
        ),
        if (position != null && _consent && _granted && _foreground)
          Positioned(
            left: 16,
            bottom: 16,
            child: SafeArea(
              top: false,
              child: FloatingActionButton.extended(
                onPressed: () => _controller?.animateCamera(
                  CameraUpdate.newLatLngZoom(
                    LatLng(position.latitude, position.longitude),
                    16,
                  ),
                ),
                icon: const Icon(Icons.my_location),
                label: const Text('Centrar ubicación'),
              ),
            ),
          ),
      ],
    );
  }
}
