# TaskLink Flutter

Cliente Android de TaskLink con Firebase Auth y acceso al backend académico. Cada rol tiene cinco pestañas, incluido el mapa y el perfil.

## Iniciar en Android

Si aplicaste `TaskLink-reestructuracion-android.patch` y `TaskLink-Flutter-01.patch`, aplica el parche de los módulos sobre esa base. Conserva tu `lib/firebase_options.dart` configurado. Para una instalación nueva, ejecuta `flutterfire configure --platforms=android` en `flutter_app` y selecciona el mismo proyecto Firebase del backend. El identificador Flutter es `pe.tasklink.mobile`.

Inicia el backend desde `backend/` con `./mvnw.cmd spring-boot:run`. La migración `V5` se aplica al arrancar con Flyway habilitado.

Para abrir la app en un teléfono conectado por USB, ejecuta en otra terminal desde la raíz:

```powershell
$env:Path = "C:\flutter_windows_3.50.1-stable\flutter\bin;$env:Path"
adb reverse tcp:8080 tcp:8080
cd flutter_app
flutter pub get
flutter run --dart-define=API_URL=http://127.0.0.1:8080/api/
```

Para el emulador Android basta `flutter run`. La URL predeterminada es `http://10.0.2.2:8080/api/`. Una compilación de lanzamiento requiere una URL HTTPS para el backend y una configuración de firma.

## Mapa

Habilita Maps SDK for Android y restringe su clave al paquete `pe.tasklink.mobile` con la huella SHA-1 de la firma que usará la instalación. Configura la variable de PowerShell `TASKLINK_MAPS_API_KEY` antes de compilar. También puedes usar la propiedad Gradle `tasklinkMapsApiKey` en tu configuración local.

El mapa incluye puntos de referencia de demostración. La ubicación del dispositivo se activa desde la pestaña Mapa, con un permiso que se puede revocar desde la app o desde Android.

## Push y alta de cuentas

Para que Android reciba notificaciones con la app cerrada, coloca el `google-services.json` del cliente `pe.tasklink.mobile` en `flutter_app/android/app/` si FlutterFire aún no lo generó.

En la terminal del backend, configura `FIREBASE_SERVICE_ACCOUNT` con la ruta al archivo JSON de una cuenta de servicio del mismo proyecto que `FIREBASE_PROJECT_ID`. La cuenta necesita permisos de envío de Firebase Cloud Messaging y de gestión de usuarios de Firebase Authentication. Mantén el JSON fuera del repositorio. Reinicia el backend para cargar la variable.

Al iniciar sesión, acepta las notificaciones de Android en cada dispositivo de prueba. En **Perfil** puedes reintentar el registro. Los eventos se guardan en TaskLink y se muestran en las pantallas correspondientes aunque no haya un dispositivo registrado para recibir el push. El alta de correos nuevos crea la cuenta de Firebase y su rol. En el primer inicio con esa cuenta, TaskLink envía por correo el enlace de verificación.

## Prueba de extremo a extremo

1. En **Admin → Usuarios**, comprueba las cuentas activas y sus nombres. En **Académico**, crea el curso y la sección, asigna al docente, matricula al estudiante, vincúlalo al tutor y crea el horario oficial.
2. En **Docente → Mis Cursos**, publica una tarea y sube material. Como estudiante, comprueba horario, bandeja y descarga, y entrega la tarea con una foto o un PDF. Califica la entrega desde la cuenta docente y confirma la notificación del estudiante.
3. En **Docente → Asistencia**, registra una falta y una incidencia. Como tutor, comprueba el aviso de la incidencia y envía evidencia de la falta. Revisa el push del docente, aprueba la evidencia y verifica el estado **Justificada** en el dashboard del tutor.
4. Envía un aviso al tutor desde **Mis Cursos**. Confirma lectura en **Tutor → Avisos**. Edita una nota, asistencia o incidencia con motivo y comprueba el registro en **Admin → Auditoría**.
5. Abre **Mapa** desde cada rol y prueba la ubicación con permiso concedido y denegado.

Para la verificación local de Dart, ejecuta `flutter analyze` y `dart test` en `flutter_app`.
