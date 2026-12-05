# Revision tecnica del proyecto

Radiografia del codigo presente en `flutter_app/`, `backend/` y `app/`. Las versiones se expresan como estan declaradas en los manifiestos; un rango caret de pubspec no equivale a una version resuelta exacta.

## Arquitectura global

```text
Flutter / pe.tasklink.mobile
  Firebase Auth + Firebase Messaging
  TaskLinkApi / AcademicApi (HTTPS + Bearer ID token)
                 |
                 v
Spring Boot / com.tasklink.backend
  Resource Server -> valida JWT Firebase -> autorizacion por cuenta/rol
  JPA + Flyway -> H2 por defecto (configurable por TASKLINK_DATABASE_URL)
  Firebase Admin -> creacion de cuentas y envio de FCM

Android nativo independiente / com.example.tasklink
  Compose y vistas XML -> ViewModels -> repositorios
  Retrofit + Firebase Auth + Room local (tareas, catalogo, horario)
```

El punto de entrada Flutter esta en [`flutter_app/lib/main.dart`](../flutter_app/lib/main.dart#L13); el cliente construye el API y autentica con Firebase antes de abrir `RoleShell`. El backend Spring Boot arranca desde [`TasklinkBackendApplication.java`](../backend/src/main/java/com/tasklink/backend/TasklinkBackendApplication.java#L1). El modulo Gradle raiz incluye `app/`, que contiene otra app Android, UI y repositorios; la configuracion Flutter define por separado el identificador `pe.tasklink.mobile` en [`flutter_app/android/app/build.gradle.kts`](../flutter_app/android/app/build.gradle.kts#L12-L25). El paquete nativo es `com.example.tasklink` en [`app/build.gradle`](../app/build.gradle#L1-L24).

El cliente Flutter consume el backend para el flujo academico, tareas, cuentas, agenda, materiales y familia. El modulo nativo mantiene una alternativa con UI Compose/XML, persistencia local y un conjunto de repositorios remotos/locales. La presencia de dos clientes significa que algunos recorridos (por ejemplo tareas/horarios locales y seleccion de seccion al matricular) estan implementados en `app/` pero no en `flutter_app/`; el repo no contiene una marca de retiro del cliente nativo.

## Stack y dependencias declaradas

### Flutter

En [`flutter_app/pubspec.yaml`](../flutter_app/pubspec.yaml#L7-L28):

| Componente | Declaracion |
|---|---|
| Dart SDK | `>=3.14.0 <4.0.0` |
| Flutter SDK | `>=3.50.1` |
| Firebase Core / Auth / Messaging | `^5.1.0` / `^7.1.0` / `^17.1.0` |
| File Picker | `^13.4.1` |
| Google Maps Flutter | `^2.20.1` |
| Geolocator | `^14.1.2` |
| Shared Preferences | `^2.5.6` |
| HTTP | `^1.5.0` |
| Material UI | `^1.12.0` |
| Test / flutter_lints | `^1.26.3` / `^6.0.0` |

Los valores con `^` son restricciones compatibles, no pins exactos. El proyecto Flutter fija Android host a Java 17 y define plugins AGP `9.3.1`, Kotlin `2.4.20`, Google Services `4.4.4` en [`flutter_app/android/settings.gradle.kts`](../flutter_app/android/settings.gradle.kts#L1-L24). El manifiesto de paquete Flutter fija version `0.1.0+1` en `pubspec.yaml` L1-L4.

### Backend

En [`backend/pom.xml`](../backend/pom.xml#L5-L37):

| Componente | Version declarada |
|---|---|
| Java | 21 (`java.version`) |
| Spring Boot parent | 4.1.2 |
| Firebase Admin SDK | 9.12.0 |
| Artifact backend | `com.tasklink:tasklink-backend:0.0.1-SNAPSHOT` |
| Persistencia/migraciones | Spring Data JPA y Spring Boot Flyway starter |
| Seguridad/REST/validacion | Spring Boot Security, WebMVC y Validation |
| BD de runtime declarada | H2 |
| Tests | starters Spring Data JPA, Security, Validation y WebMVC test |

Las versiones de Spring starters y H2 no se declaran de manera individual en el POM; son administradas por el parent y no se reportan aqui como pins obtenidos de ese archivo.

### Android nativo

[`gradle/libs.versions.toml`](../gradle/libs.versions.toml#L1-L20) declara AGP `9.4.1`, JUnit `4.13.2`, AndroidX test JUnit `1.1.5`, Espresso `3.5.1`, AppCompat `1.6.1`, Material `1.10.0`, Activity KTX `1.8.0`, ConstraintLayout `2.1.4`, Kotlin `2.2.10`, KSP `2.2.10-2.0.2`, Room `2.8.4` y Google Services `4.4.4`.

[`app/build.gradle`](../app/build.gradle#L7-L43) fija namespace/applicationId `com.example.tasklink`, `compileSdk 37`, `minSdk 26`, `targetSdk 37`, Java source/target 11, ViewBinding y Compose. Dependencias con version explicita observadas en ese archivo: Retrofit/converter Gson `3.0.0`, OkHttp logging `5.5.0`, Security Crypto `1.1.0-alpha06`, Compose BOM `2025.08.01`, Activity Compose `1.10.1`, Navigation Compose `2.9.3`, Lifecycle ViewModel/LiveData `2.11.0`, DataStore `1.1.7`, coroutines `1.10.2`, Robolectric `4.16.1`, Maps Compose `6.4.1`, Google Maps `19.0.0`, Play Services Location `21.3.0`, Firebase BOM `34.4.0` (L60-L109). Las versiones Compose Material3/UI se importan desde el BOM y no estan fijadas individualmente.

## Autenticacion, autorizacion y notificaciones

1. Flutter inicia Firebase y autentica por correo/contrasena; recarga usuario y exige correo verificado antes de solicitar acceso (`AuthSession`, [`auth_session.dart`](../flutter_app/lib/src/auth_session.dart#L21), L33-L74).
2. El cliente envia Firebase ID token como `Authorization: Bearer ...`; ante 401 renueva el token una vez (`TaskLinkApi`, [`tasklink_api.dart`](../flutter_app/lib/src/tasklink_api.dart#L129), L148-L175).
3. Spring Resource Server verifica firma Firebase con JWK y algoritmo RS256; `FirebaseJwtConfig` valida emisor y claims de proyecto. Ver [`FirebaseJwtConfig.java`](../backend/src/main/java/com/tasklink/backend/security/FirebaseJwtConfig.java#L16-L45) y [`FirebaseClaimsValidator.java`](../backend/src/main/java/com/tasklink/backend/security/FirebaseClaimsValidator.java#L20-L67).
4. `SecurityConfig` es stateless, deja publico solo GET `/api/health`, deniega rutas no habilitadas; la autorizacion de rol/cuenta se apoya en `@EnableMethodSecurity`, `AccountAuthorization` y los controladores. Ver [`SecurityConfig.java`](../backend/src/main/java/com/tasklink/backend/security/SecurityConfig.java#L14-L119).
5. Firebase Admin se configura para cuentas del servidor y envio de FCM. Flutter guarda tokens asociados a la sesion, escucha rotaciones y desvincula en logout; las notificaciones son funcionales en el codigo, no una funcion solo prevista. Ver [`FirebaseAdminConfiguration.java`](../backend/src/main/java/com/tasklink/backend/push/FirebaseAdminConfiguration.java#L20-L40), [`AcademicPushDispatcher.java`](../backend/src/main/java/com/tasklink/backend/push/AcademicPushDispatcher.java#L26-L80), [`push_session.dart`](../flutter_app/lib/src/push_session.dart#L20-L72).

Flutter no implementa autenticacion Google en el codigo examinado. El backend incluye aprovisionamiento por Firebase Admin, pero el alta de una cuenta en Firebase exige credenciales de servicio; el alta y el bootstrap academico no deben confundirse con usuarios demo de Firebase creados automaticamente.

## Datos, persistencia y migraciones

El backend por defecto persiste H2 en `./data/tasklink`; se puede cambiar con `TASKLINK_DATABASE_URL`. Flyway ejecuta migraciones, baseline en version 0, y Hibernate valida el esquema (`ddl-auto=validate`): [`application.properties`](../backend/src/main/resources/application.properties#L1-L26).

| Migracion | Cambios principales |
|---|---|
| V1 | Adopta/crea `user_accounts`, `courses`, `school_sections`, `teaching_assignments`, `student_enrollments`, `academic_tasks`, `task_submissions` y adjuntos; claves unicas y foraneas. [`V1__adopt_tasklink_schema.sql`](../backend/src/main/resources/db/migration/V1__adopt_tasklink_schema.sql#L1-L90) |
| V2 | Agrega periodo escolar y redefine la unicidad de seccion por anio/periodo/grado/nombre. [`V2__add_school_period.sql`](../backend/src/main/resources/db/migration/V2__add_school_period.sql#L1-L10) |
| V3 | Agrega horarios, vinculos tutor-alumno, asistencia, incidencias, justificaciones, materiales, avisos familiares y auditoria. [`V3__add_academic_and_family_records.sql`](../backend/src/main/resources/db/migration/V3__add_academic_and_family_records.sql#L1-L96) |
| V4 | Agrega fecha de incidencia y su indice por asignacion/fecha. [`V4__add_incident_date.sql`](../backend/src/main/resources/db/migration/V4__add_incident_date.sql#L1-L4) |
| V5 | Agrega email de cuenta, tokens de dispositivo y cola/buzon de avisos FCM. [`V5__push_and_account_email.sql`](../backend/src/main/resources/db/migration/V5__push_and_account_email.sql#L1-L20) |

El modelo relacional liga cuentas Firebase con cursos, secciones, asignaciones, matriculas, tareas y entregas; incluye adjuntos en BLOB. Datos de convivencia/familia: asistencia, justificaciones, incidencias, vinculos y avisos. Auditoria separada. Hay unicidad de una entrega por estudiante/tarea (V1), una matricula por estudiante/seccion (V1) y una asistencia por asignacion/estudiante/fecha (V3).

En el cliente nativo Room mantiene un archivo `tasklink.db`, version de esquema 3; entidades para tareas, cursos, secciones y bloques de horario, con migraciones 1→2→3: [`TaskLinkDatabase.kt`](../app/src/main/java/com/example/tasklink/data/local/room/TaskLinkDatabase.kt#L8-L42) y [`DatabaseMigrations.kt`](../app/src/main/java/com/example/tasklink/data/local/room/DatabaseMigrations.kt#L8-L120). En Flutter la persistencia local observada se limita a consentimiento de ubicacion por UID en SharedPreferences (no Room ni cache academica): [`map_page.dart`](../flutter_app/lib/src/map_page.dart#L41-L43), L155-L166.

## Ubicacion, UI nativa y configuracion sensible

La app nativa declara permisos coarse/fine, y una clave de Google Maps se encuentra configurada en el manifest versionado; no se reproduce su valor aqui. Ver [`app/src/main/AndroidManifest.xml`](../app/src/main/AndroidManifest.xml#L5-L26). Conviene confirmar que la clave tenga restricciones por paquete/firma y cuotas y que no se use como secreto de servidor. Flutter resuelve `tasklinkMapsApiKey` en este orden: propiedad Gradle, variable `TASKLINK_MAPS_API_KEY` y luego `flutter_app/android/local.properties`; Gradle la inyecta por el placeholder del manifiesto. El archivo local esta ignorado por Git, por lo que la clave no se versiona: [`build.gradle.kts`](../flutter_app/android/app/build.gradle.kts#L14-L41).

La geolocalizacion nativa verifica permiso, usa Fused Location Provider y limpia actualizaciones al cancelar el flujo: [`LocationManager.kt`](../app/src/main/java/com/example/tasklink/data/location/LocationManager.kt#L21-L90). La version Flutter guarda consentimiento por UID y mantiene `getPositionStream` mientras la pantalla Mapa esta activa, el permiso esta concedido y la app permanece en primer plano; al salir de la pestaña se desmonta el widget y se cancela la suscripcion. El campus I.E.P. Rey Josias usa el punto compartido por el usuario (`-7.1714604, -78.5006754`), en Jr. Los Gladiolos 140 / Av. San Martin 1081; los marcadores de Aula 301, Laboratorio de Sistemas y Biblioteca Central son aproximados: [`map_page.dart`](../flutter_app/lib/src/map_page.dart#L18-L34), L81-L173; [`role_shell.dart`](../flutter_app/lib/src/role_shell.dart#L195-L208).

## Datos demo

`AccountBootstrap` y `DemoAcademicData` no estan activados por defecto. `TASKLINK_BOOTSTRAP_ENABLED` y `TASKLINK_DEMO_ENABLED` son false por omision; el runner demo requiere ambos flags, UIDs configurados de cuentas ya activas y roles docente/estudiante. Crea/recupera curso, seccion, asignacion, matricula y tarea si no existen, sin duplicarlas; asigna los nombres de prueba si estan vacios. Ver [`application.properties`](../backend/src/main/resources/application.properties#L18-L26), [`AccountBootstrap.java`](../backend/src/main/java/com/tasklink/backend/account/AccountBootstrap.java#L13-L60) y [`DemoAcademicData.java`](../backend/src/main/java/com/tasklink/backend/academic/DemoAcademicData.java#L20-L103).

La tarea demo vence siete dias despues de la inicializacion. La prueba `DemoAcademicDataTest` activa ambos flags, configura cuentas de prueba, comprueba los datos expuestos por el API y que una segunda ejecucion no duplica los registros: [`DemoAcademicDataTest.java`](../backend/src/test/java/com/tasklink/backend/academic/DemoAcademicDataTest.java#L24-L95). La base de datos no viene poblada por SQL demo en Flyway; la carga depende de configuracion de runtime.

## Pruebas automatizadas y ejecucion observada

| Modulo | Suites presentes | Resultado de ejecucion en esta revision |
|---|---|---|
| Backend | 21 clases de test en `backend/src/test/java`, incluyendo seguridad/roles, Firebase/JWT, CRUD academico, tareas/entregas, familia, horarios, demo y migracion. | `backend\\mvnw.cmd test`: 107 tests, 0 fallos, 0 errores, 0 omitidos. |
| Flutter | [`tasklink_api_test.dart`](../flutter_app/test/tasklink_api_test.dart#L38-L228): 8 casos de perfil, token, respuestas 401/403, adjuntos, fecha y HTTPS. | `Set-Location flutter_app; flutter test`: 8/8 pasaron. |
| Android nativo | 14 clases unitarias bajo `app/src/test`; Room, repositorios, validadores, navegacion, roles, ViewModels, auth y ubicacion. Una prueba instrumentada en `app/src/androidTest`. | `gradlew.bat :app:testDebugUnitTest` no pudo resolver tareas: falta Android SDK (`ANDROID_HOME` o `local.properties` con `sdk.dir`). No equivale a tests fallidos; quedaron sin ejecutar. |

Suites backend:

- Acceso y cuentas: [`BackendAccessTest.java`](../backend/src/test/java/com/tasklink/backend/BackendAccessTest.java#L23), [`FirebaseAccessTest.java`](../backend/src/test/java/com/tasklink/backend/FirebaseAccessTest.java#L29), [`FirebaseTokenValidationTest.java`](../backend/src/test/java/com/tasklink/backend/FirebaseTokenValidationTest.java#L14), [`AccountAccessPersistenceTest.java`](../backend/src/test/java/com/tasklink/backend/AccountAccessPersistenceTest.java#L23), [`AdminAccountsAccessTest.java`](../backend/src/test/java/com/tasklink/backend/AdminAccountsAccessTest.java#L22), [`AdminAccountsUpdateTest.java`](../backend/src/test/java/com/tasklink/backend/AdminAccountsUpdateTest.java#L24).
- Catalogos/matricula/asignaciones: [`SchoolSectionAccessTest.java`](../backend/src/test/java/com/tasklink/backend/SchoolSectionAccessTest.java#L27), [`StudentEnrollmentAccessTest.java`](../backend/src/test/java/com/tasklink/backend/StudentEnrollmentAccessTest.java#L30), [`StudentSectionsAccessTest.java`](../backend/src/test/java/com/tasklink/backend/StudentSectionsAccessTest.java#L29), [`TeachingAssignmentsAccessTest.java`](../backend/src/test/java/com/tasklink/backend/TeachingAssignmentsAccessTest.java#L30), [`TeacherAssignmentsAccessTest.java`](../backend/src/test/java/com/tasklink/backend/TeacherAssignmentsAccessTest.java#L29).
- Academico/familia: [`AcademicContractsAccessTest.java`](../backend/src/test/java/com/tasklink/backend/academic/AcademicContractsAccessTest.java#L37), [`AcademicDomainPersistenceTest.java`](../backend/src/test/java/com/tasklink/backend/academic/AcademicDomainPersistenceTest.java#L40), [`ClassScheduleAccessTest.java`](../backend/src/test/java/com/tasklink/backend/academic/ClassScheduleAccessTest.java#L25), [`CourseServiceTest.java`](../backend/src/test/java/com/tasklink/backend/academic/CourseServiceTest.java#L13).
- Tareas/demo/migraciones: [`DemoAcademicDataTest.java`](../backend/src/test/java/com/tasklink/backend/academic/DemoAcademicDataTest.java#L30), [`StudentTasksAccessTest.java`](../backend/src/test/java/com/tasklink/backend/academic/StudentTasksAccessTest.java#L32), [`TeacherTaskSubmissionsAccessTest.java`](../backend/src/test/java/com/tasklink/backend/academic/TeacherTaskSubmissionsAccessTest.java#L34), [`TeacherTasksAccessTest.java`](../backend/src/test/java/com/tasklink/backend/academic/TeacherTasksAccessTest.java#L28), [`LegacyAcademicSchemaMigrationTest.java`](../backend/src/test/java/com/tasklink/backend/migration/LegacyAcademicSchemaMigrationTest.java#L16), [`TasklinkBackendApplicationTests.java`](../backend/src/test/java/com/tasklink/backend/TasklinkBackendApplicationTests.java#L7).

Suites Android nativo: [`TaskDatabaseTest.kt`](../app/src/test/java/com/example/tasklink/data/local/room/TaskDatabaseTest.kt#L36), [`PreferencesRepositoryTest.kt`](../app/src/test/java/com/example/tasklink/data/repository/PreferencesRepositoryTest.kt#L25), [`RetrofitTareaRepositoryTest.kt`](../app/src/test/java/com/example/tasklink/data/repository/RetrofitTareaRepositoryTest.kt#L19), [`ScheduleValidatorTest.kt`](../app/src/test/java/com/example/tasklink/domain/ScheduleValidatorTest.kt#L10), [`TaskFiltersTest.kt`](../app/src/test/java/com/example/tasklink/domain/TaskFiltersTest.kt#L8), [`AppDestinationTest.kt`](../app/src/test/java/com/example/tasklink/ui/navigation/AppDestinationTest.kt#L9), [`AppRoleTest.kt`](../app/src/test/java/com/example/tasklink/util/AppRoleTest.kt#L9), [`AdminStudentEnrollmentsViewModelTest.kt`](../app/src/test/java/com/example/tasklink/viewmodel/AdminStudentEnrollmentsViewModelTest.kt#L17), [`FirebaseAuthViewModelTest.kt`](../app/src/test/java/com/example/tasklink/viewmodel/FirebaseAuthViewModelTest.kt#L79), [`LocationViewModelTest.kt`](../app/src/test/java/com/example/tasklink/viewmodel/LocationViewModelTest.kt#L80), [`ScheduleViewModelTest.kt`](../app/src/test/java/com/example/tasklink/viewmodel/ScheduleViewModelTest.kt#L91), [`TareaCrudViewModelTest.kt`](../app/src/test/java/com/example/tasklink/viewmodel/TareaCrudViewModelTest.kt#L107), [`TasksViewModelTest.kt`](../app/src/test/java/com/example/tasklink/viewmodel/TasksViewModelTest.kt#L119), [`ExampleUnitTest.java`](../app/src/test/java/com/example/tasklink/ExampleUnitTest.java#L12). Prueba instrumentada: [`ExampleInstrumentedTest.java`](../app/src/androidTest/java/com/example/tasklink/ExampleInstrumentedTest.java#L19).

La existencia de pruebas no constituye un porcentaje de cobertura. No se genero ni encontro un reporte de cobertura en esta auditoria; los resultados anteriores son conteos de ejecucion de suites, no cobertura de lineas.
