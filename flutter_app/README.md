# TaskLink Flutter

El primer bloque incluye inicio de sesión con Firebase, verificación de cuenta y rol mediante
`GET /api/access` y consulta de tareas reales del estudiante con `GET /api/student/tasks`.
Desarrollado con el backend académico de TaskLink como referencia.

## Conectar y probar en Android

Desde la raíz del repositorio, inicia el backend como de costumbre. En otra terminal, ejecuta
los comandos siguientes con Flutter 3.50.1 o posterior y Firebase CLI instalados.
Si Firebase CLI aún no tiene una sesión, ejecuta `firebase login` una vez.

```powershell
cd flutter_app
flutter pub get
dart pub global activate flutterfire_cli
flutterfire configure --platforms=android
flutter run
```

Selecciona el proyecto Firebase que usa el backend de TaskLink. FlutterFire registra o selecciona
el cliente Android `pe.tasklink.mobile` y genera `lib/firebase_options.dart`. Esta aplicación usa
un identificador distinto para instalarse junto con la app Kotlin.

En el emulador Android se usa `http://10.0.2.2:8080/api/` de forma predeterminada. En un dispositivo
físico conectado por USB, reenvía el puerto del backend y establece la URL:

```powershell
adb reverse tcp:8080 tcp:8080
flutter run --dart-define=API_URL=http://127.0.0.1:8080/api/
```

Entra con una cuenta de estudiante ya verificada y matriculada. La lista muestra las tareas de sus
secciones. Para validar el estado de calificación se necesita la respuesta con el campo `graded`
del parche de reestructuración Android. Docente, tutor y administrador tienen una pantalla de
acceso como punto de partida para los siguientes bloques.

## Verificación local

```powershell
flutter analyze
flutter test
```

Para una compilación de lanzamiento, configura `API_URL` con la URL HTTPS del servidor y añade la
configuración de firma correspondiente.
