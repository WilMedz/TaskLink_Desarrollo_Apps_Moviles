# Diseño de TaskLink

## Identidad

TaskLink presenta la jornada escolar como un espacio de trabajo institucional.
El azul oscuro identifica los encabezados de mayor jerarquía. El azul principal
identifica las acciones. Las superficies blancas y los bordes discretos
favorecen la lectura de listas, horarios y formularios. Las tres variantes originales de TaskLink dan identidad al acceso, el arranque, Android y la sección Acerca de TaskLink.

| Función | Color |
| --- | --- |
| Azul institucional | `#06234F` |
| Acción principal | `#005BEA` |
| Acento | `#1495E8` |
| Fondo y superficie | `#F1F5F9` y `#FFFFFF` |
| Texto y metadatos | `#172033` y `#59697F` |
| Bordes | `#E2E8F0` |
| Estado positivo, advertencia y error | `#087451`, `#92400E` y `#B91C1C` |

Inter está incluida en `flutter_app/assets/fonts`, junto con su licencia SIL
Open Font License. Los títulos principales usan 32 o 26 sp, los encabezados
20 sp, los registros 16 sp, el cuerpo 14 o 16 sp y los metadatos 12 sp. Los
pesos varían según la función y la escala respeta el tamaño de texto del sistema.
[Fuente y licencia de Inter](https://github.com/google/fonts/tree/main/ofl/inter).

## Sistema de diseño

`lib/src/design_system/app_theme.dart` define paleta, tipografía, espaciado
de 4 a 32 dp, radios de 12 y 16 dp y estilos Material 3. El paquete
`material_ui` se usa tanto en las pantallas como en los componentes.

- `components.dart` contiene el identificador, los encabezados, la cuadrícula
  adaptable, las etiquetas de estado, los accesos y los paneles de mensajes.
- `academic_widgets.dart` implementa la composición de registros y subpantallas,
  carga, búsqueda por página, paginación, actualización y formularios. Los
  formularios largos se abren en panel inferior desplazable y los cortos en
  diálogo. Los selectores de calendario y hora conservan los formatos de la API.
- Las operaciones con archivos conservan el selector del sistema, muestran
  el nombre elegido y esperan la confirmación de la operación. Los motivos
  obligatorios y las validaciones de datos se conservan en los formularios.
- Durante una actualización se mantiene el indicador hasta que termina la
  solicitud. Ante una respuesta denegada se sustituye el contenido por el error.
  La caché expirada tiene un mensaje propio y los datos locales vigentes
  muestran el estado y la fecha de sincronización.

## Navegación y pantallas

| Rol | Destinos principales | Flujos revisados |
| --- | --- | --- |
| Administrador | Inicio, Usuarios, Académico | Indicadores, auditoría, cuentas, cursos, secciones y periodos, asignaciones, horarios, matrículas y vínculos. |
| Docente | Inicio, Cursos, Asistencia, Horario | Resumen por sección, tareas, entregas, calificación, materiales, avisos, asistencias, incidencias y justificaciones. |
| Estudiante | Inicio, Tareas, Cursos | Jornada del día, horario semanal, materiales, búsqueda y filtros, entrega con adjuntos, detalle, notas y tardanzas. |
| Tutor | Inicio, Avisos, Solicitudes | Selector de estudiante, indicadores, lectura, incidencias notificadas y envío de evidencia. |

**Más** contiene perfil y mapa. El encabezado ofrece acceso directo al perfil
y a la activación de notificaciones. El sistema conserva las pestañas visitadas
y usa una barra lateral a partir de 720 dp. Los avisos FCM se enrutan mediante
destinos identificados por nombre. El perfil utiliza el nombre de la sesión
cuando existe, el correo y el rol. El cierre de sesión pide confirmación.

El acceso usa el logotipo horizontal sobre un fondo claro y conserva
Firebase, la recuperación de sesión y las validaciones. El isotipo
acompaña la inicialización y los encabezados compactos. La variante
vertical se encuentra en **Perfil → Acerca de TaskLink**.
Los tres PNG originales mantienen sus dimensiones y sus nombres de
archivo, que llegaron con extensión doble. Android usa copias derivadas
del isotipo en cinco densidades y una capa adaptativa con margen de
seguridad para el recorte del sistema. El mapa conserva Google Maps y la autorización de
ubicación. Sin configuración muestra un estado explicativo. El marcador de sede
se muestra cuando se proporcionan sus coordenadas institucionales.

## Accesibilidad y evidencias

Los estados incluyen texto junto al color. Los botones principales usan un
área táctil de 48 dp y los controles de solo icono incluyen descripciones.
Las listas y formularios se desplazan y la cuadrícula reduce columnas cuando
hay menos espacio. La verificación incluye anchos de 320, 360, 393, 430, 600
y 840 dp con escala de texto de 150 %.

Los goldens usan registros ficticios exclusivamente dentro de la prueba
`design_system_test.dart`. Representan la composición y los componentes del
panel en dos tamaños, con las fuentes del proyecto.

![Acceso con la marca original a 393 dp](../flutter_app/test/goldens/login_393.png)

![Panel de referencia a 393 dp](../flutter_app/test/goldens/dashboard_393.png)

![Panel de referencia a 840 dp](../flutter_app/test/goldens/dashboard_840.png)

La búsqueda administrativa filtra la página consultada. La auditoría completa
en un teléfono requiere la cuenta institucional de prueba para cada rol.
La cartografía y la recepción de notificaciones dependen de los permisos y la
configuración del entorno.
