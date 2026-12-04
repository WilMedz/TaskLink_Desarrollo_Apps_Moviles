# Flujo de uso de TaskLink

## Acceso

Cada persona inicia sesión con su cuenta institucional. TaskLink verifica el correo y consulta el rol y el estado de la cuenta en el servidor. Al entrar, el inicio muestra la acción principal del rol. Para cambiar de cuenta, usa **Perfil → Cerrar sesión**. Si el correo está pendiente de verificación, confírmalo y vuelve a iniciar sesión. Si falla la conexión, recupera el acceso al servidor y reintenta.

| Rol | Acción principal | Accesos de la barra inferior | Resultado del recorrido actual |
| --- | --- | --- | --- |
| Administrador | **Revisar usuarios** | Inicio, Usuarios, Asignar, Matrículas, Perfil | El docente tiene su curso asignado y el estudiante pertenece a la sección. |
| Docente | **Ver mis cursos** | Inicio, Mis cursos, Horario, Mapa, Perfil | Publica tareas, revisa adjuntos y registra calificaciones en sus propios cursos. |
| Estudiante | **Ver tareas** | Inicio, Tareas, Mi sección, Mapa, Perfil | Comprueba su envío, nota y retroalimentación en **Ver entrega**. |
| Tutor | **Ver mi perfil** | Inicio, Mapa, Perfil | Puede consultar su cuenta y sus preferencias o explorar el mapa. |

## Recorrido académico

```mermaid
flowchart TD
    A["Administrador revisa cuentas activas"] --> B["Administrador asigna curso y matricula en la misma sección"]
    B --> C["Docente abre su curso y publica"]
    C --> D["Estudiante entrega desde Por entregar"]
    D --> E["Docente revisa la entrega y califica"]
    E --> F["Estudiante consulta nota y retroalimentación"]
```

### Administrador

1. En **Usuarios**, comprueba que el docente y el estudiante tengan su rol correspondiente y estén activos. Pulsa **Continuar a asignaciones**.
2. Elige al docente, el curso y la sección. **Crear curso** y **Crear sección** registran y seleccionan la nueva opción si falta. Confirma el grado y el año escolar antes de pulsar **Guardar asignación**.
3. Cuando se confirme el guardado, pulsa **Matricular en esta sección**. Matrículas abre con esa sección seleccionada. También puedes abrir **Matrículas** desde Inicio o la barra y elegirla manualmente.
4. Elige al estudiante y pulsa **Guardar matrícula**. La confirmación indica que puedes matricular a otro estudiante en la misma sección.
5. Si faltan docentes o estudiantes, usa **Revisar usuarios** para comprobar las cuentas. Si faltan secciones en Matrículas, **Ir a asignaciones** lleva al formulario donde puedes crearlas.

### Docente

1. En **Mis cursos**, identifica el curso por nombre, grado, sección y año escolar. Pulsa **Abrir curso**.
2. Consulta **Tareas publicadas** de ese curso. Si es la primera actividad, pulsa **Publicar tarea**.
3. Escribe el título, agrega instrucciones si son necesarias y pulsa **Elegir fecha límite**. Selecciona el día en el calendario y confirma la fecha.
4. Pulsa **Publicar**. La app confirma la publicación y muestra la tarea en **Tareas publicadas**. El servidor ya la ofrece en **Tareas** a los estudiantes matriculados en esa sección.
5. En **Tareas publicadas**, pulsa **Ver entregas** en la actividad que deseas revisar. La lista muestra el estudiante, la fecha y el estado del envío.
6. Si la entrega incluye un archivo, pulsa **Abrir adjunto** para revisarlo con una aplicación compatible del teléfono. Pulsa **Calificar**, elige una nota entera de 0 a 20, agrega retroalimentación si corresponde y pulsa **Guardar calificación**. Usa **Editar calificación** para corregirla después.
7. Si no aparece el curso, solicita a administración que compruebe la asignación y pulsa **Actualizar mis cursos**. Si llegó un nuevo envío, pulsa **Actualizar entregas**.

### Estudiante

