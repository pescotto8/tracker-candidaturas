# Tareas v2.0 (JDBC + JavaFX)

Código generado con ayuda de Claude (Anthropic) y revisado por el equipo. Cada tarea va en su rama y se integra en `main` con pull request. Base de datos: MySQL.

| Rama | Responsable | Contenido |
|------|-------------|-----------|
| feature/v2-base-datos | Pablo | schema.sql inicial, driver MySQL, configuración externalizada (hecho, sustituido después) |
| feature/v2-modelo | Pablo | Modelo inicial de empresas, ofertas y entrevistas (hecho, sustituido después) |
| feature/v2-repositorios | Pablo | Primeros repositorios JDBC con filtros y JOIN (hecho, sustituido después) |
| feature/v2-servicios | Pablo | Primeros servicios, validaciones e importación (hecho, sustituido después) |
| refactor/retirar-v1 | Pablo | Eliminar la CLI y el código anterior |
| feature/v2-ui | David | Aplicación JavaFX: pantallas FXML, controladores, repositorios y servicios |
| feature/v2-importador-csv | Pablo | Esquema idempotente, importación del CSV de la v1.0 sin duplicados, configuración |
| feature/v2-tests | Pablo | Tests de validaciones e importación |
| docs/readme-v2 | Pablo y David | README y tabla de contribuciones |

Después: vídeo de la aplicación y tag `v2.0` en `main`.


# Tareas v3.0 (Hibernate + JavaFX avanzado + IA local)

Código generado con ayuda de Claude (Anthropic) y revisado por el equipo (ver AGENTS.md).

| Rama | Responsable | Contenido |
|------|-------------|-----------|
| feature/v3-hibernate | Pablo | Hibernate, `persistence.xml`, esquema con contacto y nota, entidades JPA, repositorios JPQL y Criteria, servicio, importador y tests con H2 y Mockito |
| feature/v3-navegacion | David | Menú con Contactos, atajos de teclado, foco visible y estilos |
| feature/v3-contactos | David | Listado y formulario de contactos (`ObservableList`, `FilteredList` enlazada) |
| feature/v3-notas-asistente-ia | David | Estadísticas con los cálculos del servicio, Ollama4j, diálogo copiable, notas y botón Asistente IA, tests |
| docs/v3-documentacion | Pablo y David | README, AGENTS.md, tareas y planificación |

Después: vídeo de la aplicación funcionando (con la respuesta del asistente de IA) y etiqueta `v3.0` en `main`.
