# TaskLink para la Institución Educativa Rey Josías

TaskLink organiza la consulta académica, las tareas y la comunicación con
tutores. La aplicación Flutter para Android usa el identificador
`pe.tasklink.mobile`. El repositorio también contiene una aplicación Kotlin
anterior en `app/`. Las instrucciones vigentes se refieren a `flutter_app/`.

## Estructura y tecnologías

| Carpeta | Responsabilidad |
| --- | --- |
| `flutter_app/lib/src/roles` | Pantallas que corresponden al rol autorizado. |
| `flutter_app/lib/src/local` | Consultas remotas con recuperación desde SQLite mediante sqflite. |
| `flutter_app/lib/src` | Sesión, cliente HTTP, componentes, navegación, mapa y FCM. |
| `backend/src/main/java` | API Spring Boot en Java 21, validación, autorización y lógica académica. |
| `backend/src/main/resources/db` | Migraciones Flyway para H2 y PostgreSQL. |
| `backend/src/test` y `flutter_app/test` | Pruebas de contratos, seguridad, persistencia y lógica del cliente. |

## Manual de usuario

Ingresa con tu correo y contraseña institucional. Si recibes un correo de
verificación, abre el enlace antes de volver a iniciar sesión. El menú
muestra las funciones disponibles para el rol de tu cuenta. **Más** contiene
el perfil y el mapa institucional. También puedes abrir el perfil desde el
icono de cuenta del encabezado. En el perfil, **Acerca de TaskLink** muestra la identidad de la aplicación.

- **Administrador.** Abre **Usuarios** para revisar cuentas y **Académico**
  para gestionar catálogos y relaciones. El **Dashboard** muestra datos del
  servidor. Cuando una operación requiere motivo, escribe una descripción
  concreta para el registro de auditoría.
- **Docente.** Selecciona tu curso y sección en **Cursos**. Desde esa
  pantalla puedes publicar tareas, revisar entregas y abrir los materiales.
  Usa la fecha correspondiente en **Asistencia** y abre **Horario** para
  consultar las clases programadas. Revisa las justificaciones desde el
  inicio docente.
- **Estudiante.** Consulta el horario en **Inicio**. En **Tareas**, busca por
  nombre de actividad o curso y usa los filtros de estado. Abre **Entregar**
  para enviar un comentario o un adjunto. Usa **Ver entrega** para revisar
  el envío. Abre **Cursos** para descargar los recursos
  disponibles.
- **Tutor.** Selecciona al estudiante vinculado. Consulta ausencias,
  tardanzas y notas. En **Avisos**, abre el mensaje y confirma su lectura
  cuando corresponda. En **Solicitudes**, selecciona una falta y sube
  la evidencia.

El indicador de sincronización muestra la última actualización de las
consultas disponibles localmente. Pulsa **Actualizar** para pedir datos al
servidor. La lectura local requiere una sesión previamente autorizada y un
resultado sincronizado durante las últimas 24 horas. Las entregas y los
archivos se gestionan en línea.

## Seguridad y persistencia

Firebase Authentication emite la identidad. Spring Security verifica el
token y el backend aplica permisos de cuenta, rol y relación académica.
Un tutor consulta datos de estudiantes vinculados y un docente opera sus
asignaciones. Las pruebas automatizadas ejercitan esos límites.

La caché SQLite utiliza una clave compuesta por UID, rol y consulta. El
resumen de tareas guarda información de la actividad y el estado de entrega.
Las notas numéricas, la retroalimentación, los comentarios de entrega y
los archivos privados se consultan en la API. El cierre de sesión limpia
los datos locales del usuario y bloquea las escrituras que hayan quedado
en curso para esa sesión.

## Instalación, evaluación y límites

La guía de instalación, modelo relacional, copia de seguridad, despliegue
HTTPS y firma está en [Despliegue de TaskLink](DESPLIEGUE_TASKLINK.md). El
recorrido académico en Android requiere cuentas de prueba para los cuatro
roles, datos ficticios, un dispositivo accesible y configuración Firebase
correspondiente al paquete Flutter.

La caché permite consultar tareas, horarios y cursos estudiantiles, además
del horario y las asignaciones docentes. Los catálogos administrativos se
consultan en línea. El mapa requiere coordenadas institucionales
confirmadas. Para las notificaciones deben probarse el permiso del sistema,
la recepción y la desvinculación tras cerrar sesión en un dispositivo real.

La separación entre H2 y el perfil PostgreSQL permite conservar el entorno
de desarrollo y preparar un motor persistente para producción. La
autorización se aplica en la API y se vuelve a comprobar con cada operación
remota.

## Evidencia automatizada

- Maven ejecutó 108 pruebas con cero fallos, errores y omisiones. La
  suite incluye autenticación, roles, contratos académicos, adjuntos y
  el filtro de asistencia previo a la paginación.
- Flutter ejecutó 13 pruebas, incluidas consultas SQLite reales en
  Windows. Se comprobó la sincronización, caducidad, aislamiento,
  invalidación por 401/403 y rechazo de escrituras tardías tras el cierre
  de sesión.
- Gradle generó un APK Android debug. ADB devolvió una lista vacía.
  La instalación, las pruebas visuales de los cuatro roles, el selector
  de archivos Android y las pruebas Firebase y de ubicación de extremo
  a extremo están pendientes.
- El perfil de producción arrancó localmente con PostgreSQL 17.12.
  Flyway aplicó las cinco migraciones sobre una base vacía y las validó
  en el segundo arranque. Hibernate validó el esquema y `/api/health`
  devolvió `UP`. La instancia temporal se detuvo al terminar.
