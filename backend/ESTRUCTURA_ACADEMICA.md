# Base del flujo académico de TaskLink

El backend usa `UserAccount` como identidad local del UID de Firebase. `TeachingAssignment` sigue identificando al docente, curso y sección. `StudentEnrollment` sigue identificando a los estudiantes de cada sección. Los modelos nuevos reutilizan esas relaciones y conservan los IDs del esquema anterior.

## Paquetes y reglas

| Paquete | Persistencia | Alcance y permisos |
| --- | --- | --- |
| `academic` | `SchoolSection` con año y periodo | Administración registra las secciones. Las rutas de secciones y asignaciones devuelven `period` como campo adicional. Una sección se identifica por año, periodo, grado y nombre. |
| `academic.schedule` | `ClassSchedule` por asignación | El administrador crea, edita, elimina y consulta bloques. El docente consulta sus asignaciones. El estudiante consulta las de sus secciones matriculadas. Se rechazan solapamientos dentro de la misma asignación. |
| `family` | `GuardianStudentLink`, `GuardianNotice` | Administración vincula o desvincula al tutor y al estudiante. El docente de la asignación envía un aviso sobre un estudiante matriculado. Cada tutor vinculado recibe su propio registro y puede confirmar la lectura. Al desvincularlo termina su acceso. |
| `attendance` | `AttendanceRecord`, `IncidentRecord`, `AbsenceJustification` | Cada asistencia es única por asignación, estudiante y fecha. Las incidencias se reservan al docente de la asignación, al tutor vinculado y a administración. El tutor adjunta evidencia a una falta del estudiante vinculado. El docente de la asignación aprueba y cambia el estado a `JUSTIFICADA` en la misma transacción. |
| `academic.material` y `academic.files` | `CourseMaterial`, datos compartidos de archivo | El docente publica archivos en una asignación propia. Los estudiantes matriculados consultan y descargan su material. Los listados consultan metadatos y la descarga accede al binario. |
| `audit` | `AuditLog` | La bitácora conserva el UID y rol al momento del cambio, la acción, la entidad, su ID, el motivo y la fecha y hora. Administración consulta las entradas paginadas. |

## Rutas disponibles en este bloque

| Rol | Método | Ruta |
| --- | --- | --- |
| Administrador | GET, POST | `/api/admin/teaching-assignments/{assignmentId}/schedule` |
| Administrador | PUT, DELETE | `/api/admin/teaching-assignments/{assignmentId}/schedule/{slotId}` |
| Docente | GET | `/api/teacher/schedule` |
| Estudiante | GET | `/api/student/schedule` |

Un bloque se envía como `{"dayOfWeek":"MONDAY","startTime":"08:00","endTime":"09:00","room":"Aula 4"}`. Los horarios usan días ISO y horas locales de la institución. Para una sección nueva, `POST /api/admin/sections` acepta `period`, por ejemplo `"2026-1"`. Una solicitud de un cliente anterior registra el año como periodo.

## Contratos HTTP de familia, asistencia, materiales y auditoría

Todas las rutas requieren el JWT de Firebase de una cuenta activa y con correo verificado. Los UID de la ruta o del cuerpo señalan registros dentro del alcance autorizado. El UID que identifica a quien realiza la operación proviene del JWT.

### Familia

| Rol | Método | Ruta | Datos |
| --- | --- | --- | --- |
| Admin | GET, POST | `/api/admin/guardian-links` | GET admite `page`, `size`. POST recibe `guardianUid`, `studentUid`. |
| Admin | DELETE | `/api/admin/guardian-links/{id}` | ID del vínculo. |
| Tutor | GET | `/api/tutor/students` | Estudiantes activos vinculados a la cuenta. |
| Docente | POST | `/api/teacher/teaching-assignments/{assignmentId}/guardian-notices` | `studentUid`, `message`. Un aviso por tutor activo vinculado. |
| Tutor | GET | `/api/tutor/notices` | GET admite `page`, `size`. |
| Tutor | PUT | `/api/tutor/notices/{id}/read` | Devuelve el aviso con la primera fecha de lectura. |

### Asistencia, incidencias y evidencia

En las rutas siguientes, `{assignmentId}` corresponde a una asignación propia del docente. El identificador de asistencia se mantiene asociado al estudiante y a la fecha que se registraron al crearla.

