# Impulso · Tracker de Candidaturas Laborales

Aplicación de escritorio para gestionar candidaturas laborales: empresas, ofertas, entrevistas, contactos y notas.
Ejercicio integrador 1er trimestre (Acceso a Datos + Desarrollo de Interfaces).

Equipo: Pablo Escotto Pérez y David Trigo Sánchez

| Versión | Qué incluye | Etiqueta |
|---|---|---|
| 1.0 | CLI sobre archivo de texto, prototipo en Figma y manual de estilo | `v1.0` |
| 2.0 | MySQL con JDBC e interfaz JavaFX (FXML) | `v2.0` |
| 3.0 | Hibernate (JPA), contactos y notas, JavaFX avanzado y asistente de IA local con Ollama | `v3.0` |

## Tecnologías

- Java 24, Maven
- JavaFX 21 (FXML, Scene Builder)
- MySQL 8 + Hibernate ORM 7 (JPA, JPQL y Criteria API)
- Ollama + Ollama4j 1.1.7 (modelo de lenguaje local)
- JUnit 5, Mockito y H2 (pruebas)

## Puesta en marcha (v3.0)

1. Arrancar MySQL. Con Docker:
   ```
   docker run --name impulso-mysql -e MYSQL_ROOT_PASSWORD=root -p 3306:3306 -d mysql:8.4
   ```
2. Crear el esquema. Si ya existía una versión anterior, borrarla primero porque la v3.0 cambia las tablas:
   ```
   mysql -uroot -proot -e "DROP DATABASE IF EXISTS impulso;"
   mysql -uroot -proot < database/schema.sql
   ```
3. Copiar `config.properties.example` como `config.properties` y ajustar usuario, contraseña y puerto. El archivo no se sube a Git.
   Cada valor se puede sustituir con las variables de entorno `IMPULSO_DB_URL`, `IMPULSO_DB_USER`, `IMPULSO_DB_PASSWORD`, `IMPULSO_OLLAMA_HOST` e `IMPULSO_OLLAMA_MODEL`.
4. Instalar y arrancar Ollama para el asistente de IA (opcional; el resto de la aplicación funciona sin él):
   ```
   ollama pull llama3.2
   ollama serve
   ```
   Si la aplicación de escritorio de Ollama ya está abierta no hace falta `ollama serve`.
   Se puede usar otro modelo con las claves `ollama.model`, `ollama.host` y `ollama.timeout`.
5. Ejecutar la aplicación:
   ```
   mvn javafx:run
   ```
   Desde IntelliJ se puede lanzar la clase `com.impulso.Launcher`.
6. En **Candidaturas → Importar CSV** elegir `data/candidaturas_prueba.csv` ([ver archivo](data/candidaturas_prueba.csv)).

Tests (usan H2 en memoria, no necesitan MySQL ni Ollama):

```
mvn test
```

### Cómo ejecutar las versiones anteriores

- v1.0: `git checkout v1.0` y seguir el README de esa etiqueta (CLI con `data/candidaturas.txt`).
- v2.0: `git checkout v2.0`; usa JDBC y el esquema de esa etiqueta.

## Uso del asistente de IA

En el detalle de una candidatura, el botón **Asistente IA** envía a Ollama un prompt con el puesto, la empresa, la descripción y las notas de la candidatura, y muestra la carta de presentación generada en un diálogo con botón para copiarla.
La llamada se hace en un hilo aparte: la aplicación no se bloquea mientras el modelo responde.
Si Ollama no está en marcha, el modelo no está instalado o tarda demasiado, aparece un mensaje que explica cómo solucionarlo.

## Estructura

```
database/schema.sql          esquema MySQL (empresa, oferta, entrevista, contacto, nota)
config.properties.example    plantilla de configuración externalizada
data/candidaturas_prueba.csv datos iniciales (CSV de la v1.0)
src/main/java/com/impulso
  model/        entidades JPA (Empresa, Oferta, Entrevista, Contacto, Nota), enums y OfertaFilter
  db/           Database (EntityManagerFactory y transacciones), DataAccessException
  repository/   JPQL y Criteria API con EntityManager
  service/      ImpulsoService (transacciones), Validador, CsvImporter
  ia/           AsistenteIA, ModeloLocal y OllamaModelo (Ollama4j)
  controller/   controladores FXML y Navigator (FXMLLoader)
  util/         Config, Fmt, Dialogs
src/main/resources/META-INF/persistence.xml   unidad de persistencia de Hibernate
src/main/resources/com/impulso/view/*.fxml    pantallas (se abren en Scene Builder)
src/main/resources/com/impulso/css/impulso.css
```

