# Auditoría final de cumplimiento y validación

Comparación del flujo funcional consolidado con el estado del código inspeccionado en `flutter_app/` y `backend/`. Las líneas enlazadas identifican evidencia directa. La documentación de referencia se consolidó en [FLUJO_Y_MANUAL_TASKLINK.md](./FLUJO_Y_MANUAL_TASKLINK.md); el mapa técnico está en [ARQUITECTURA_Y_UBICACIONES.md](./ARQUITECTURA_Y_UBICACIONES.md).

## Resumen ejecutivo

**Cumplimiento funcional estimado: 69,4 %.** Método: 18 filas funcionales con el mismo peso; `✅ Cumple` = 1, `⚠️ Parcial / Con diferencias` = 0,5 y `❌ Pendiente` = 0. Resultado: 7 completas y 11 parciales, `(7 + 11 × 0,5) / 18 = 69,4 %`. Es una estimación trazable del flujo, no cobertura de código ni un resultado automatizado. Los requisitos de autenticación Google no se ponderan porque no aparecen en el flujo oficial.

**Estado general:** hay backend y pruebas de acceso para los cuatro roles, FCM, operaciones académicas y CRUD administrativo. Tras corregir el flujo de `adminUid`, el estado habilitado de `InputField`, el centro del mapa y la carga local de la clave Maps, `flutter analyze` y `flutter test` pasan sin errores; los resultados actuales se detallan al final.

| Módulo | Estado general |
|---|---|
| Login y sesión | Cumple correo verificado, consulta de rol y cierre |
| Navegación | Diferencias frente a los destinos indicados por el flujo |
| Administración | CRUD y endpoints implementados; análisis estático limpio |
| Docente / estudiante | Operaciones centrales existen; hay diferencias de agrupación y acceso a adjuntos |
| Tutor y avisos | Funcionalidad implementada que excede la descripción pendiente del flujo original |
| Mapa, FCM y datos locales | Permisos/servicios presentes; configuración y persistencia difieren parcialmente |
| Demo | Runner disponible pero no habilitado por defecto |

## Tabla de validación por rol y módulo

