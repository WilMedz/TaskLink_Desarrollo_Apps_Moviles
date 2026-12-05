import 'dart:async';

import 'package:flutter/services.dart';
import 'package:geolocator/geolocator.dart';
import 'package:google_maps_flutter/google_maps_flutter.dart';
import 'package:material_ui/material_ui.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'academic_widgets.dart';
import 'design_system/components.dart';

class MapPage extends StatefulWidget {
  const MapPage(this.uid, {super.key});
  final String uid;
  @override
  State<MapPage> createState() => _MapPageState();
}

class _MapPageState extends State<MapPage> with WidgetsBindingObserver {
  static const _platform = MethodChannel('pe.tasklink.mobile/maps');
  static const _defaultCenter = LatLng(-12.046374, -77.042793);
  static const _schoolName = String.fromEnvironment(
    'TASKLINK_SCHOOL_NAME',
    defaultValue: 'Institución Educativa Rey Josías',
  );
  static final _schoolLocation = _configuredLocation();

  static LatLng? _configuredLocation() {
    final latitude = double.tryParse(
      const String.fromEnvironment('TASKLINK_SCHOOL_LATITUDE'),
    );
    final longitude = double.tryParse(
      const String.fromEnvironment('TASKLINK_SCHOOL_LONGITUDE'),
    );
    if (latitude == null ||
        longitude == null ||
        !latitude.isFinite ||
        !longitude.isFinite ||
        latitude.abs() > 90 ||
        longitude.abs() > 180) {
      return null;
    }
    return LatLng(latitude, longitude);
  }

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
    const header = WorkspaceHeader(
      'Ubicación del colegio',
      subtitle: 'Institución Educativa Rey Josías',
      icon: Icons.location_on_outlined,
    );
    if (!_mapsConfigured) {
      return PageBody([
        header,
        FeedbackPanel(
          _error ?? 'El mapa estará disponible cuando la institución configure el servicio cartográfico.',
          icon: Icons.map_outlined,
        ),
      ]);
    }
    final position = _position;
    return PageBody([
      header,
      Card(
        child: SwitchListTile(
          title: const Text('Mostrar mi ubicación'),
          subtitle: const Text(
            'Tu posición solo se usa en el mapa mientras lo tengas abierto.',
          ),
          value: _consent,
          onChanged: _setConsent,
        ),
      ),
      if (_error != null)
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: 16),
          child: Column(
            children: [
              FeedbackPanel(_error!, icon: Icons.location_disabled_outlined),
              Wrap(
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
      if (position != null)
        TextButton.icon(
          onPressed: () => _controller?.animateCamera(
            CameraUpdate.newLatLngZoom(
              LatLng(position.latitude, position.longitude),
              16,
            ),
          ),
          label: const Text('Centrar en mi ubicación'),
          icon: const Icon(Icons.my_location),
        ),
      if (_schoolLocation == null)
        const FeedbackPanel(
          'Las coordenadas de la sede todavía no están configuradas.',
          icon: Icons.info_outline,
        ),
      SizedBox(
        height:
            MediaQuery.sizeOf(context).height.clamp(300, 540).toDouble() * .72,
        child: Card(
          clipBehavior: Clip.antiAlias,
          child: GoogleMap(
            initialCameraPosition: CameraPosition(
              target: _schoolLocation ?? _defaultCenter,
              zoom: 15,
            ),
            onMapCreated: (controller) => _controller = controller,
            markers: {
              if (_schoolLocation case final location?)
                Marker(
                  markerId: const MarkerId('school'),
                  position: location,
                  infoWindow: const InfoWindow(title: _schoolName),
                ),
            },
            myLocationEnabled: _consent && _granted && _foreground,
            myLocationButtonEnabled: false,
          ),
        ),
      ),
    ]);
  }
}