1. Abre **Tareas**. Las actividades pendientes aparecen en **Por entregar**, seguidas por **Entregadas**. La tarjeta muestra el curso, la sección, la fecha límite y las instrucciones.
2. Toca **Entregar tarea**. Puedes agregar un comentario y adjuntar una foto o un archivo de hasta 10 MB. Comprueba el nombre del adjunto antes de pulsar **Confirmar entrega**.
3. La tarea pasa a **Entregadas** con el estado **Entregada** o **Entregada tarde**. Pulsa **Ver entrega** para consultar el comentario, la fecha, el estado y el nombre del archivo guardado. Ante un reintento del mismo envío, el backend conserva una sola entrega por estudiante y tarea.
4. Vuelve a abrir **Ver entrega** después de la revisión docente para consultar tu nota y retroalimentación. Mientras el docente revisa tu envío, verás **Pendiente de calificación**.
5. Si faltan tareas, usa **Actualizar tareas** y comprueba **Mi sección**. Si la sección aparece, el docente puede confirmar que publicó para ese grado, sección y año. Si falta la sección, solicita a administración que revise tu matrícula.

### Tutor

El espacio familiar ofrece **Ver mi perfil** y **Mapa**. El inicio indica que el seguimiento académico familiar está pendiente. El recorrido previsto empieza con un vínculo autorizado entre tutor y estudiante. Después, el tutor podrá abrir la ficha del estudiante vinculado y consultar sus datos académicos en modo de solo lectura. El registro de vínculos y esa consulta quedan pendientes.

## Herramientas y estados comunes

- **Actividades locales y Horario local.** Desde Inicio, administración y docencia pueden gestionar información que se guarda en el dispositivo. Los estudiantes reciben las tareas compartidas desde **Mis cursos**.
- **Mapa.** Puedes explorar el mapa y activar tu ubicación si otorgas el permiso y el consentimiento.
- **Perfil.** Consulta la cuenta activa, ajusta las preferencias disponibles y cierra sesión. La preferencia de notificaciones se guarda. El envío de avisos académicos queda pendiente.
- **Carga y errores.** Espera la confirmación al guardar, publicar o entregar. Ante fallas de conexión, usa **Reintentar**. Los estados vacíos indican la acción que sirve para continuar según el rol.

## Prueba con la base demo

La demo ya contiene a **Marcos Rivas (prueba)** y **Lucía Torres (prueba)**, una asignación docente, una matrícula para **4.º B (prueba)** y la tarea **Investigar el ciclo del agua (prueba)**. Usa un curso o una sección nuevos para probar el alta administrativa de principio a fin. Si la tarea precargada ya está entregada, publica una nueva desde el curso de prueba.

| Caso | Acción en el dispositivo | Resultado esperado |
| --- | --- | --- |
| Entrada por rol | Iniciar sesión con cada cuenta | Cada inicio muestra la acción principal y los accesos de su rol. |
| Asignación y matrícula | Revisar usuarios, crear un curso y una sección, asignar al docente y pulsar **Matricular en esta sección** | La matrícula abre con el año, grado y sección que se acaban de asignar. |
| Consulta docente | Entrar en **Mis cursos → Abrir curso** en la asignación precargada | Aparece **Investigar el ciclo del agua (prueba)** en **Tareas publicadas**. |
| Nueva publicación | Elegir una fecha en el calendario y publicar una tarea diferente en el curso demo | La tarea aparece en el curso y en **Por entregar** para el estudiante matriculado. |
| Entrega y comprobante | Enviar un PDF y abrir **Ver entrega** | La tarea pasa a **Entregadas** y el comprobante muestra el nombre del archivo, la fecha y el estado. |
| Revisión y calificación | Desde el docente, entra a **Mis cursos → Abrir curso → Ver entregas**, abre el PDF y guarda una nota con retroalimentación | La tarjeta de la entrega muestra la nota guardada. |
| Consulta de la nota | Regresa al rol estudiante y abre **Ver entrega** de la misma tarea | Aparecen la nota y la retroalimentación guardadas por el docente. |
| Espacio familiar | Entrar como tutor y navegar por Inicio, Mapa y Perfil | La cuenta puede usar esos accesos y ver el estado del seguimiento académico. |

## Continuación del flujo académico

La consulta académica del tutor sigue pendiente. Dependerá de los vínculos autorizados y de los datos que se encuentren disponibles para cada estudiante.
