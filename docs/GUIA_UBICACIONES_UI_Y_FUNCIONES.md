# Guia de ubicaciones UI y funciones

Mapa de la estructura y de los puntos de entrada observados en el clon. Las referencias enlazan a rutas del codigo y a sus lineas; las carpetas generadas se omiten.

## Arbol activo

```text
flutter_app/
  android/app/src/main/{java, kotlin, res}/   Host Android Flutter
  lib/
    main.dart
    src/                                       API, sesion, widgets, mapa y roles
      roles/                                   pantallas por rol
  test/
backend/
  .mvn/
  src/main/java/com/tasklink/backend/
    account/ academic/ api/ attendance/ audit/
    dashboard/ family/ health/ push/ security/
    academic/{files, material, schedule}/
  src/main/resources/
    application.properties
    db/migration/                              Flyway V1 a V5
  src/test/java/com/tasklink/backend/
    academic/ migration/
app/
  schemas/com.example.tasklink.data.local.room/
  src/main/java/com/example/tasklink/
    data/{local/room, location, model, remote, repository}/
    domain/
    ui/{admin, auth, components, guardian, location, navigation,
        profile, schedule, student, tasks, teacher, theme}/
    util/ viewmodel/
  src/main/res/{drawable, layout, mipmap-*, values, values-night, xml}/
  src/test/                                    Pruebas unitarias
  src/androidTest/                             Prueba instrumentada
  src/debug/                                   Pantallas de diagnostico
docs/
  FLUJO_TASKLINK.md
```

Se excluyen `build/`, `.gradle/`, `.dart_tool/`, caches y salidas generadas. `app/` y `flutter_app/` son dos implementaciones Android distintas; el host Android dentro de `flutter_app/` no es el modulo nativo `app/`.

## Cliente Flutter (`pe.tasklink.mobile`)

### Arranque, tema, acceso y sesion

