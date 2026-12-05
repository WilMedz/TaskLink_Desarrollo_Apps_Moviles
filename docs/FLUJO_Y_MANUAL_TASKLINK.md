# TaskLink: flujo funcional, diseño y manual

Documento maestro que consolida la referencia funcional, el diseño visual y la guía de uso. Distingue el flujo definido como objetivo del comportamiento que ofrece hoy la aplicación Flutter; las diferencias verificadas se detallan en [AUDITORIA_FINAL.md](./AUDITORIA_FINAL.md).

## Alcance y arquitectura de uso

El cliente Flutter para Android, `pe.tasklink.mobile`, autentica a las personas con Firebase Authentication y consulta el backend para las funciones académicas. La institución organiza cursos, secciones, asignaciones docentes y matrículas; docentes publican tareas y registran resultados; estudiantes entregan trabajos; tutores consultan información de estudiantes vinculados. El repositorio mantiene también un cliente Android nativo independiente.

El inicio de sesión Flutter actual usa correo y contraseña institucionales; exige que el correo esté verificado antes de solicitar el perfil y el rol al backend. Al abrir el shell de rol se muestra una sola vez por entrada el saludo **“Bienvenido: <nombre>”**: prioriza `AccessProfile.fullName`; si está vacío, usa el nombre antes de `@` del correo y, si tampoco existe, la etiqueta del rol. No hay un acceso Google implementado en la interfaz Flutter. Véanse [LoginPage](../flutter_app/lib/src/login_page.dart#L7), [AuthSession](../flutter_app/lib/src/auth_session.dart#L14), [AccessProfile](../flutter_app/lib/src/models.dart#L27) y [RoleShell](../flutter_app/lib/src/role_shell.dart#L96).

Para cambiar de cuenta, abre **Mi perfil** desde el encabezado o desde **Más** y usa **Cerrar sesión**. El cierre intenta desvincular el token FCM de la sesión.

## Flujo funcional de referencia

La tabla conserva las etiquetas de navegación descritas en la especificación consolidada. No debe interpretarse como una descripción de la barra Flutter actual, que se documenta más abajo.

| Rol | Acción principal de referencia | Accesos descritos en el flujo de referencia |
|---|---|---|
| Administrador | Revisar usuarios | Inicio, Usuarios, Asignar, Matrículas, Perfil |
| Docente | Ver mis cursos | Inicio, Mis cursos, Horario, Mapa, Perfil |
| Estudiante | Ver tareas | Inicio, Tareas, Mi sección, Mapa, Perfil |
| Tutor | Ver mi perfil | Inicio, Mapa, Perfil |

### Jerarquía académica

La estructura funcional relaciona año escolar y periodo —por ejemplo, `2026` y `2026-1`— con grado y sección. Un curso se asigna a un docente en una sección; la matrícula relaciona al estudiante con la sección. Las entidades y claves del servidor se encuentran en [SchoolSection.java](../backend/src/main/java/com/tasklink/backend/academic/SchoolSection.java#L13), [TeachingAssignment.java](../backend/src/main/java/com/tasklink/backend/academic/TeachingAssignment.java#L1) y [StudentEnrollment.java](../backend/src/main/java/com/tasklink/backend/academic/StudentEnrollment.java#L1).

El recorrido académico esperado es:

```text
Administrador valida cuentas
  -> crea curso y sección
  -> asigna docente al curso/sección
  -> matricula estudiante en la sección
  -> Docente publica tarea
  -> Estudiante entrega comentario y archivo
  -> Docente revisa y califica
  -> Estudiante consulta entrega, nota y retroalimentación
```

La asignación y matrícula son operaciones separadas en Flutter; la navegación encadenada con sección preseleccionada descrita en la referencia no está implementada allí. Véanse [AdminAcademic](../flutter_app/lib/src/roles/admin_pages.dart#L269) y [TeacherTasksController.java](../backend/src/main/java/com/tasklink/backend/academic/TeacherTasksController.java#L17).

## Navegación Flutter implementada

La barra inferior contiene un destino **Más** en lugar de destinos separados para mapa y perfil. El perfil también se puede abrir desde el icono del encabezado. En pantallas anchas, los destinos se muestran en una barra lateral. La definición está en [RoleShell._tabs](../flutter_app/lib/src/role_shell.dart#L176) y la construcción de la navegación en [RoleShell.build](../flutter_app/lib/src/role_shell.dart#L314).

| Rol | Destinos que aparecen en la barra inferior | Pantallas disponibles |
|---|---|---|
| Administrador | Inicio, Usuarios, Académico, Más | Dashboard, gestión de cuentas, catálogos, asignaciones y horarios, matrículas, vínculos tutor-alumno y auditoría |
| Docente | Inicio, Cursos, Asistencia, Horario, Más | Dashboard, cursos asignados, tareas y entregas, materiales, avisos enviados con respuesta del tutor, asistencia e incidencias |
| Estudiante | Inicio, Tareas, Cursos, Más | Resumen académico, tareas, cursos/materiales, notas y tardanzas |
| Tutor | Inicio, Avisos, Solicitudes, Más | Selección de estudiante vinculado, dashboard, avisos y justificaciones |

Desde **Más** se abren **Mi perfil** y **Mapa institucional**. El mapa no constituye una pestaña independiente en la implementación Flutter actual.

## Manual de usuario según la interfaz disponible

### Administrador

1. Inicia sesión con una cuenta verificada y abre **Usuarios** para revisar las cuentas. **Crear cuenta** solicita correo, nombre, contraseña inicial y rol. Las tarjetas ofrecen **Editar usuario** y **Eliminar usuario**; la cuenta propia no muestra la acción de eliminar.
2. Abre **Académico** y selecciona **Cursos**, **Secciones**, **Asignaciones**, **Horarios**, **Matrículas** o **Vínculos Tutor–Alumno**. Completa los formularios y confirma cada operación; las listas se recargan tras guardar.
3. En **Inicio**, consulta métricas de cuentas y actividad académica y abre **Ver auditoría** para revisar operaciones registradas.

Las pantallas se definen en [admin_pages.dart](../flutter_app/lib/src/roles/admin_pages.dart#L11). Las operaciones de actualización y borrado de cuenta usan [TaskLinkApi.updateAdminAccount](../flutter_app/lib/src/tasklink_api.dart#L103) y [TaskLinkApi.deleteAdminAccount](../flutter_app/lib/src/tasklink_api.dart#L122).

### Docente

1. En **Cursos**, abre una asignación propia para consultar estudiantes y tareas.
2. Publica una tarea con título, descripción y fecha límite. El servidor la ofrece a los estudiantes matriculados en esa sección.
3. Abre las entregas para consultar al estudiante, descargar el adjunto y registrar, editar o retirar una calificación con retroalimentación.
4. En **Asistencia**, selecciona una fecha para pasar lista, registrar incidencias y revisar justificaciones. Las consultas de asistencia e incidencias envían la fecha en formato ISO `YYYY-MM-DD`.
5. En **Cursos**, abre **Avisos**, redacta uno para el tutor del estudiante y consulta el historial: cada aviso muestra si está pendiente o fue respondido, la respuesta y su fecha/hora.
6. Usa **Horario** para consultar el horario docente. La gestión de materiales y avisos se encuentra dentro de la pantalla de cursos.

Puntos de entrada: [teacher_pages.dart](../flutter_app/lib/src/roles/teacher_pages.dart#L86), [TeacherAttendance](../flutter_app/lib/src/roles/teacher_pages.dart#L513) y [AttendanceController.java](../backend/src/main/java/com/tasklink/backend/attendance/AttendanceController.java#L42).

### Estudiante

1. En **Tareas**, busca por nombre de tarea o curso y usa los filtros de estado. Abre **Entregar** para enviar un comentario opcional y un archivo adjunto.
2. Usa **Ver entrega** para consultar fecha, nombre del adjunto, comentario, nota y retroalimentación cuando estén disponibles.
3. En **Cursos**, revisa cursos matriculados y **Archivos del curso**; **Descargar** guarda el material mediante el selector del sistema.
4. Desde **Inicio**, consulta el horario, avisos y acceso a **Notas y Tardanzas**.

La interfaz actual no ofrece una acción para abrir o previsualizar el adjunto de la entrega propia, ni muestra su tamaño y tipo; el backend sí expone la descarga autenticada. Los materiales se agrupan por nombre de curso, pero no se presenta la sección de cada archivo ni un filtro por curso. Véanse [StudentTasks](../flutter_app/lib/src/roles/student_pages.dart#L155), [StudentMaterial](../flutter_app/lib/src/roles/student_pages.dart#L285) y [StudentTaskSubmissionsController.java](../backend/src/main/java/com/tasklink/backend/academic/StudentTaskSubmissionsController.java#L58).

### Tutor

1. Selecciona uno de los estudiantes vinculados.
2. Consulta el dashboard de asistencia, convivencia y avance académico.
3. Abre **Avisos**, escribe una respuesta o comentario obligatorio para el docente y pulsa **Responder y confirmar**. Puedes consultar después la respuesta registrada y la fecha de envío de tu respuesta.
4. En **Solicitudes**, revisa ausencias y adjunta evidencia a una justificación.

Las pantallas se encuentran en [tutor_pages.dart](../flutter_app/lib/src/roles/tutor_pages.dart#L63); el servidor aplica la relación tutor-estudiante en [GuardianController.java](../backend/src/main/java/com/tasklink/backend/family/GuardianController.java#L22).

## Notificaciones push y ubicación

El perfil ofrece **Activar notificaciones**. Firebase Messaging solicita el permiso del sistema y registra/actualiza el token del dispositivo con el backend; al cerrar sesión se intenta desvincularlo. El backend usa Firebase Admin para el envío FCM. No se encontró una preferencia persistida independiente que recuerde un interruptor de notificaciones. Véanse [PushSession](../flutter_app/lib/src/push_session.dart#L7) y [FirebaseAdminConfiguration.java](../backend/src/main/java/com/tasklink/backend/push/FirebaseAdminConfiguration.java#L20).

En **Mapa institucional**, la persona da consentimiento explícito antes de solicitar el permiso y activar el flujo GPS. La ubicación se actualiza mientras la pantalla está abierta, la aplicación está en primer plano y el permiso está concedido; el control permite centrar en la posición del usuario. El centro y marcador institucional predeterminados corresponden a la I.E.P. Rey Josías en Cajamarca (`-7.1714604, -78.5006754`) y pueden sobrescribirse con coordenadas de compilación. No hay marcadores interiores fijos de aulas, laboratorio o biblioteca. Véase [MapPage](../flutter_app/lib/src/map_page.dart#L19).

Las consultas académicas compatibles pueden usar una caché local SQLite aislada por UID, rol y ruta, con antigüedad máxima de 24 horas. Si la caché caduca o el servicio solicitado no dispone de datos locales, se necesita conexión. No todos los formularios y operaciones están disponibles sin conexión. Véanse [AcademicRepository](../flutter_app/lib/src/local/academic_repository.dart#L23) y [LocalDatabase](../flutter_app/lib/src/local/local_database.dart#L10).

## Diseño visual y accesibilidad

La paleta y el tema Material 3 están centralizados en [app_theme.dart](../flutter_app/lib/src/design_system/app_theme.dart#L3):

| Token | Valor |
|---|---|
| Azul institucional | `#06234F` |
| Acción principal | `#005BEA` |
| Acento | `#1495E8` |
| Fondo de aplicación | `#F1F5F9` |
| Superficie | `#FFFFFF` |
| Texto principal / secundario | `#172033` / `#59697F` |
| Bordes / tinte | `#E2E8F0` / `#EAF3FF` |
| Positivo / advertencia / error | `#087451` / `#92400E` / `#B91C1C` |

La tipografía es Inter, incluida desde `assets/fonts/Inter.ttf`; las variantes de marca son `tasklink_horizontal.png`, `tasklink_icon.png` y `tasklink_vertical.png` bajo `assets/branding/`, centralizadas en [brand_artwork.dart](../flutter_app/lib/src/design_system/brand_artwork.dart#L3). El tema usa Material 3, espacios de 4–32 dp, radios de 12 y 16 dp, tarjetas blancas, controles de al menos 48 dp y componentes adaptables. Los componentes compartidos de estados, formularios, tarjetas y descargas están en [components.dart](../flutter_app/lib/src/design_system/components.dart#L1) y [academic_widgets.dart](../flutter_app/lib/src/academic_widgets.dart#L184).

Los estados transmiten texto además del color; los controles de solo icono tienen tooltips y los formularios/listas se desplazan. [design_system_test.dart](../flutter_app/test/design_system_test.dart#L114) comprueba paneles con anchos de 320, 360, 393, 430, 600 y 840 dp y texto al 150 %. Los goldens de login y dashboard están en 393 dp y los del dashboard también en 840 dp.

Evidencia visual automatizada:

![Login a 393 dp](../flutter_app/test/goldens/login_393.png)

![Dashboard a 393 dp](../flutter_app/test/goldens/dashboard_393.png)

![Dashboard a 840 dp](../flutter_app/test/goldens/dashboard_840.png)

El arranque muestra el isotipo centrado y escribe “TaskLink” letra por letra cada 85 ms; “Task” usa `#06234F`, “Link” usa `#005BEA` y el subtítulo aparece con opacidad suave. La animación inicial dura aproximadamente 1,8 s; la pantalla mantiene la barra de progreso durante la inicialización de Firebase/API y la restauración de sesión. El saludo “Bienvenido: <nombre>” se muestra una vez al crear `RoleShell`, usando como respaldo el usuario del correo y luego la etiqueta del rol; no se repite al cambiar de pestaña. La marca usa `BrandArtwork` y `pubspec.yaml` registra `assets/branding/`. Referencias: [_BrandStartup](../flutter_app/lib/main.dart#L234), [RoleShell.initState](../flutter_app/lib/src/role_shell.dart#L78) y [pubspec.yaml](../flutter_app/pubspec.yaml#L1).

## Demostración

El backend incluye un runner opcional que puede crear o recuperar **Ciencia y Tecnología (prueba)**, la sección **4 / B (prueba)**, una asignación docente, una matrícula y **Investigar el ciclo del agua (prueba)**. No es una carga automática por Flyway ni se habilita con la configuración predeterminada: requiere activar bootstrap y demo, y configurar UIDs de cuentas activas con roles docente y estudiante. La sección de demo usa el año actual y, por el constructor predeterminado, el periodo queda como el año (por ejemplo, `2026`), no como `2026-1`. Véanse [DemoAcademicData.java](../backend/src/main/java/com/tasklink/backend/academic/DemoAcademicData.java#L20) y [application.properties](../backend/src/main/resources/application.properties#L18).

Para discrepancias verificadas, endpoints y evidencia de pruebas consulta [AUDITORIA_FINAL.md](./AUDITORIA_FINAL.md). Para configuración, versiones, estructura y despliegue consulta [ARQUITECTURA_Y_UBICACIONES.md](./ARQUITECTURA_Y_UBICACIONES.md).
