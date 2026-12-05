# Despliegue local de validación

TaskLink se ejecuta como una app Flutter Android y una API Spring Boot Java 21.
Flutter obtiene una credencial de Firebase Authentication y la envía a la API.
El backend valida la identidad y verifica la cuenta y sus permisos antes de
consultar la base de datos. SQLite guarda consultas académicas por sesión,
usuario, rol y ruta. Las entregas, calificaciones detalladas y descargas se
consultan en la API.

## Instalación y comprobación

- En `backend`, ejecutar `mvnw.cmd test` y `mvnw.cmd spring-boot:run` con Java 21.
  El perfil predeterminado conserva H2 y la ruta de datos existente.
- En `flutter_app`, ejecutar `flutter pub get`, `flutter analyze` y `flutter test`.
  Para Android por USB, ejecutar `adb reverse tcp:8080 tcp:8080` y
  `flutter run --dart-define=API_URL=http://127.0.0.1:8080/api/`.
- Iniciar sesión con una cuenta Firebase verificada y dada de alta en el backend.
  Validar el acceso de administrador, docente, estudiante y tutor con usuarios
  distintos. Para validar SQLite, cargar primero los datos, interrumpir la red
  durante la sesión, refrescar y comprobar el indicador de caché. Cerrar sesión
  e iniciar sesión con otra cuenta para comprobar el aislamiento.
- Para configurar el marcador del colegio, proporcionar las coordenadas reales
  mediante `TASKLINK_SCHOOL_LATITUDE` y `TASKLINK_SCHOOL_LONGITUDE` como
  `--dart-define`. La pantalla actual usa Google Maps y requiere su clave local.

## Producción

En `backend`, copiar `.env.example` a `.env` y configurar una contraseña
aleatoria y el ID del proyecto Firebase. Docker Compose prepara PostgreSQL con
un volumen persistente, ejecuta Flyway al arrancar y publica el backend en
`127.0.0.1:8080`. Para un proveedor con PostgreSQL administrado, configurar
`SPRING_PROFILES_ACTIVE=prod`, `TASKLINK_DATABASE_URL`, `TASKLINK_DB_USER` y
`TASKLINK_DB_PASSWORD`. Usar TLS con verificación del servidor en el JDBC si la
base está fuera de la red privada.

Antes de publicar, configurar el dominio y un proxy HTTPS que reenvíe a
`127.0.0.1:8080` y establezca sus propias cabeceras de reenvío. Comprobar
`/api/health` y al menos una consulta autenticada. Configurar la URL de Flutter
como `https://<dominio>/api/`. Para FCM, montar la cuenta de servicio en modo
de solo lectura y apuntar `FIREBASE_SERVICE_ACCOUNT` a la ruta montada. La
identidad debe pertenecer al mismo proyecto configurado para Authentication.

## Modelo y migración

Las cuentas referencian matrículas, asignaciones docentes, vínculos familiares
y dispositivos. Las asignaciones relacionan cursos y secciones con horarios,
tareas, asistencia, incidencias y materiales. Las entregas referencian a la
tarea y al estudiante. Las justificaciones referencian registros de asistencia.

Para el respaldo de PostgreSQL, generar un dump en formato custom con
`pg_dump --format=custom --file=tasklink.dump` y probar `pg_restore` en una
base independiente. Proteger los dumps como datos institucionales. Para migrar
desde H2, copiar primero sus archivos con el backend detenido. Migrar desde
esa copia a una base PostgreSQL de ensayo, creada por Flyway. Conservar las
claves primarias, importar en orden de dependencias y restablecer las
secuencias de identidad. Convertir los ENUM a texto validado y transferir los
LOB mediante JDBC como flujos. Comparar recuentos, relaciones y hashes de
adjuntos antes de la puesta en producción. Falta ejecutar y validar el proceso
con una copia representativa.

## Firma pendiente de autorización

Usar el keystore existente y el alias `tasklink`. Configurar
`flutter_app/android/key.properties` localmente con `storeFile`, `storePassword`,
`keyAlias` y `keyPassword`. Verificar SHA-1 y SHA-256 con `keytool -list -v` y
registrarlos para el paquete `pe.tasklink.mobile` según los proveedores Firebase
que utilice la app. Tras la autorización, generar el APK y el AAB release con
la URL HTTPS definitiva. Verificar la firma e instalar el APK en un dispositivo
de prueba para comprobar los flujos sin USB.

## Recorridos para la sustentación

| Rol | Recorrido de validación |
| --- | --- |
| Administrador | Revisar indicadores, gestionar usuarios, abrir catálogos, crear una asignación y revisar auditoría. |
| Docente | Abrir cursos y horario, publicar una tarea, evaluar una entrega, registrar asistencia y revisar una justificación. |
| Estudiante | Consultar el horario y los cursos, filtrar tareas, entregar una tarea, abrir el detalle y descargar un material. |
| Tutor | Seleccionar un estudiante vinculado, abrir un aviso, confirmar lectura y adjuntar evidencia para una falta. |

En el dispositivo, repetir la consulta después de perder la red y comprobar la
fecha de sincronización. Probar una sesión distinta, los permisos Android y
notificaciones FCM en primer plano, segundo plano y con la app cerrada. Para
verificar integridad de archivos, comparar el hash del archivo descargado con
el original de prueba. Usar datos ficticios en la sustentación.

## Alternativa cartográfica

OpenStreetMap con flutter_map es compatible con una consulta interactiva de
la sede sin clave de Google. El servidor raster público exige atribución
visible, identificación de la aplicación y respeto de las cabeceras de caché.
El servicio público tiene capacidad limitada y prohíbe la descarga masiva o la
precarga para mapas offline. Para uso institucional debe evaluarse el volumen
esperado y el proveedor de teselas antes de cambiar la implementación.
[Política oficial de teselas](https://operations.osmfoundation.org/policies/tiles/).
[Integración de OpenStreetMap en flutter_map](https://docs.fleaflet.dev/tile-servers/using-openstreetmap-direct).

## Opciones de alojamiento

- **Render.** Admite Docker y PostgreSQL administrado. El plan gratuito
  permite una demostración breve. La base gratuita caduca a los 30 días.
  El servicio web de pago parte de USD 7 al mes y PostgreSQL se cotiza
  aparte. [Docker en Render](https://render.com/hosting/docker).
- **Railway.** Hobby parte de USD 5 al mes y aplica esa cuota al consumo.
  Estimar el total de CPU, RAM, volumen y transferencia para la API y
  PostgreSQL antes de elegirlo. [Precios de Railway](https://docs.railway.com/pricing).

Para la institución, la selección del proveedor depende del presupuesto,
la retención de copias, el manejo de datos institucionales y la capacidad
de memoria que se mida con una carga representativa.