## Requisitos de la v3.0

### Acceso a Datos

| Requisito | Dónde |
|---|---|
| Hibernate configurado con MySQL | `pom.xml`, `persistence.xml`, `db/Database` |
| Entidades con anotaciones JPA | `model/*` |
| Relaciones `@OneToMany` / `@ManyToOne` (Empresa→Oferta, Oferta→Entrevista, Oferta→Nota, Empresa→Contacto) | `model/*` |
| Nuevas entidades Contacto y Nota (la nota sustituye al texto `notas` de Oferta) | `model/Contacto`, `model/Nota` |
| Operaciones JDBC sustituidas por `EntityManager` | `repository/*` |
| CRUD de contactos y notas | `ContactoRepository`, `NotaRepository`, `ImpulsoService` |
| Consultas JPQL | `EmpresaRepository`, `ContactoRepository`, `NotaRepository`, `OfertaRepository` |
| Criteria API (filtros dinámicos y estadísticas) | `OfertaRepository` |
| Ofertas por empresa, % de éxito, ofertas por mes | `OfertaRepository.contarPor*`, `ImpulsoService.tasaExito` |
| Transacciones y cascadas | `Database.transaction`, `cascade` + `orphanRemoval` |

### Desarrollo de Interfaces

| Requisito | Dónde |
|---|---|
| Panel de estadísticas con gráfico | `stats.fxml`, `StatsController` |
| Gestión de contactos (listado y formulario) | `contacto-list.fxml`, `contacto-form.fxml` |
| Notas de la candidatura en el detalle | `oferta-detail.fxml`, `OfertaDetailController` |
| Navegación con menú lateral | `main.fxml`, `MainController`, `Navigator` |
| Manual de estilo aplicado | `impulso.css` |
| Accesibilidad: textos accesibles, foco visible y atajos Ctrl+1 a Ctrl+4 | `main.fxml`, `*.fxml`, `impulso.css` |
| `ObservableList` y enlaces (bindings) | `ContactoListController` (`FilteredList` con predicado enlazado), `OfertaDetailController` (notas) |
| Pantallas en `.fxml` | `view/*.fxml` |

### IA local

| Requisito | Dónde |
|---|---|
| Dependencia Ollama4j | `pom.xml` |
| Servicio que construye el prompt desde el contexto y devuelve la respuesta | `ia/AsistenteIA`, `ia/OllamaModelo` |
| Botón «Asistente IA» y respuesta copiable en diálogo | `OfertaDetailController`, `Dialogs.textoCopiable` |
| Errores de conexión sin bloquear la app | `OfertaDetailController.asistenteIA` (hilo aparte), `OllamaModelo` |

## Diseño

- Prototipo Figma (solo lectura): _pegar aquí el enlace_
- Manual de estilo y recursos de diseño: _pegar aquí el enlace_

## Contribuciones

| Miembro | v1.0 | v2.0 | v3.0 |
|---------|------|------|------|
| Pablo Escotto Pérez | Modelo, persistencia, servicio, datos de prueba, README | Esquema SQL, configuración externalizada, importación del CSV, tests, integración, README | Hibernate: pom, `persistence.xml`, esquema, entidades, repositorios JPQL y Criteria, servicio e importador, tests con H2 y Mockito, documentación |
| David Trigo Sánchez | CLI, tests | Interfaz JavaFX (FXML, controladores, estilos), repositorios JDBC y servicios | Navegación y accesibilidad, contactos, notas, estadísticas, asistente de IA con Ollama y sus tests |

Los commits aparecen en GitHub con distintos nombres de usuario porque cada miembro usó más de una configuración de Git.

## Vídeo de demostración

_pegar aquí el enlace o indicar la ruta del MP4_

## Uso de IA

El uso de herramientas de IA en el desarrollo está documentado en [AGENTS.md](AGENTS.md), con los prompts empleados.