| Rol | Método | Ruta | Datos |
| --- | --- | --- | --- |
| Docente | GET, POST | `/api/teacher/teaching-assignments/{assignmentId}/attendance` | GET requiere `date`. POST recibe `studentUid`, `date`, `status` con valor `PRESENTE`, `TARDANZA` o `FALTA`. |
| Docente | PUT, DELETE | `/api/teacher/teaching-assignments/{assignmentId}/attendance/{id}` | PUT recibe `status` y `reason`. DELETE recibe `reason` y elimina la justificación asociada si existe. |
| Docente | GET, POST | `/api/teacher/teaching-assignments/{assignmentId}/incidents` | GET requiere `date`. POST recibe `studentUid`, `date`, `description`. |
| Docente | PUT, DELETE | `/api/teacher/teaching-assignments/{assignmentId}/incidents/{id}` | PUT recibe `date`, `description` y `reason`. DELETE recibe `reason`. |
| Admin | GET | `/api/admin/incidents` | GET admite `page`, `size`. |
| Estudiante | GET | `/api/student/attendance`, `/api/student/grades` | Historial propio paginado. |
| Tutor | GET | `/api/tutor/students/{studentUid}/attendance`, `/api/tutor/students/{studentUid}/incidents` | Registros del estudiante vinculado. Asistencia admite `page`, `size`. |
| Tutor | POST | `/api/tutor/attendance/{id}/justification` | Multipart con `file` para una `FALTA` del estudiante vinculado. |
| Docente | GET | `/api/teacher/teaching-assignments/{assignmentId}/justifications` | Justificaciones de faltas pendientes de revisión en la asignación. |
| Docente | GET | `/api/teacher/teaching-assignments/{assignmentId}/attendance/{id}/justification/evidence` | Descarga de la evidencia adjunta. |
| Docente | PUT | `/api/teacher/teaching-assignments/{assignmentId}/attendance/{id}/justification/approve` | Recibe `reason`. Registra la aprobación, cambia a `JUSTIFICADA` y guarda auditoría en la misma transacción. |

Las fechas se envían como `AAAA-MM-DD`. La evidencia puede pesar hasta 10 MB. El servidor registra su fecha y hora de presentación. El historial del estudiante contiene asistencia y notas propias. Las incidencias tienen rutas exclusivas de administración, del docente asignado y del tutor vinculado.

### Material, calificaciones y auditoría

| Rol | Método | Ruta | Datos |
| --- | --- | --- | --- |
| Docente | GET, POST | `/api/teacher/teaching-assignments/{assignmentId}/materials` | GET lista metadatos. POST recibe multipart con `title` y `file`. |
| Docente | DELETE | `/api/teacher/teaching-assignments/{assignmentId}/materials/{materialId}` | ID del material de la asignación. |
| Estudiante | GET | `/api/student/materials`, `/api/student/materials/{materialId}/download` | Listado y descarga según matrícula. |
| Docente | PUT, DELETE | `/api/teacher/tasks/{taskId}/submissions/{submissionId}/grade` | PUT recibe `grade` de 0 a 20 y `feedback` opcional. La primera calificación conserva el contrato anterior. Cualquier cambio de nota o retroalimentación adjunta `reason`. DELETE recibe `reason` y retira la nota y la retroalimentación de la entrega. |
| Admin | GET | `/api/admin/audit-logs` | Entradas ordenadas por las más recientes. GET admite `page`, `size`. |

El motivo es obligatorio para las operaciones indicadas y admite hasta 1000 caracteres. La aprobación y las modificaciones o eliminaciones auditadas se guardan junto con su entrada de bitácora en una sola transacción. Al retirar una nota se conservan la entrega y su adjunto. Los consumidores actuales que editan una nota deben enviar el nuevo campo `reason`.

### Dashboards

| Rol | Ruta GET | Resumen |
| --- | --- | --- |
| Tutor | `/api/tutor/students/{studentUid}/dashboard` | Tardanzas, faltas, justificadas, incidencias, promedio histórico de notas calificadas y progreso de entregas en las secciones vigentes. |
| Admin | `/api/admin/dashboard` | Cuentas activas por rol, cursos, secciones, asignaciones, matrículas, tareas publicadas, entregas, calificaciones, incidencias y totales por estado de asistencia. |
| Docente | `/api/teacher/teaching-assignments/{assignmentId}/dashboard` | Matrículas activas de la sección, tareas publicadas, entregas, calificaciones, promedio, asistencia, incidencias y materiales de la asignación propia. |

El progreso de entregas distingue publicadas, entregadas y pendientes. El promedio es nulo cuando aún no hay calificaciones. El dashboard del tutor contiene totales y promedios, con acceso limitado al estudiante vinculado.

## Actualización de H2

Flyway administra el esquema al iniciar. V1 adopta las tablas del backend anterior, V2 agrega el periodo, V3 crea las tablas de la nueva base académica y V4 incorpora la fecha de la incidencia. Para las secciones existentes, el periodo se completa con el año escolar. Se conservan las claves y los datos históricos. Si se usa un archivo H2 local, guarda una copia de `data/tasklink.mv.db` con el backend detenido antes de iniciar la nueva versión.

```powershell
cd backend
.\mvnw.cmd test
```

Las pruebas de integración incluyen una base H2 nueva y una base de archivo con registros del esquema anterior. Las pruebas de rutas conservan el flujo de JWT y verifican la pertenencia del docente o estudiante a los horarios devueltos.