| Funcion | Ubicacion en codigo |
|---|---|
| Arranque Flutter y creacion de la app | [`flutter_app/lib/main.dart`](../flutter_app/lib/main.dart#L13), `main()` y `TaskLinkApp` (L13-L75). Inicializa Firebase, crea `TaskLinkApi` y muestra indicadores de carga; no hay una pantalla splash Flutter propia. |
| Tema/colores Flutter | [`flutter_app/lib/main.dart`](../flutter_app/lib/main.dart#L48), `MaterialApp` y `ThemeData(colorSchemeSeed: 0xFF164BBD)` (L48-L50). |
| Login de correo | [`flutter_app/lib/main.dart`](../flutter_app/lib/main.dart#L184), `_LoginPage`; formulario/validacion y botones en L222-L300. |
| Autenticacion Firebase y verificacion | [`flutter_app/lib/src/auth_session.dart`](../flutter_app/lib/src/auth_session.dart#L13), `AuthSession.restore()`, `signIn()`, `_verify()` y `signOut()` (L21-L89). El proveedor implementado es correo/contrasena; no se encontro `GoogleSignIn`, `GoogleAuthProvider` ni `signInWithCredential` en `flutter_app/`. |
| Restaurar identidad/rol | [`flutter_app/lib/main.dart`](../flutter_app/lib/main.dart#L77), `_SessionGate`; solicita perfil a `GET /api/access` tras validar correo (L99-L120). |
| Modelos de rol/perfil/tarea | [`flutter_app/lib/src/models.dart`](../flutter_app/lib/src/models.dart#L1), `AppRole`, `AccessProfile`, `TaskState` y `StudentTask` (L1-L129). |
| URL base, requests, token y errores HTTP | [`flutter_app/lib/src/tasklink_api.dart`](../flutter_app/lib/src/tasklink_api.dart#L20), `TaskLinkApi`; configuracion `API_URL` desde `main.dart` L29-L37; JWT `Bearer`, refresco al recibir 401, JSON, upload y descarga en `tasklink_api.dart` L80-L202. |
| Facade academica, paginacion | [`flutter_app/lib/src/academic_api.dart`](../flutter_app/lib/src/academic_api.dart#L8), `AcademicApi.get/list/write/upload/download/page()`; cuentas y paginas iteradas en L42-L66. |

El acceso requiere `emailVerified=true` tanto en `AuthSession` como en `AccessProfile`. El formulario Flutter presenta correo y contrasena, iniciar sesion y, si existe sesion persistida con error, recuperar sesion; no presenta acceso Google (referencias anteriores).

### Navegacion inferior y pantallas por rol

`RoleShell._tabs()` declara tres accesos propios del rol mas Mapa y Perfil, cinco destinos por rol. La barra se dibuja en `role_shell.dart` L201-L212. Al cerrar sesion tambien se desvincula el token push en L96-L103.

| Rol | Cinco destinos Flutter | Pantallas y acciones visibles |
|---|---|---|
| Administrador | Dashboard, Usuarios, Academico, Mapa, Perfil | [`admin_pages.dart`](../flutter_app/lib/src/roles/admin_pages.dart#L9): metricas y **Ver auditoria** (L9-L67). [`AdminUsers`](../flutter_app/lib/src/roles/admin_pages.dart#L70): **Crear cuenta**, editar rol/estado (L70-L155). [`AdminAcademic`](../flutter_app/lib/src/roles/admin_pages.dart#L158): enlaces a cursos, periodos/grados/secciones, asignaciones/horarios, matriculas y vinculos Tutor-Alumno (L158-L201). Catalogos permiten crear; asignaciones permiten crear y **Gestionar horario** (L203-L327). Horario: agregar/editar/eliminar bloques (L329-L415). Matriculas: elegir estudiante/seccion y matricular (L417-L475). Vinculos: crear/desvincular tutor-estudiante (L477-L539). |
| Docente | Inicio, Mis Cursos, Asistencia, Mapa, Perfil | [`teacher_pages.dart`](../flutter_app/lib/src/roles/teacher_pages.dart#L10): selector de curso/seccion (L10-L66); Inicio con estadisticas, justificaciones y avisos (L69-L118), descargar evidencia y aprobar justificacion (L119-L157); Mis Cursos ofrece tareas/calificaciones, materiales y avisos (L160-L207). **Publicar tarea** y **Revisar entregas**: L210-L270. Descargar adjunto, calificar/editar/retirar nota: L272-L357. Subir/eliminar material y redactar aviso al tutor: L359-L445. Asistencia por fecha, marcar/editar/eliminar asistencia, registrar/editar/eliminar incidencias y revisar justificaciones: L447-L595. |
| Estudiante | Inicio, Tareas, Cursos y Material, Mapa, Perfil | [`student_pages.dart`](../flutter_app/lib/src/roles/student_pages.dart#L7): Inicio agrupa tareas, horario oficial, avisos y acceso a notas/tardanzas (L7-L60). `StudentTasks`: **Entregar** con comentario/archivo; luego **Ver entrega** con fecha, adjunto, nota y retroalimentacion (L109-L185). `StudentMaterial`: cursos matriculados y descarga de materiales (L187-L224). `StudentRecord`: consultar notas y tardanzas (L228-L282). |
| Tutor | Dashboard, Avisos, Justificaciones, Mapa, Perfil | [`tutor_pages.dart`](../flutter_app/lib/src/roles/tutor_pages.dart#L6): selector de estudiantes vinculados (L6-L53); Dashboard con asistencia, convivencia y progreso academico (L56-L99); Avisos con confirmacion de lectura (L103-L150); Justificaciones por estudiante y **Adjuntar evidencia** (L152-L205). |

El perfil Flutter muestra rol/correo, **Activar notificaciones** y **Cerrar sesion**: [`role_shell.dart`](../flutter_app/lib/src/role_shell.dart#L159) L159-L179. La pantalla Mapa exige consentimiento antes de solicitar permiso y activar GPS, ofrece reintento/ajustes y centra en la ubicacion actual. El seguimiento `getPositionStream` vive mientras Mapa esta visible, la app esta en primer plano y el permiso esta concedido; al cambiar de pestaña se desmonta la pantalla y se cancela la suscripcion: [`map_page.dart`](../flutter_app/lib/src/map_page.dart#L81) L81-L173; [`role_shell.dart`](../flutter_app/lib/src/role_shell.dart#L195) L195-L208. El punto central del campus I.E.P. Rey Josias es Jr. Los Gladiolos 140 / Av. San Martin 1081, Cajamarca (`-7.1714604, -78.5006754`; [Google Maps](https://maps.app.goo.gl/QTgzbonEDvewLiaS7)); Aula 301, Laboratorio de Sistemas y Biblioteca Central son referencias interiores aproximadas: [`map_page.dart`](../flutter_app/lib/src/map_page.dart#L18) L18-L34. El consentimiento se guarda por UID en `SharedPreferencesAsync` (L38, L49, L160).

### Notificaciones push

[`push_session.dart`](../flutter_app/lib/src/push_session.dart#L7) solicita permisos FCM, registra/actualiza token con `PUT /api/devices`, elimina token con `DELETE /api/devices` y verifica UID/rol al procesar mensajes (L20-L72). [`role_shell.dart`](../flutter_app/lib/src/role_shell.dart#L35) recibe mensajes al frente, al abrir y al iniciar (L35-L94); el boton de activacion esta en L159-L173. El host Android declara permiso `POST_NOTIFICATIONS` y la clave de Maps se inyecta por Gradle: [`flutter_app/android/app/src/main/AndroidManifest.xml`](../flutter_app/android/app/src/main/AndroidManifest.xml#L1) y [`flutter_app/android/app/build.gradle.kts`](../flutter_app/android/app/build.gradle.kts#L15).

Los widgets comunes para carga/error/reintento, paginacion, listas, dialogos de edicion y feedback estan en [`academic_widgets.dart`](../flutter_app/lib/src/academic_widgets.dart#L10) L10-L120 y L131-L230. `chooseFile()` impone 10 MiB y `saveDownload()` guarda mediante selector de archivos (L196-L239).

## Cliente Android nativo (`app/`, `com.example.tasklink`)

Modulo Gradle Android independiente, incluido en el workspace junto a Flutter. Entrada `LoginActivity` (XML y Firebase) y `MainActivity`; la navegacion Compose central es [`TaskLinkNavigation.kt`](../app/src/main/java/com/example/tasklink/ui/navigation/TaskLinkNavigation.kt#L57) (L57-L240). Sus pantallas incluyen acceso, administracion de cuentas/asignaciones/matriculas, tareas del estudiante y docente, perfil, horario, mapa y familia. Compose esta en `ui/`; `res/layout/activity_login.xml` conserva la vista XML de acceso.

Persistencia local Room: [`TaskLinkDatabase.kt`](../app/src/main/java/com/example/tasklink/data/local/room/TaskLinkDatabase.kt#L8), version 3; entidades `TaskEntity`, `CourseEntity`, `SectionEntity`, `ScheduleEntity`; migraciones 1→2 y 2→3 en [`DatabaseMigrations.kt`](../app/src/main/java/com/example/tasklink/data/local/room/DatabaseMigrations.kt#L8) L8-L120. Repositorios locales de tareas/catalogo/horario en `data/repository/LocalTaskRepository.kt`, `LocalAcademicCatalogRepository.kt` y `LocalScheduleRepository.kt`.

Geolocalizacion nativa: [`LocationManager.kt`](../app/src/main/java/com/example/tasklink/data/location/LocationManager.kt#L21) usa Fused Location Provider y flujos de actualizacion; la UI es `ui/location/LocationScreen.kt` y el estado `viewmodel/LocationViewModel.kt`. La app nativa implementa explicitamente **Actividades locales**, **Horario local** y **Mi seccion** en [`RoleHomeScreen.kt`](../app/src/main/java/com/example/tasklink/ui/navigation/RoleHomeScreen.kt#L80) L80-L93, opciones que no tienen equivalentes locales en la navegacion Flutter. El repositorio conserva ambas implementaciones; no se encontro una declaracion de que `app/` haya sido retirado.

## Backend: controladores REST activos

Las rutas se expanden con los prefijos de clase (`@RequestMapping`) y constantes de cada controlador. La tabla enumera los 22 controladores solicitados y agrega `AcademicNotificationController`, tambien activo.

| Controlador | Metodo y ruta |
|---|---|
| `AccessController` | GET `/api/access` ([fuente](../backend/src/main/java/com/tasklink/backend/account/AccessController.java#L19)) |
| `MeController` | GET `/api/me` ([fuente](../backend/src/main/java/com/tasklink/backend/account/MeController.java#L13)) |
| `AdminAccountsController` | GET, POST `/api/admin/accounts`; PUT `/api/admin/accounts/{uid}` ([fuente](../backend/src/main/java/com/tasklink/backend/account/AdminAccountsController.java#L30), L47-L88) |
| `CourseController` | GET, POST `/api/admin/courses` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/CourseController.java#L12), L22-L29) |
| `SchoolSectionController` | GET, POST `/api/admin/sections` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/SchoolSectionController.java#L12), L22-L27) |
| `TeachingAssignmentController` | GET, POST `/api/admin/teaching-assignments` ([GET](../backend/src/main/java/com/tasklink/backend/academic/TeachingAssignmentController.java#L20), POST L38). GET retorna `assignmentId`, curso, seccion y docente para `admin_pages.dart`; POST crea asignacion. |
| `StudentEnrollmentController` | GET, POST `/api/admin/student-enrollments` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/StudentEnrollmentController.java#L15), L28-L34) |
| `ClassScheduleController` | GET/POST `/api/admin/teaching-assignments/{assignmentId}/schedule`; PUT/DELETE `.../schedule/{slotId}`; GET `/api/teacher/schedule`; GET `/api/student/schedule` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/schedule/ClassScheduleController.java#L20), L28-L63) |
| `CourseMaterialController` | POST/GET `/api/teacher/teaching-assignments/{assignmentId}/materials`; DELETE `.../materials/{materialId}`; GET `/api/student/materials`; GET `/api/student/materials/{materialId}/download` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/material/CourseMaterialController.java#L18), L25-L50) |
| `TeacherAssignmentsController` | GET `/api/teacher/assignments` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/TeacherAssignmentsController.java#L19)) |
| `TeacherTasksController` | GET, POST `/api/teacher/tasks` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/TeacherTasksController.java#L17), L26-L36) |
| `TeacherTaskSubmissionsController` | GET `/api/teacher/tasks/{taskId}/submissions`; GET `.../{submissionId}/attachment`; PUT/DELETE `.../{submissionId}/grade` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/TeacherTaskSubmissionsController.java#L31), L40-L70) |
| `StudentSectionsController` | GET `/api/student/sections` y `/api/student/assignments` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/StudentSectionsController.java#L23), L36). El segundo retorna asignaciones de las secciones del estudiante autenticado. |
| `StudentTasksController` | GET `/api/student/tasks` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/StudentTasksController.java#L18)) |
| `StudentTaskSubmissionsController` | POST `/api/student/tasks/{taskId}/submissions` (JSON o multipart); GET `/api/student/tasks/{taskId}/submission` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/StudentTaskSubmissionsController.java#L25), L37-L54) |
| `StudentGradesController` | GET `/api/student/grades` ([fuente](../backend/src/main/java/com/tasklink/backend/academic/StudentGradesController.java#L23)) |
| `AttendanceController` | POST/GET `/api/teacher/teaching-assignments/{assignmentId}/attendance`; PUT/DELETE `.../attendance/{id}`; GET `/api/student/attendance`; GET `/api/tutor/students/{studentUid}/attendance`; POST `/api/tutor/attendance/{id}/justification`; GET `.../{assignmentId}/justifications`; GET `.../attendance/{id}/justification/evidence`; PUT `.../attendance/{id}/justification/approve` ([fuente](../backend/src/main/java/com/tasklink/backend/attendance/AttendanceController.java#L24), L34-L105) |
| `IncidentController` | POST/GET `/api/teacher/teaching-assignments/{assignmentId}/incidents`; PUT/DELETE `.../incidents/{id}`; GET `/api/admin/incidents`; GET `/api/tutor/students/{studentUid}/incidents` ([fuente](../backend/src/main/java/com/tasklink/backend/attendance/IncidentController.java#L20), L27-L68) |
| `AcademicDashboardController` | GET `/api/tutor/students/{studentUid}/dashboard`; GET `/api/admin/dashboard`; GET `/api/teacher/teaching-assignments/{assignmentId}/dashboard` ([fuente](../backend/src/main/java/com/tasklink/backend/dashboard/AcademicDashboardController.java#L18-L30)) |
| `AdminAuditController` | GET `/api/admin/audit-logs` ([fuente](../backend/src/main/java/com/tasklink/backend/audit/AdminAuditController.java#L20)) |
| `GuardianController` | POST/GET `/api/admin/guardian-links`; DELETE `/api/admin/guardian-links/{id}`; GET `/api/tutor/students`; POST `/api/teacher/teaching-assignments/{assignmentId}/guardian-notices`; GET `/api/tutor/notices`; PUT `/api/tutor/notices/{id}/read` ([fuente](../backend/src/main/java/com/tasklink/backend/family/GuardianController.java#L22-L63)) |
| `HealthController` | GET `/api/health` ([fuente](../backend/src/main/java/com/tasklink/backend/health/HealthController.java#L11)) |
| `AcademicNotificationController` (adicional) | PUT/DELETE `/api/devices`; GET `/api/notices` (`@RequestMapping("/api")`) ([fuente](../backend/src/main/java/com/tasklink/backend/push/AcademicNotificationController.java#L14), L24-L37) |

**Rutas cubiertas para las cargas Flutter:** `AdminAcademic` consulta `GET /api/admin/teaching-assignments` ([consumo](../flutter_app/lib/src/roles/admin_pages.dart#L255), [controlador](../backend/src/main/java/com/tasklink/backend/academic/TeachingAssignmentController.java#L22)); `StudentMaterial` consulta `GET /api/student/assignments` junto con los materiales ([consumo](../flutter_app/lib/src/roles/student_pages.dart#L190), [controlador](../backend/src/main/java/com/tasklink/backend/academic/StudentSectionsController.java#L36)). Ambos endpoints tienen pruebas de contrato y acceso: [`TeachingAssignmentsAccessTest.java`](../backend/src/test/java/com/tasklink/backend/TeachingAssignmentsAccessTest.java#L82) y [`StudentSectionsAccessTest.java`](../backend/src/test/java/com/tasklink/backend/StudentSectionsAccessTest.java#L109).
