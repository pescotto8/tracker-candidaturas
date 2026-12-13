# AGENTS.md

Este archivo cumple dos funciones: dar instrucciones a cualquier asistente de IA que trabaje en este repositorio y documentar el uso de IA en el proyecto, como exige el enunciado.

Equipo: Pablo Escotto Pérez y David Trigo Sánchez.

## Convenciones del proyecto

- Java 24 y Maven. Paquete raíz `com.impulso`.
- Código limpio, sin comentarios innecesarios y con Javadoc en las clases y métodos públicos relevantes. Sin código muerto.
- Mensajes, textos de interfaz y documentación en español; mensajes de commit en imperativo.
- Una rama por tarea (`feature/*`, `docs/*`) y pull request a `main`. Cada miembro hace sus propios commits con su cuenta.
- Las pantallas se definen en `.fxml` (editables con Scene Builder), no solo en código Java.
- Los controladores solo hablan con `ImpulsoService`; la persistencia usa `EntityManager` (JPQL y Criteria API).
- Las pruebas usan JUnit 5, Mockito y H2 en memoria. `mvn test` debe pasar antes de integrar.

## Herramientas de IA utilizadas

| Herramienta | Uso |
|---|---|
| Claude (Anthropic) | Guía paso a paso del trabajo, escritura y revisión de código, pruebas, documentación y scripts de apoyo |
| Ollama con un modelo local (`llama3.2` por defecto) | Función de la aplicación: genera la carta de presentación del «Asistente IA». No se usó para escribir el código |

## Cómo se ha usado

- Claude escribió el código y los documentos; el equipo los copió al proyecto, los probó, los comitó con sus propias cuentas y decidió qué integrar.
- Claude verificó su trabajo antes de entregarlo: compilación con Maven, pruebas unitarias, ejecución contra MySQL/MariaDB y arranque de la interfaz con JavaFX 21. El asistente de IA se probó con un servidor Ollama simulado; la prueba con Ollama real y el modelo instalado la hace el equipo al grabar el vídeo.
- Decisiones del equipo: usar el proyecto de David como base de la v2.0, repartir el trabajo de la v3.0 (datos y pruebas para Pablo; interfaz, notas, contactos e IA para David) y elegir el modelo local.

## Prompts empleados (resumidos)

1. «Necesito que me ayudes a hacer este proyecto paso por paso», con el enunciado de la v1.0. Indicación posterior: «lo que necesito es que me guíes a mí paso por paso, y que cuando toque algo de código, lo hagas tú», con varias ramas y commits por paso.
2. Enunciado de la v2.0 (JDBC y JavaFX) y petición de integrar la interfaz que había desarrollado David en el proyecto, con importación del CSV y pruebas.
3. Enunciado de la v3.0: «Migrar la capa de persistencia a Hibernate, enriquecer la interfaz gráfica e integrar un asistente por IA local», con los requisitos de Acceso a Datos, Desarrollo de Interfaces e IA local.
4. Peticiones de seguimiento: reparto de ramas y commits entre los dos miembros, ayuda con IntelliJ y Git cuando surgió un problema, y revisión de que el resultado cumple el enunciado.

### Prompt que la aplicación envía a Ollama

Construido por `AsistenteIA.construirPrompt` a partir de la candidatura:

```
Eres un asistente que ayuda a un estudiante de Desarrollo de Aplicaciones Multiplataforma a buscar su primer empleo.
Redacta en español una carta de presentación breve (máximo 200 palabras), profesional y cercana, para esta candidatura.
No inventes experiencia ni datos que no aparezcan en el contexto y termina con «[Tu nombre]» como firma.

Puesto: <título>
Empresa: <nombre> (sector: <sector>)
Descripción de la oferta: <descripción, máximo 1500 caracteres>
Notas de seguimiento:
- <nota>
```

## Revisión

Todo el código generado se ha leído, ejecutado y aceptado por el equipo, que responde del resultado. Las cartas que genera el asistente son borradores: deben revisarse y firmarse antes de enviarse.
