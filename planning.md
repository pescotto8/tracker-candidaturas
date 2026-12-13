# Planning v1.0

Código generado con ayuda de Claude (Anthropic) y revisado por el equipo. Cada paso se integra con su propia rama y commits.

## Flujo de trabajo

- `main` siempre estable; cada tarea en una rama `feature/*`, `docs/*` o `design/*` y se une a `main` con pull request.
- Mensajes de commit en imperativo y descriptivos.
- Cada miembro del equipo hace sus propios commits en las ramas que le toquen.

## Ramas y tareas

| Rama | Contenido |
|------|-----------|
| feature/modelo | Estado, Candidatura, TrackerException |
| feature/persistencia | CandidaturaCodec, CandidaturaRepository |
| feature/servicio | CandidaturaService |
| feature/cli | Cli, Main |
| feature/tests | Tests de servicio y CLI |
| docs/datos-readme | CSV de prueba y README |
| design/manual-estilo | Manual de estilo (Figma + PDF) |
| design/prototipo | Prototipo interactivo (Figma + PDF) |

## Entrega

Tag `v1.0` en `main`.


# Planning v3.0

## Orden de trabajo

1. Datos (Pablo): Hibernate y entidades primero, porque el resto depende de ellas; después repositorios, servicio y tests.
2. Interfaz (David): navegación, contactos y notas sobre el servicio ya integrado.
3. Asistente de IA (David): servicio Ollama4j y botón en el detalle de la candidatura.
4. Documentación y vídeo (ambos).

## Decisiones

- Se conserva la API de `ImpulsoService` para que los controladores existentes sigan funcionando.
- El esquema SQL sigue siendo la fuente de verdad (`hbm2ddl.auto=none` en producción); las pruebas usan H2 y generan las tablas con Hibernate.
- La v3.0 no migra datos de la v2.0: se recrea la base y se importa de nuevo el CSV.
- El asistente de IA es opcional: si Ollama no está disponible la aplicación sigue funcionando y explica el error.

## Entrega

Etiqueta `v3.0` en `main`.