| Módulo / Flujo | Estado | Archivo(s) y línea(s) de código | Observaciones técnicas |
|---|---|---|---|
| Autenticación por correo verificado, perfil/rol y logout | ✅ Cumple | [auth_session.dart](../flutter_app/lib/src/auth_session.dart#L14), [main.dart](../flutter_app/lib/main.dart#L93), [AccessController.java](../backend/src/main/java/com/tasklink/backend/account/AccessController.java#L19) | Firebase correo/contraseña, requisito de correo verificado y carga del perfil desde backend. No hay botón Google en el cliente Flutter; el flujo base no lo exige. |
| Destinos y navegación inferior por rol | ⚠️ Parcial / Con diferencias | [role_shell.dart](../flutter_app/lib/src/role_shell.dart#L176), [FLUJO_Y_MANUAL_TASKLINK.md](./FLUJO_Y_MANUAL_TASKLINK.md#L28) | Flutter tiene 4 destinos para administrador, 5 para docente y 4 para estudiante/tutor. Mapa y perfil están en **Más**, no como destinos inferiores separados en todos los roles. |
| Revisión y administración de cuentas | ⚠️ Parcial / Con diferencias | [admin_pages.dart](../flutter_app/lib/src/roles/admin_pages.dart#L105), [AdminAccountsController.java](../backend/src/main/java/com/tasklink/backend/account/AdminAccountsController.java#L33), [AdminAccountsUpdateTest.java](../backend/src/test/java/com/tasklink/backend/AdminAccountsUpdateTest.java#L20), [AdminAccountsDeletionTest.java](../backend/src/test/java/com/tasklink/backend/AdminAccountsDeletionTest.java#L20) | Lista, alta, edición, estado, baja, auditoría y protección contra autoeliminación existen. El análisis estático Flutter pasa; las diferencias funcionales restantes se describen en esta tabla. |
| Crear cursos y secciones | ✅ Cumple | [admin_pages.dart](../flutter_app/lib/src/roles/admin_pages.dart#L273), [CourseController.java](../backend/src/main/java/com/tasklink/backend/academic/CourseController.java#L12), [SchoolSectionController.java](../backend/src/main/java/com/tasklink/backend/academic/SchoolSectionController.java#L12) | Hay formularios y APIs para catálogos. El flujo de encadenamiento de altas y preselección de la siguiente operación no está presente. |
| Asignar curso/sección a docente | ⚠️ Parcial / Con diferencias | [admin_pages.dart](../flutter_app/lib/src/roles/admin_pages.dart#L366), [TeachingAssignmentController.java](../backend/src/main/java/com/tasklink/backend/academic/TeachingAssignmentController.java#L13), [TeachingAssignmentsAccessTest.java](../backend/src/test/java/com/tasklink/backend/TeachingAssignmentsAccessTest.java#L20) | El GET administrativo y el POST existen; la pantalla no ofrece el CTA encadenado de guardar y continuar a matrícula descrito por el flujo. |
| Matricular estudiante en la sección seleccionada | ⚠️ Parcial / Con diferencias | [admin_pages.dart](../flutter_app/lib/src/roles/admin_pages.dart#L539), [StudentEnrollmentController.java](../backend/src/main/java/com/tasklink/backend/academic/StudentEnrollmentController.java#L15) | Existe el formulario de matrícula, pero no recibe automáticamente la sección de la asignación recién creada. |
| Docente consulta cursos y publica tareas | ✅ Cumple | [teacher_pages.dart](../flutter_app/lib/src/roles/teacher_pages.dart#L225), [TeacherTasksController.java](../backend/src/main/java/com/tasklink/backend/academic/TeacherTasksController.java#L17), [TeacherAssignmentsController.java](../backend/src/main/java/com/tasklink/backend/academic/TeacherAssignmentsController.java#L25) | Se consulta la asignación autenticada y se publican tareas para su curso/sección. |
| Estudiante separa tareas “Por entregar” y “Entregadas” | ⚠️ Parcial / Con diferencias | [student_pages.dart](../flutter_app/lib/src/roles/student_pages.dart#L155) | Hay búsqueda y filtros de estado, pero no las dos listas/secciones con las etiquetas del flujo. |
| Entrega con comentario/archivo y consulta de comprobante | ✅ Cumple | [student_pages.dart](../flutter_app/lib/src/roles/student_pages.dart#L155), [StudentTaskSubmissionsController.java](../backend/src/main/java/com/tasklink/backend/academic/StudentTaskSubmissionsController.java#L29) | POST soporta JSON y multipart; detalle muestra fecha, nombre de adjunto, comentario, nota y feedback cuando existen. El UI no abre ni previsualiza el adjunto propio, pero el flujo base no exige esa acción. |
| Docente revisa adjunto y registra calificación | ⚠️ Parcial / Con diferencias | [teacher_pages.dart](../flutter_app/lib/src/roles/teacher_pages.dart#L276), [TeacherTaskSubmissionsController.java](../backend/src/main/java/com/tasklink/backend/academic/TeacherTaskSubmissionsController.java#L31), [academic_widgets.dart](../flutter_app/lib/src/academic_widgets.dart#L335) | La API permite descargar y calificar; Flutter usa selector para guardar el archivo, no una apertura directa con una app compatible. |
| Estudiante consulta nota y retroalimentación | ✅ Cumple | [student_pages.dart](../flutter_app/lib/src/roles/student_pages.dart#L155), [StudentGradesController.java](../backend/src/main/java/com/tasklink/backend/academic/StudentGradesController.java#L23) | La vista de entrega y notas expone calificación y feedback del docente. |
| Cursos, sección y materiales | ⚠️ Parcial / Con diferencias | [student_pages.dart](../flutter_app/lib/src/roles/student_pages.dart#L285), [StudentSectionsController.java](../backend/src/main/java/com/tasklink/backend/academic/StudentSectionsController.java#L23), [CourseMaterialController.java](../backend/src/main/java/com/tasklink/backend/academic/material/CourseMaterialController.java#L45) | `GET /api/student/assignments` devuelve las asignaciones del estudiante. UI agrupa material por `courseName`, pero no identifica sección en cada archivo ni implementa filtro opcional por curso. |
| Tutor: vínculos, dashboard, avisos y evidencia | ✅ Cumple (excede el texto original) | [tutor_pages.dart](../flutter_app/lib/src/roles/tutor_pages.dart#L63), [GuardianController.java](../backend/src/main/java/com/tasklink/backend/family/GuardianController.java#L22), [AcademicDashboardController.java](../backend/src/main/java/com/tasklink/backend/dashboard/AcademicDashboardController.java#L18) | El documento de referencia marcaba seguimiento/vínculos como pendientes; el código actual ofrece vínculos, dashboard, lectura de avisos y envío de evidencia. |
| Mapa con consentimiento y GPS | ⚠️ Parcial / Con diferencias | [map_page.dart](../flutter_app/lib/src/map_page.dart#L19), [role_shell.dart](../flutter_app/lib/src/role_shell.dart#L310) | Consentimiento precede a permisos y stream de ubicación; existe acción para centrar. El centro y marcador de sede predeterminados están en Cajamarca (`-7.1714604, -78.5006754`) y pueden sobrescribirse con `--dart-define`; no hay marcadores de interiores. La pantalla usa `PageBody` y mapa en una tarjeta, no un `Stack` de pantalla completa con FAB extendido. |
| Preferencia y entrega de notificaciones | ⚠️ Parcial / Con diferencias | [push_session.dart](../flutter_app/lib/src/push_session.dart#L7), [AcademicNotificationController.java](../backend/src/main/java/com/tasklink/backend/push/AcademicNotificationController.java#L14), [FirebaseAdminConfiguration.java](../backend/src/main/java/com/tasklink/backend/push/FirebaseAdminConfiguration.java#L20) | Solicita permiso, registra tokens y el backend despacha FCM. No se encontró almacenamiento de una preferencia de usuario independiente; la descripción original decía que el envío quedaba pendiente. |
| Actividades/horario locales | ⚠️ Parcial / Diferencia de cliente | [academic_repository.dart](../flutter_app/lib/src/local/academic_repository.dart#L23), [RoleHomeScreen.kt](../app/src/main/java/com/example/tasklink/ui/navigation/RoleHomeScreen.kt#L51) | Flutter conserva consultas remotas por hasta 24 horas en SQLite; no gestiona actividades locales. El cliente Android nativo sí ofrece actividades y horarios locales. |
| Estados de carga, error, vacío y reintento | ✅ Cumple | [academic_widgets.dart](../flutter_app/lib/src/academic_widgets.dart#L184), [tasklink_api.dart](../flutter_app/lib/src/tasklink_api.dart#L148), [main.dart](../flutter_app/lib/main.dart#L59) | Los componentes muestran carga, errores traducidos, vacío y reintentos para las operaciones disponibles. |
| Datos de demostración disponibles por defecto | ⚠️ Parcial / Con diferencias | [DemoAcademicData.java](../backend/src/main/java/com/tasklink/backend/academic/DemoAcademicData.java#L20), [application.properties](../backend/src/main/resources/application.properties#L18), [DemoAcademicDataTest.java](../backend/src/test/java/com/tasklink/backend/academic/DemoAcademicDataTest.java#L20) | Runner idempotente bajo banderas y UIDs explícitos; ambas funciones están desactivadas por defecto. Flyway no inserta las cuentas ni el conjunto demo. |

## Endpoints solicitados y correcciones confirmadas

| Endpoint | Evidencia actual | Resultado de prueba |
|---|---|---|
| GET `/api/admin/teaching-assignments` | [TeachingAssignmentController.java](../backend/src/main/java/com/tasklink/backend/academic/TeachingAssignmentController.java#L25) devuelve resumen consumido por administración | Incluido en [TeachingAssignmentsAccessTest.java](../backend/src/test/java/com/tasklink/backend/TeachingAssignmentsAccessTest.java#L20) |
| GET `/api/student/assignments` | [StudentSectionsController.java](../backend/src/main/java/com/tasklink/backend/academic/StudentSectionsController.java#L36) calcula asignaciones del estudiante autenticado | Incluido en [StudentSectionsAccessTest.java](../backend/src/test/java/com/tasklink/backend/StudentSectionsAccessTest.java#L20) |
| GET `/api/teacher/teaching-assignments/{assignmentId}/students` | [TeacherAssignmentsController.java](../backend/src/main/java/com/tasklink/backend/academic/TeacherAssignmentsController.java#L41) | Incluido en [TeacherAssignmentsAccessTest.java](../backend/src/test/java/com/tasklink/backend/TeacherAssignmentsAccessTest.java#L20) |
| PUT/PATCH `/api/admin/accounts/{uid}` | [AdminAccountsController.java](../backend/src/main/java/com/tasklink/backend/account/AdminAccountsController.java#L91) actualiza datos y registra motivo de auditoría | `AdminAccountsUpdateTest`: respuesta esperada 200, auditoría y protección de cuenta propia |
| DELETE `/api/admin/accounts/{uid}` | [AdminAccountsController.java](../backend/src/main/java/com/tasklink/backend/account/AdminAccountsController.java#L109) responde 204; limpia relaciones, intenta Firebase y audita UID | [AdminAccountsDeletionTest.java](../backend/src/test/java/com/tasklink/backend/AdminAccountsDeletionTest.java#L20): 204 al eliminar otra cuenta y 403 al autoeliminarse |

La confirmación anterior proviene de pruebas Spring MockMvc ejecutadas en la suite; no equivale a una sonda contra un despliegue Render.

## Discrepancias y hallazgos

1. **Navegación distinta:** el flujo histórico describe destinos propios para mapa/perfil; Flutter usa **Más** y un número diferente de destinos por rol.
2. **Encadenamiento administrativo:** la selección de una sección recién creada/asignada no se propaga automáticamente a matrícula en Flutter.
3. **Periodo demo:** el modelo admite periodos como `2026-1`, pero el constructor usado por `DemoAcademicData` establece el periodo predeterminado como el año actual (por ejemplo, `2026`).
4. **Tareas y adjuntos:** se filtra por estado, pero no se presentan grupos explícitos por entregar/entregadas. La entrega propia muestra metadatos básicos; aunque el backend expone descarga de adjunto, la UI no la invoca. En revisión docente el archivo se guarda mediante selector.
5. **Material de estudiante:** agrupación por curso, sin sección por archivo ni filtro por curso.
6. **Mapa:** no se hallaron los marcadores Aula 301, Laboratorio de Sistemas o Biblioteca Central. El centro y marcador institucional predeterminados corresponden al campus de Cajamarca (`-7.1714604, -78.5006754`); pueden sobrescribirse por `--dart-define`.
7. **Arranque y bienvenida:** `_BrandStartup` anima “TaskLink” letra por letra cada 85 ms, desvanece el subtítulo y conserva el progreso durante la inicialización/restauración; `RoleShell.initState` muestra una vez “Bienvenido: <nombre>” al entrar al shell, usando nombre completo, usuario del correo o etiqueta de rol como respaldo y sin repetirlo al cambiar de pestaña. La marca usa `BrandArtwork` y `pubspec.yaml` registra `assets/branding/`.
8. **Configuración Maps:** `build.gradle.kts` prioriza `-PtasklinkMapsApiKey`, luego `TASKLINK_MAPS_API_KEY` y finalmente `tasklinkMapsApiKey` de `flutter_app/android/local.properties`.
9. **Demo condicionado:** `TASKLINK_BOOTSTRAP_ENABLED` y `TASKLINK_DEMO_ENABLED` son false por defecto. Deben activarse junto con UIDs de cuentas activas para sembrar registros de prueba.
10. **Flutter análisis estático:** hallazgos anteriores ya corregidos. [RoleShell](../flutter_app/lib/src/role_shell.dart#L259) entrega `adminUid` a `AdminDashboard`; `InputField.enabled` permite bloquear los controles de rol/estado para la propia cuenta y se retiró el import sin usar. `flutter analyze` se volvió a ejecutar y terminó sin issues.
11. **Despliegue:** Docker no activa `prod` por sí mismo. Render debe activar explícitamente `SPRING_PROFILES_ACTIVE=prod` para PostgreSQL, o montar disco en `/app/data` si se mantiene H2.
12. **Asistencia y presentación del mapa:** el backend recibe la fecha ISO correctamente; [teacher_pages.dart](../flutter_app/lib/src/roles/teacher_pages.dart#L568) muestra “No hay estudiantes matriculados.” en lugar del texto extendido solicitado anteriormente. [map_page.dart](../flutter_app/lib/src/map_page.dart#L204) conserva el mapa dentro de una tarjeta con botón de texto, no el rediseño con `Stack` y FAB extendido.

## Demo y cobertura de pruebas

`DemoAcademicData` crea o recupera cursos/secciones/asignación/matrícula/tarea para cuentas existentes; valida rol y estado y evita duplicados. [DemoAcademicDataTest.java](../backend/src/test/java/com/tasklink/backend/academic/DemoAcademicDataTest.java#L20) prueba ejecución configurada y comportamiento idempotente. No hay creación automática de usuarios Firebase ni datos demo por migración.

Resultados observados:

| Suite | Resultado |
|---|---|
| `backend\mvnw.cmd test` | **119 tests; 0 fallos, 0 errores, 0 omitidos. BUILD SUCCESS.** |
| `flutter test` | **31 tests; todos pasaron.** |
| `flutter analyze` | **Sin issues: 0 errores y 0 warnings.** |
| `flutter build apk --debug` | **BUILD SUCCESS; se generó el APK debug.** |
| Tests Android nativos | Suites presentes, pero no ejecutadas en esta verificación. |

Los números de pruebas no representan porcentaje de cobertura. El análisis estático, las pruebas Flutter y la compilación Android debug terminaron correctamente; no se ejecutó una compilación APK de lanzamiento en esta validación.
