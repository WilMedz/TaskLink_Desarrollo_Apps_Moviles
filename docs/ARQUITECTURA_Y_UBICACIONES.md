# TaskLink: arquitectura, ubicaciones y despliegue

Guía de consulta del código presente en `flutter_app/`, `backend/` y `app/`. Los árboles omiten artefactos generados (`build`, `target`, `.gradle`, `.dart_tool`, `.kotlin`, cachés y salidas de compilación). Las referencias apuntan a rutas relativas y líneas verificadas.

## Arquitectura global

```text
Flutter / pe.tasklink.mobile
  Firebase Auth + Messaging
  TaskLinkApi / AcademicApi + caché SQLite (sqflite)
                 | HTTPS + Firebase ID token
                 v
Spring Boot / com.tasklink.backend
  Resource Server RS256 -> cuenta/rol/pertenencia académica
  JPA + Flyway -> H2 por defecto o PostgreSQL con perfil prod
  Firebase Admin -> aprovisionamiento y FCM

Android nativo independiente / com.example.tasklink
  Compose + pantallas XML -> ViewModels -> repositorios
  Retrofit / Firebase Auth / Room local
```

Flutter es el cliente móvil principal que usa la identidad `pe.tasklink.mobile`; su inicialización está en [main.dart](../flutter_app/lib/main.dart#L17). La API Spring Boot se inicia en [TasklinkBackendApplication.java](../backend/src/main/java/com/tasklink/backend/TasklinkBackendApplication.java#L1). `app/` es otro proyecto Android, separado del host Android que vive dentro de `flutter_app/android/`; utiliza `com.example.tasklink` y no se declara retirado.

## Árbol activo de directorios

```text
flutter_app/
  android/app/src/main/{kotlin,res}/       Host Android de Flutter
  assets/{branding,fonts}/
  lib/
    main.dart, firebase_options.dart
    src/{design_system,local,roles}/
    src/{auth_session,academic_api,models,role_shell,tasklink_api}.dart
  test/
backend/
  .mvn/wrapper/
  src/main/java/com/tasklink/backend/
    {account,academic,api,attendance,audit,dashboard,family,health,push,security}/
    academic/{files,material,schedule}/
  src/main/resources/
    db/{migration,postgresql}/
  src/test/java/com/tasklink/backend/{academic,migration}/
app/
  schemas/com.example.tasklink.data.local.room/
  src/main/java/com/example/tasklink/
    data/{local/room,location,model,remote,repository}/
    {domain,ui,util,viewmodel}/
  src/main/res/{drawable,layout,mipmap-*,values,values-night,xml}/
  src/{debug,main,test,androidTest}/
docs/
  FLUJO_Y_MANUAL_TASKLINK.md
  ARQUITECTURA_Y_UBICACIONES.md
  AUDITORIA_FINAL.md
```

El catálogo de versiones de `gradle/libs.versions.toml` corresponde al proyecto Android nativo; los plugins de Flutter se declaran por separado bajo `flutter_app/android/`.

## Flutter: rutas exactas de UI y funciones

| Función | Ubicación y comportamiento actual |
|---|---|
| Arranque, Firebase y API | [main.dart](../flutter_app/lib/main.dart#L17): `main()`, `TaskLinkApp`, inicialización Firebase y `API_URL`. [_SessionGate](../flutter_app/lib/main.dart#L104) restaura sesión, dirige al login o abre `RoleShell`. [_BrandStartup](../flutter_app/lib/main.dart#L234) escribe “TaskLink” carácter por carácter cada 85 ms y desvanece el subtítulo; conserva el progreso durante la inicialización y la restauración de sesión. |
| Login | [login_page.dart](../flutter_app/lib/src/login_page.dart#L7): correo, contraseña, mostrar/ocultar contraseña, iniciar sesión y reintentar sesión. No implementa Google Sign-In. |
| Sesión y roles | [auth_session.dart](../flutter_app/lib/src/auth_session.dart#L14): Firebase correo/contraseña, verificación, token y cierre; completa `AccessProfile.fullName` con el nombre de Firebase Auth cuando el endpoint no lo devuelve. [models.dart](../flutter_app/lib/src/models.dart#L27): `AppRole`, `AccessProfile` (UID, rol y nombre completo), estado y modelos de tareas. |
| Tema y marca | [app_theme.dart](../flutter_app/lib/src/design_system/app_theme.dart#L3), [components.dart](../flutter_app/lib/src/design_system/components.dart#L1), [brand_artwork.dart](../flutter_app/lib/src/design_system/brand_artwork.dart#L1). Inter y assets se registran en [pubspec.yaml](../flutter_app/pubspec.yaml#L1). |
| Navegación y perfil | [role_shell.dart](../flutter_app/lib/src/role_shell.dart#L176): destinos por rol y **Más**; perfil y mapa se abren desde ese destino, con acceso adicional al perfil en el encabezado. `RoleShell.initState` muestra una vez el SnackBar “Bienvenido: <nombre>” al crear el shell; prioriza nombre completo, luego usuario de correo y finalmente etiqueta del rol ([role_shell.dart](../flutter_app/lib/src/role_shell.dart#L78)). |
| Push FCM | [push_session.dart](../flutter_app/lib/src/push_session.dart#L7): permiso, token, rotación, vinculación y desvinculación. `RoleShell` procesa mensajes en primer plano, al abrir y al iniciar. |
| Mapa y GPS | [map_page.dart](../flutter_app/lib/src/map_page.dart#L19): consentimiento por UID en SharedPreferences, permisos y `getPositionStream` en primer plano. Muestra un marcador institucional; el centro predeterminado es el campus de Cajamarca (`-7.1714604, -78.5006754`) y puede sobrescribirse con `--dart-define`. No hay marcadores interiores estáticos. |
| API HTTP | [tasklink_api.dart](../flutter_app/lib/src/tasklink_api.dart#L25): URL base, bearer token, refresco una vez tras 401, JSON, `queryParameters`, carga/descarga y traducción de errores. [academic_api.dart](../flutter_app/lib/src/academic_api.dart#L1) agrega paginación y operaciones académicas. |
| Caché Flutter | [local_database.dart](../flutter_app/lib/src/local/local_database.dart#L10): SQLite `tasklink_local.db`, tabla `academic_cache` indexada por UID, rol y consulta. [academic_repository.dart](../flutter_app/lib/src/local/academic_repository.dart#L23) consulta primero el servidor y actualiza la caché; usa la copia local (máximo 24 h) solo ante fallo de conexión. No es CRUD local de actividades. |
| Administrador | [admin_pages.dart](../flutter_app/lib/src/roles/admin_pages.dart#L10): métricas y auditoría; [AdminUsers](../flutter_app/lib/src/roles/admin_pages.dart#L105): alta, edición, estado y eliminación de cuentas; catálogos, asignaciones, horarios, matrículas y vínculos se definen desde [AdminAcademic](../flutter_app/lib/src/roles/admin_pages.dart#L273). |
| Docente | [teacher_pages.dart](../flutter_app/lib/src/roles/teacher_pages.dart#L86): dashboard, cursos, tareas, entregas, notas, materiales, avisos enviados con sus respuestas y asistencia. [TeacherAttendance](../flutter_app/lib/src/roles/teacher_pages.dart#L513) envía `date=YYYY-MM-DD` a asistencia e incidencias. |
| Estudiante | [student_pages.dart](../flutter_app/lib/src/roles/student_pages.dart#L7): inicio, tareas con búsqueda/filtro, entrega y comprobante, cursos/materiales y notas. La tarjeta de material muestra nombre de archivo y curso; no filtra por curso ni expone sección por archivo. El comprobante no ofrece abrir/descargar el adjunto propio desde la UI. |
| Tutor | [tutor_pages.dart](../flutter_app/lib/src/roles/tutor_pages.dart#L63): selección de estudiante vinculado, dashboard, avisos con respuesta obligatoria al confirmar y justificaciones con evidencia. |
| Componentes de pantalla y archivos | [academic_widgets.dart](../flutter_app/lib/src/academic_widgets.dart#L184): `PageBody`, `DataPanel`, estados, formularios, `chooseFile()` (10 MiB) y `saveDownload()` mediante el selector del sistema. |

### Navegación inferior Flutter real

Los destinos son definidos en [RoleShell._tabs](../flutter_app/lib/src/role_shell.dart#L176):

| Rol | Barra inferior |
|---|---|
| Administrador | Inicio, Usuarios, Académico, Más |
| Docente | Inicio, Cursos, Asistencia, Horario, Más |
| Estudiante | Inicio, Tareas, Cursos, Más |
| Tutor | Inicio, Avisos, Solicitudes, Más |

No hay cinco pestañas iguales por rol; Mapa y Perfil no son pestañas independientes.

## Android nativo (`app/`, `com.example.tasklink`)

El módulo tiene acceso Firebase en `ui/auth/` y `LoginActivity`/XML; las pantallas funcionales están organizadas en `ui/{admin,guardian,location,navigation,profile,schedule,student,tasks,teacher,theme}`. La navegación Compose está en [TaskLinkNavigation.kt](../app/src/main/java/com/example/tasklink/ui/navigation/TaskLinkNavigation.kt#L57); existe además la vista XML [activity_login.xml](../app/src/main/res/layout/activity_login.xml).

La persistencia Room usa [TaskLinkDatabase.kt](../app/src/main/java/com/example/tasklink/data/local/room/TaskLinkDatabase.kt#L8), base `tasklink.db`, versión 3, con entidades de tareas, cursos, secciones y horarios y migraciones 1→2→3. Repositorios remotos/locales están bajo `data/repository/`. Geolocalización usa Fused Location Provider en `data/location/LocationManager.kt` y presenta estado desde `ui/location/`/`viewmodel/`. El código de [RoleHomeScreen.kt](../app/src/main/java/com/example/tasklink/ui/navigation/RoleHomeScreen.kt#L51) incluye horarios y actividades locales, además de accesos a Mi sección y mapa. Esta app es una implementación Android paralela; no debe confundirse con Flutter ni con su caché SQLite.

## Backend: controladores REST activos

Todas las rutas están bajo el contexto `/api`. Los métodos se expanden con `@RequestMapping` y constantes cuando aplica.

| Controlador | Métodos y rutas |
|---|---|
| `AccessController` | GET `/api/access` — [AccessController.java](../backend/src/main/java/com/tasklink/backend/account/AccessController.java#L19) |
| `MeController` | GET `/api/me` — [MeController.java](../backend/src/main/java/com/tasklink/backend/account/MeController.java#L13) |
| `AdminAccountsController` | GET, POST `/api/admin/accounts`; PUT, PATCH, DELETE `/api/admin/accounts/{uid}` — [AdminAccountsController.java](../backend/src/main/java/com/tasklink/backend/account/AdminAccountsController.java#L33) |
| `CourseController` | GET, POST `/api/admin/courses`; PUT, DELETE `/api/admin/courses/{courseId}` — [CourseController.java](../backend/src/main/java/com/tasklink/backend/academic/CourseController.java#L12) |
| `SchoolSectionController` | GET, POST `/api/admin/sections` — [SchoolSectionController.java](../backend/src/main/java/com/tasklink/backend/academic/SchoolSectionController.java#L12) |
| `TeachingAssignmentController` | GET, POST `/api/admin/teaching-assignments` — [TeachingAssignmentController.java](../backend/src/main/java/com/tasklink/backend/academic/TeachingAssignmentController.java#L13) |
| `StudentEnrollmentController` | GET, POST `/api/admin/student-enrollments` — [StudentEnrollmentController.java](../backend/src/main/java/com/tasklink/backend/academic/StudentEnrollmentController.java#L15) |
| `ClassScheduleController` | GET, POST `/api/admin/teaching-assignments/{assignmentId}/schedule`; PUT, DELETE `/api/admin/teaching-assignments/{assignmentId}/schedule/{slotId}`; GET `/api/teacher/schedule`; GET `/api/student/schedule` — [ClassScheduleController.java](../backend/src/main/java/com/tasklink/backend/academic/schedule/ClassScheduleController.java#L20) |
| `CourseMaterialController` | POST, GET `/api/teacher/teaching-assignments/{assignmentId}/materials`; DELETE `/api/teacher/teaching-assignments/{assignmentId}/materials/{materialId}`; GET `/api/student/materials`; GET `/api/student/materials/{materialId}/download` — [CourseMaterialController.java](../backend/src/main/java/com/tasklink/backend/academic/material/CourseMaterialController.java#L18) |
| `TeacherAssignmentsController` | GET `/api/teacher/assignments`; GET `/api/teacher/teaching-assignments/{assignmentId}/students` — [TeacherAssignmentsController.java](../backend/src/main/java/com/tasklink/backend/academic/TeacherAssignmentsController.java#L25) |
| `TeacherTasksController` | GET, POST `/api/teacher/tasks` — [TeacherTasksController.java](../backend/src/main/java/com/tasklink/backend/academic/TeacherTasksController.java#L17) |
| `TeacherTaskSubmissionsController` | GET `/api/teacher/tasks/{taskId}/submissions`; GET `/api/teacher/tasks/{taskId}/submissions/{submissionId}/attachment`; PUT, DELETE `/api/teacher/tasks/{taskId}/submissions/{submissionId}/grade` — [TeacherTaskSubmissionsController.java](../backend/src/main/java/com/tasklink/backend/academic/TeacherTaskSubmissionsController.java#L31) |
| `StudentSectionsController` | GET `/api/student/sections`; GET `/api/student/assignments` — [StudentSectionsController.java](../backend/src/main/java/com/tasklink/backend/academic/StudentSectionsController.java#L23) |
| `StudentTasksController` | GET `/api/student/tasks` — [StudentTasksController.java](../backend/src/main/java/com/tasklink/backend/academic/StudentTasksController.java#L18) |
| `StudentTaskSubmissionsController` | POST `/api/student/tasks/{taskId}/submissions` (JSON o multipart); GET `/api/student/tasks/{taskId}/submission`; GET `/api/student/tasks/{taskId}/submission/attachment` — [StudentTaskSubmissionsController.java](../backend/src/main/java/com/tasklink/backend/academic/StudentTaskSubmissionsController.java#L29) |
| `StudentGradesController` | GET `/api/student/grades` — [StudentGradesController.java](../backend/src/main/java/com/tasklink/backend/academic/StudentGradesController.java#L23) |
| `AttendanceController` | POST, GET `/api/teacher/teaching-assignments/{assignmentId}/attendance` (GET requiere `date=YYYY-MM-DD`); PUT, DELETE `/api/teacher/teaching-assignments/{assignmentId}/attendance/{id}`; GET `/api/student/attendance`; GET `/api/tutor/students/{studentUid}/attendance`; POST `/api/tutor/attendance/{id}/justification`; GET `/api/teacher/teaching-assignments/{assignmentId}/justifications`; GET `/api/teacher/teaching-assignments/{assignmentId}/attendance/{id}/justification/evidence`; PUT `/api/teacher/teaching-assignments/{assignmentId}/attendance/{id}/justification/approve` — [AttendanceController.java](../backend/src/main/java/com/tasklink/backend/attendance/AttendanceController.java#L24) |
| `IncidentController` | POST, GET `/api/teacher/teaching-assignments/{assignmentId}/incidents`; PUT, DELETE `/api/teacher/teaching-assignments/{assignmentId}/incidents/{id}`; GET `/api/admin/incidents`; GET `/api/tutor/students/{studentUid}/incidents` — [IncidentController.java](../backend/src/main/java/com/tasklink/backend/attendance/IncidentController.java#L20) |
| `AcademicDashboardController` | GET `/api/tutor/students/{studentUid}/dashboard`; GET `/api/admin/dashboard`; GET `/api/teacher/teaching-assignments/{assignmentId}/dashboard` — [AcademicDashboardController.java](../backend/src/main/java/com/tasklink/backend/dashboard/AcademicDashboardController.java#L18) |
| `AdminAuditController` | GET `/api/admin/audit-logs` — [AdminAuditController.java](../backend/src/main/java/com/tasklink/backend/audit/AdminAuditController.java#L20) |
| `GuardianController` | POST, GET `/api/admin/guardian-links`; DELETE `/api/admin/guardian-links/{id}`; GET `/api/tutor/students`; POST, GET `/api/teacher/teaching-assignments/{assignmentId}/guardian-notices`; GET `/api/tutor/notices`; PUT `/api/tutor/notices/{id}/read` (JSON obligatorio `guardianReply`) — [GuardianController.java](../backend/src/main/java/com/tasklink/backend/family/GuardianController.java#L22) |
| `HealthController` | GET `/api/health` — [HealthController.java](../backend/src/main/java/com/tasklink/backend/health/HealthController.java#L11) |
| `AcademicNotificationController` | PUT, DELETE `/api/devices`; GET `/api/notices` (`@RequestMapping("/api")`) — [AcademicNotificationController.java](../backend/src/main/java/com/tasklink/backend/push/AcademicNotificationController.java#L14) |

Las rutas requeridas por las pantallas de administración, estudiante y docente —incluido `/api/admin/teaching-assignments`, `/api/student/assignments` y `/api/teacher/teaching-assignments/{assignmentId}/students`— están implementadas y tienen pruebas de acceso.

## Seguridad, persistencia y demo

Firebase Auth emite el ID token que Flutter envía como Bearer. Spring valida firma RS256 con el JWK de Firebase, issuer, audiencia, `subject`, tiempos y `auth_time`: [FirebaseJwtConfig.java](../backend/src/main/java/com/tasklink/backend/security/FirebaseJwtConfig.java#L16) y [FirebaseClaimsValidator.java](../backend/src/main/java/com/tasklink/backend/security/FirebaseClaimsValidator.java#L11). [SecurityConfig.java](../backend/src/main/java/com/tasklink/backend/security/SecurityConfig.java#L17) aplica reglas stateless y deniega rutas no permitidas; la autorización por rol, cuenta y relación académica se verifica también a nivel de método/servicio.

Firebase Admin se activa si `app.firebase.service-account-file` no está vacío. El valor de entorno correspondiente es `FIREBASE_SERVICE_ACCOUNT` y debe ser una ruta a un JSON montado como archivo; valida que el proyecto de la cuenta coincida con `FIREBASE_PROJECT_ID`. Véanse [FirebaseAdminConfiguration.java](../backend/src/main/java/com/tasklink/backend/push/FirebaseAdminConfiguration.java#L20) y [application.properties](../backend/src/main/resources/application.properties#L1).

El esquema relacional enlaza cuentas, cursos, secciones, asignaciones, matrículas, tareas, entregas y archivos; también contiene horarios, asistencia, incidencias, justificaciones, materiales, vínculos familiares, avisos, dispositivos y auditoría. Hibernate valida el esquema; Flyway administra migraciones:

| Versión | Cambio principal |
|---|---|
| V1 | Esquema base de cuentas y flujo académico |
| V2 | Periodo escolar en secciones |
| V3 | Horarios, familia, asistencia, incidencias, materiales y auditoría |
| V4 | Fecha e índice de incidencias |
| V5 | Correo de cuentas, dispositivos push y avisos |
| V6 | Referencia auditada por UID para operaciones sobre cuentas |
| V7 | Respuesta del tutor y fecha de respuesta en avisos |

Hay conjuntos paralelos compatibles con H2 en `db/migration/` y PostgreSQL en `db/postgresql/`; ambos contienen V1–V7. V7 agrega `guardian_reply` y `replied_at`, ambos nullable para conservar avisos históricos: [migración H2](../backend/src/main/resources/db/migration/V7__add_guardian_notice_reply.sql#L1) y [migración PostgreSQL](../backend/src/main/resources/db/postgresql/V7__add_guardian_notice_reply.sql#L1).

El demo no es seed SQL: [DemoAcademicData.java](../backend/src/main/java/com/tasklink/backend/academic/DemoAcademicData.java#L20) es un `ApplicationRunner` condicionado a bootstrap y demo. Ambas banderas son false por defecto y se requieren UIDs configurados para cuentas activas docente/estudiante. No se crean cuentas Firebase de demo automáticamente.

## Versiones declaradas

Son versiones o restricciones tomadas de los manifiestos; los rangos `^` de Dart no son pins resueltos.

### Flutter

En [pubspec.yaml](../flutter_app/pubspec.yaml#L7): Dart `>=3.14.0 <4.0.0`, Flutter `>=3.50.1`; Firebase Core `^5.1.0`, Auth `^7.1.0`, Messaging `^17.1.0`, File Picker `^13.4.1`, Google Maps `^2.20.1`, Geolocator `^14.1.2`, Shared Preferences `^2.5.6`, HTTP `^1.5.0`, `material_ui` `^1.12.0`, sqflite `^2.4.6`, path `^1.9.1`, flutter_test, test `^1.26.3`, flutter_lints `^6.0.0` y sqflite_common_ffi `^2.4.7`.

El host Android de Flutter usa Java 17 y declara AGP `9.3.1`, Kotlin `2.4.20` y Google Services `4.4.4` en [settings.gradle.kts](../flutter_app/android/settings.gradle.kts#L15). El identificador de aplicación es `pe.tasklink.mobile` en [build.gradle.kts](../flutter_app/android/app/build.gradle.kts#L24).

### Backend

En [pom.xml](../backend/pom.xml#L5): Spring Boot parent `4.1.2`, Java `21`, artifact `com.tasklink:tasklink-backend:0.0.1-SNAPSHOT` y Firebase Admin `9.12.0`. Se declaran Spring Data JPA, Flyway, Security, Validation, WebMVC, H2 y PostgreSQL; las versiones no escritas individualmente las administra el parent.

### Android nativo

[libs.versions.toml](../gradle/libs.versions.toml#L1) declara AGP `9.4.1`, Kotlin `2.2.10`, KSP `2.2.10-2.0.2`, Room `2.8.4`, JUnit `4.13.2`, AndroidX test JUnit `1.1.5`, Espresso `3.5.1` y Google Services `4.4.4`. [app/build.gradle](../app/build.gradle#L7) fija compile SDK 37, min SDK 26, target SDK 37, Java 11, ViewBinding y Compose. Versiones explícitas adicionales incluyen Retrofit `3.0.0`, OkHttp logging `5.5.0`, Compose BOM `2025.08.01`, Navigation Compose `2.9.3`, Maps Compose `6.4.1`, Maps `19.0.0`, Play Services Location `21.3.0`, Firebase BOM `34.4.0` y Robolectric `4.16.1`.

## Configuración local Android, mapas y Firebase

- `flutter_app/android/local.properties` contiene la propiedad local opcional `tasklinkMapsApiKey`; [build.gradle.kts](../flutter_app/android/app/build.gradle.kts#L47) la carga como respaldo, después de la propiedad Gradle `-PtasklinkMapsApiKey` y la variable `TASKLINK_MAPS_API_KEY`, e inyecta el resultado en el placeholder del [AndroidManifest.xml](../flutter_app/android/app/src/main/AndroidManifest.xml#L10). No se incluye aquí el valor de ninguna clave.
- El Google Services plugin se aplica cuando existe `flutter_app/android/app/google-services.json`. El JSON local existente declara el paquete `pe.tasklink.mobile`. Mantenerlo sin credenciales privadas en control de versiones; confirmar que pertenece al proyecto Firebase esperado.
- La ubicación de la sede se puede sobrescribir con `--dart-define=TASKLINK_SCHOOL_LATITUDE=...` y `--dart-define=TASKLINK_SCHOOL_LONGITUDE=...`; si faltan o no son válidas, el centro y marcador predeterminados corresponden a la I.E.P. Rey Josías en Cajamarca (`-7.1714604, -78.5006754`). La clave Maps no fija por sí sola el campus.
- `API_URL` se inyecta al compilar; en debug el valor por defecto es `http://127.0.0.1:8080/api/`. Para teléfono físico por USB, iniciar backend y usar `adb reverse tcp:8080 tcp:8080`. En producción usar HTTPS.
- Para firma, [build.gradle.kts](../flutter_app/android/app/build.gradle.kts#L17) busca `flutter_app/android/key.properties`; contiene `keyAlias`, `keyPassword`, `storeFile` y `storePassword`. Mantener el archivo y el keystore fuera del repositorio. `storeFile` se resuelve respecto al proyecto Android `app` cuando se usa `file(...)`.

Comandos de compilación desde `flutter_app/`:

```powershell
flutter pub get
flutter analyze
flutter test
flutter build apk --release --dart-define=API_URL=https://<dominio>/api/
flutter build appbundle --release --dart-define=API_URL=https://<dominio>/api/
```

La compilación release requiere el keystore y `key.properties` adecuados. Verificar la firma con `apksigner`/`keytool` e instalar el APK en un dispositivo de prueba; no se afirma que la firma release se haya ejecutado en esta auditoría.

## Despliegue en Render / Docker

[backend/Dockerfile](../backend/Dockerfile#L1) compila con `maven:3.9-eclipse-temurin-21`, omite tests durante el build de imagen y ejecuta con `eclipse-temurin:21-jre`. Crea usuario no root `tasklink`, prepara `/app/data`, expone 8080 y tiene health check `/api/health` dirigido al puerto 8080. Si el proveedor asigna un `PORT` distinto, comprobar la compatibilidad del health check. La imagen Docker no se construyó como parte de esta revisión.

[application.properties](../backend/src/main/resources/application.properties#L1) habilita la inicialización lazy de Spring (`spring.main.lazy-initialization=true`), escucha en todas las interfaces (`server.address=0.0.0.0`) y usa `server.port=${PORT:8080}`. La inicialización lazy puede reducir el tiempo previo a que el servicio quede disponible en planes de baja CPU, aunque el tiempo final depende de la creación de los beans requeridos por cada petición. Por defecto usa H2 en `./data/tasklink`. Dado que el `WORKDIR` del contenedor es `/app`, el archivo queda bajo `/app/data`; para conservarlo en Render, montar un disco persistente en `/app/data`. El Dockerfile crea el directorio y asigna propiedad a `tasklink`.

Para PostgreSQL administrado, configurar `SPRING_PROFILES_ACTIVE=prod`, `TASKLINK_DATABASE_URL`, `TASKLINK_DB_USER` y `TASKLINK_DB_PASSWORD`. [application-prod.properties](../backend/src/main/resources/application-prod.properties#L1) activa el driver PostgreSQL y migraciones de `db/postgresql/`. El Dockerfile no activa el perfil automáticamente; no omitirlo si se pretende usar PostgreSQL.

Variables de entorno relevantes:

| Variable | Propósito |
|---|---|
| `PORT` | Puerto asignado por Render; fallback 8080 |
| `SPRING_PROFILES_ACTIVE` | `prod` para PostgreSQL |
| `TASKLINK_DATABASE_URL`, `TASKLINK_DB_USER`, `TASKLINK_DB_PASSWORD` | Conexión PostgreSQL en prod; el URL puede cambiar la conexión predeterminada H2 |
| `FIREBASE_PROJECT_ID` | Proyecto Firebase de Auth/FCM |
| `FIREBASE_SERVICE_ACCOUNT` | Ruta al JSON de servicio montado en el contenedor |
| `TASKLINK_BOOTSTRAP_ENABLED`, `TASKLINK_DEMO_ENABLED` | Activación explícita de bootstrap/datos demo; false por defecto |
| `TASKLINK_ADMIN_UID`, `TASKLINK_DOCENTE_UID`, `TASKLINK_ESTUDIANTE_UID`, `TASKLINK_TUTOR_UID` | UID para bootstrap inicial cuando se habilite |

En el Dashboard Render usar Dockerfile `backend/Dockerfile`, guardar la cuenta de servicio como secret file de solo lectura y asignar `FIREBASE_SERVICE_ACCOUNT` a la ruta montada. No poner claves ni passwords en los documentos o en el repositorio. La disponibilidad de FCM y de aprovisionamiento Firebase depende de esa cuenta.

Para PostgreSQL, generar respaldos custom con `pg_dump --format=custom` y validar `pg_restore` en una base aislada. Para salir de H2, detener el backend antes de copiar sus archivos; planificar la importación a una base PostgreSQL de ensayo, conservar claves y relaciones, y cotejar cantidades e integridad de adjuntos antes del corte. El procedimiento de migración de datos no se ejecutó ni se certifica en esta revisión.

## Pruebas existentes

### Backend (`backend/src/test`)

23 clases de prueba Java:

- Acceso y cuentas: [BackendAccessTest.java](../backend/src/test/java/com/tasklink/backend/BackendAccessTest.java), [FirebaseAccessTest.java](../backend/src/test/java/com/tasklink/backend/FirebaseAccessTest.java), [FirebaseTokenValidationTest.java](../backend/src/test/java/com/tasklink/backend/FirebaseTokenValidationTest.java), [AccountAccessPersistenceTest.java](../backend/src/test/java/com/tasklink/backend/AccountAccessPersistenceTest.java), [AccountProvisioningServiceTest.java](../backend/src/test/java/com/tasklink/backend/AccountProvisioningServiceTest.java), [AdminAccountsAccessTest.java](../backend/src/test/java/com/tasklink/backend/AdminAccountsAccessTest.java), [AdminAccountsUpdateTest.java](../backend/src/test/java/com/tasklink/backend/AdminAccountsUpdateTest.java), [AdminAccountsDeletionTest.java](../backend/src/test/java/com/tasklink/backend/AdminAccountsDeletionTest.java).
- Catálogos, asignación y matrícula: [SchoolSectionAccessTest.java](../backend/src/test/java/com/tasklink/backend/SchoolSectionAccessTest.java), [TeachingAssignmentsAccessTest.java](../backend/src/test/java/com/tasklink/backend/TeachingAssignmentsAccessTest.java), [StudentEnrollmentAccessTest.java](../backend/src/test/java/com/tasklink/backend/StudentEnrollmentAccessTest.java), [StudentSectionsAccessTest.java](../backend/src/test/java/com/tasklink/backend/StudentSectionsAccessTest.java), [TeacherAssignmentsAccessTest.java](../backend/src/test/java/com/tasklink/backend/TeacherAssignmentsAccessTest.java).
- Académico y persistencia: [AcademicContractsAccessTest.java](../backend/src/test/java/com/tasklink/backend/academic/AcademicContractsAccessTest.java), [AcademicDomainPersistenceTest.java](../backend/src/test/java/com/tasklink/backend/academic/AcademicDomainPersistenceTest.java), [ClassScheduleAccessTest.java](../backend/src/test/java/com/tasklink/backend/academic/ClassScheduleAccessTest.java), [CourseServiceTest.java](../backend/src/test/java/com/tasklink/backend/academic/CourseServiceTest.java).
- Tareas, entregas, demo y migración: [StudentTasksAccessTest.java](../backend/src/test/java/com/tasklink/backend/academic/StudentTasksAccessTest.java), [TeacherTasksAccessTest.java](../backend/src/test/java/com/tasklink/backend/academic/TeacherTasksAccessTest.java), [TeacherTaskSubmissionsAccessTest.java](../backend/src/test/java/com/tasklink/backend/academic/TeacherTaskSubmissionsAccessTest.java), [DemoAcademicDataTest.java](../backend/src/test/java/com/tasklink/backend/academic/DemoAcademicDataTest.java), [LegacyAcademicSchemaMigrationTest.java](../backend/src/test/java/com/tasklink/backend/migration/LegacyAcademicSchemaMigrationTest.java), [TasklinkBackendApplicationTests.java](../backend/src/test/java/com/tasklink/backend/TasklinkBackendApplicationTests.java).

### Flutter (`flutter_app/test`)

Tres archivos: [tasklink_api_test.dart](../flutter_app/test/tasklink_api_test.dart), [academic_repository_test.dart](../flutter_app/test/academic_repository_test.dart) y [design_system_test.dart](../flutter_app/test/design_system_test.dart).

### Android nativo (`app/src/test` y `app/src/androidTest`)

14 suites locales: [TaskDatabaseTest.kt](../app/src/test/java/com/example/tasklink/data/local/room/TaskDatabaseTest.kt), [PreferencesRepositoryTest.kt](../app/src/test/java/com/example/tasklink/data/repository/PreferencesRepositoryTest.kt), [RetrofitTareaRepositoryTest.kt](../app/src/test/java/com/example/tasklink/data/repository/RetrofitTareaRepositoryTest.kt), [ScheduleValidatorTest.kt](../app/src/test/java/com/example/tasklink/domain/ScheduleValidatorTest.kt), [TaskFiltersTest.kt](../app/src/test/java/com/example/tasklink/domain/TaskFiltersTest.kt), [AppDestinationTest.kt](../app/src/test/java/com/example/tasklink/ui/navigation/AppDestinationTest.kt), [AppRoleTest.kt](../app/src/test/java/com/example/tasklink/util/AppRoleTest.kt), [AdminStudentEnrollmentsViewModelTest.kt](../app/src/test/java/com/example/tasklink/viewmodel/AdminStudentEnrollmentsViewModelTest.kt), [FirebaseAuthViewModelTest.kt](../app/src/test/java/com/example/tasklink/viewmodel/FirebaseAuthViewModelTest.kt), [LocationViewModelTest.kt](../app/src/test/java/com/example/tasklink/viewmodel/LocationViewModelTest.kt), [ScheduleViewModelTest.kt](../app/src/test/java/com/example/tasklink/viewmodel/ScheduleViewModelTest.kt), [TareaCrudViewModelTest.kt](../app/src/test/java/com/example/tasklink/viewmodel/TareaCrudViewModelTest.kt), [TasksViewModelTest.kt](../app/src/test/java/com/example/tasklink/viewmodel/TasksViewModelTest.kt) y [ExampleUnitTest.java](../app/src/test/java/com/example/tasklink/ExampleUnitTest.java). Hay una prueba instrumentada: [ExampleInstrumentedTest.java](../app/src/androidTest/java/com/example/tasklink/ExampleInstrumentedTest.java).

Los resultados observados y los hallazgos de análisis estático se consignan en [AUDITORIA_FINAL.md](./AUDITORIA_FINAL.md). La existencia de tests no equivale a cobertura de líneas.
