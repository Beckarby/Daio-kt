# Arquitectura Front — DAIO (`daio-app`)

El front de **DAIO** es una aplicación **Kotlin Multiplatform (KMP)** con **Compose Multiplatform** (Android e iOS, más un target de escritorio para desarrollo), organizada en **módulos Gradle por capa y por feature**. Es **offline-first**: la UI solo lee de la base de datos local y una capa de sincronización conversa con el backend (`daio-back`, ver `ARCHITECTURE.md`).

El objetivo de diseño central es el **desacoplamiento**: componentes de UI sin conocimiento del dominio, features independientes entre sí, dominio puro y acceso a plataforma detrás de interfaces.

---

## 1. Resumen de Decisiones

| Área | Decisión | Motivo Técnico |
| :--- | :--- | :--- |
| **Lenguaje y UI** | Kotlin + Compose Multiplatform (Material 3) | Un solo código de UI para Android e iOS. Los tokens de los wireframes ya usan nombres de Material 3 (`primary`, `surface-container`, `outline`), por lo que los temas se mapean directo a `ColorScheme`. |
| **Arquitectura** | Capas limpias por feature (`ui → presentation → domain ← data`) + MVI/UDF | Dominio puro y testeable con `kotlin.test`, sin depender de Compose, Ktor ni SQLDelight. |
| **Presentación** | `ViewModel` + `StateFlow` (estado inmutable, eventos y efectos) | Un ViewModel por pantalla; la UI solo renderiza estado y emite eventos. |
| **Navegación** | Navigation Compose (KMP) con un grafo por feature | Cada feature expone su grafo; el módulo `app` los ensambla. Alternativa: Decompose. |
| **Inyección de dependencias** | Koin | Compatible con KMP, simple de configurar y de sustituir en pruebas. |
| **Red** | Ktor Client + `kotlinx.serialization` | Mismo cliente en todas las plataformas; plugin de autenticación `Bearer` y manejo de `401`. |
| **Base de datos local** | SQLDelight (recomendada) o Room KMP | La BD local replica las reglas de sync del backend (`updated_at`, `deleted_at`, *upsert* condicional). SQLDelight deja escribir ese SQL directamente. |
| **Preferencias** | DataStore o Multiplatform Settings | Tema elegido, última sincronización, ajustes de vista. |
| **Sesión** | Token opaco guardado en almacenamiento seguro por plataforma (Keystore / Keychain) | El backend usa sesiones *stateful* (RF-01); el token nunca va en texto plano ni en la BD. |
| **Sincronización** | *Single source of truth* en SQLite + `SyncEngine` (push por lote RF-22 y pull) | La UI nunca espera a la red; los cambios se encolan y se envían cuando hay conexión. |
| **Plataforma** | Interfaces en `core:platform` + `expect/actual` | Notificaciones, selector de archivos, almacenamiento seguro, navegador externo (OAuth) y conectividad quedan aislados. |
| **Sincronización de calendario** | Orquestada por el backend (RF-17); la app solo conecta la cuenta y muestra el estado | La app no llama a la API de Google ni guarda sus tokens. |

---

## 2. Topología de Capas

```mermaid
flowchart TB
    subgraph App["Aplicación (KMP)"]
        UI["UI: Composables sin estado"] --> VM["Presentation: ViewModel (State / Event / Effect)"]
        VM --> UC["Domain: Casos de uso + modelos + interfaces de repositorio"]
        Repo["Data: Repositorios (implementación)"] -. "implementa" .-> UC
        Repo --> Local["Local: SQLDelight (SQLite)"]
        Repo --> Remote["Remote: Ktor Client"]
        Sync["SyncEngine"] --> Local
        Sync --> Remote
        DS["core:designsystem"] --> UI
        Plat["core:platform (expect / actual)"] --> Repo
    end

    Remote -->|"HTTPS / Bearer"| APISIX["APISIX (backend daio-back)"]
```

**Sentido de las dependencias:** siempre hacia adentro. `domain` no conoce a nadie; `data` y `presentation` dependen de `domain`; `ui` depende de `presentation` y de `designsystem`.

---

## 3. Estructura de Carpetas del Proyecto

```text
daio-app/
├── gradle/
│   └── libs.versions.toml           # Catálogo de versiones (fijar versiones aquí)
├── build-logic/                     # Convention plugins (config común de módulos KMP)
│
├── app/                             # Ensamblaje: DI raíz, grafo de navegación, tema activo
│   ├── commonMain/
│   ├── androidMain/                 # MainActivity, Application
│   ├── iosMain/                     # MainViewController
│   └── desktopMain/                 # Entrada de escritorio para iterar la UI rápido
├── iosApp/                          # Proyecto Xcode (solo contenedor)
│
├── core/
│   ├── designsystem/                # Tokens, temas y componentes (0% dominio, 0% red, 0% BD)
│   │   └── src/commonMain/kotlin/daio/designsystem/
│   │       ├── theme/               # DaioTheme, colores, tipografía, formas, espaciado
│   │       ├── components/          # Botones, campos, tarjetas, chips, barras, FAB...
│   │       └── preview/             # Previews y datos de muestra para los tres temas
│   ├── common/                      # Result, AppError, Clock, IdGenerator, dispatchers
│   ├── network/                     # HttpClient, auth plugin, DTOs base, manejo de errores
│   ├── database/                    # Base SQLDelight, drivers por plataforma, migraciones
│   ├── sync/                        # SyncEngine, cola de cambios, resolución de conflictos
│   ├── platform/                    # Interfaces: SecureStorage, Notifier, FilePicker, ExternalBrowser, Connectivity
│   └── testing/                     # Fakes y utilidades de prueba
│
├── feature/
│   ├── auth/                        # Inicio, login, registro, recuperar contraseña
│   ├── academic/                    # Resumen, materias, pensum, horarios, documentos, estadísticas
│   ├── planning/                    # Tareas, calendario/eventos, recordatorios, búsqueda
│   └── settings/                    # Perfil, temas predefinidos, sincronización, configuración
│
└── catalog/                         # App de escritorio con el catálogo de componentes (ver §6)
```

**Estructura interna de cada feature** (la misma en todas):

```text
feature/planning/src/commonMain/kotlin/daio/planning/
├── ui/                  # Composables de pantalla y componentes propios de la feature
│   ├── components/      # TaskCard, EventCard... (conocen modelos UI, no el dominio)
│   └── screens/
├── presentation/        # ViewModels, UiState, UiEvent, UiEffect, mappers dominio → UI
├── domain/              # Modelos, casos de uso, interfaces de repositorio (puro)
├── data/                # Repositorios, mappers DTO/entidad, fuentes local y remota
├── navigation/          # Rutas y grafo público de la feature
└── di/                  # Módulo Koin de la feature
```

---

## 4. Reglas Arquitectónicas Obligatorias

### Regla 1: `domain/` es puro
- Solo depende de Kotlin estándar, `kotlinx-datetime` y `kotlinx-coroutines`.
- **Prohibido** importar Compose, Ktor, SQLDelight, Koin o clases de plataforma.
- Todo se prueba con `kotlin.test` en `commonTest`, sin emuladores.

### Regla 2: `core:designsystem` no conoce el dominio
- No depende de ningún feature, `domain`, `network`, `database` ni `navigation`.
- Sus componentes **no tienen estado propio de negocio**: reciben datos por parámetros y devuelven eventos por *lambdas* (*state hoisting*).
- No contienen textos fijos ni recursos de negocio: reciben los `String` desde fuera.

### Regla 3: Offline-first, una sola fuente de verdad
- La UI observa **solo** `Flow` que vienen de la BD local. Ningún ViewModel ni Composable llama a la red directamente.
- Toda escritura del usuario va primero a SQLite, con `updated_at` y estado de sincronización pendiente, y luego `SyncEngine` la envía.

### Regla 4: Los features no dependen entre sí
- `feature:planning` no importa `feature:academic`. Si necesitan algo en común, va a `core` (modelo compartido o interfaz).
- La comunicación entre features se hace por **contratos de navegación** (rutas con argumentos simples) o por interfaces definidas en `core`.
- Los tipos internos se declaran `internal`; solo se expone el grafo de navegación y el módulo de DI.

### Regla 5: La plataforma siempre detrás de una interfaz
- El código común depende de interfaces (`SecureStorage`, `Notifier`, `FilePicker`, `ExternalBrowser`...). Las implementaciones `actual` viven en `androidMain` / `iosMain` y se inyectan con Koin.
- Esto permite fakes en pruebas y evita `if (isAndroid)` en el dominio.

### Regla 6: Los mappers separan las capas
- DTO (red) ↔ entidad (BD) ↔ modelo de dominio ↔ modelo UI. No se reutiliza el mismo `data class` entre capas.

---

## 5. Sistema de Diseño y Componentes Desacoplados

### 5.1. Niveles (Atomic Design adaptado)

| Nivel | Ejemplos | Dónde vive | ¿Conoce el dominio? |
| :--- | :--- | :--- | :--- |
| **Tokens** | Colores, tipografía, formas, espaciado, elevación | `designsystem/theme` | No |
| **Átomos** | Botón, campo de texto, chip, insignia, barra de progreso, ícono, interruptor | `designsystem/components` | No |
| **Moléculas** | Campo con etiqueta y error, fila de lista, tarjeta de estadística, selector segmentado | `designsystem/components` | No |
| **Organismos de dominio** | `TaskCard`, `SubjectCard`, `EventCard`, calendario mensual, gráfica de evolución | `feature/*/ui/components` | Solo modelos UI |
| **Plantillas** | `DaioScaffold` (barra superior + barra inferior + FAB) | `designsystem/components` | No |
| **Pantallas** | `TasksScreen`, `SubjectDetailScreen` | `feature/*/ui/screens` | Vía ViewModel |

### 5.2. Convenciones de un componente

1. **Prefijo `Daio`** (`DaioButton`, `DaioTextField`), para no chocar con Material.
2. **Sin estado de negocio**: parámetros de entrada, *lambdas* de salida.
3. **`modifier` como primer parámetro opcional**, seguido de los demás con valores por defecto.
4. **Variantes con `enum`/`sealed`** (primario, secundario, destructivo), no con booleanos sueltos.
5. **Slots** (`content: @Composable () -> Unit`) para contenido variable en lugar de parámetros infinitos.
6. **Sin colores ni medidas fijas**: todo sale de `DaioTheme` (`MaterialTheme` + `DaioExtendedColors`).
7. **Accesibilidad**: área táctil mínima de 48 dp, `contentDescription`/semántica en íconos, y **nunca el color como único indicador** (la prioridad lleva punto + texto).
8. **Un `@Preview` por variante**, en los tres temas.

```kotlin
// designsystem: no conoce Task ni Priority del dominio
enum class PriorityLevel { Low, Medium, High, Urgent }

@Composable
fun DaioPriorityIndicator(
    level: PriorityLevel,
    label: String,                    // el texto llega desde fuera
    modifier: Modifier = Modifier,
)

@Composable
fun DaioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: DaioButtonVariant = DaioButtonVariant.Primary,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
)

// feature:planning: conoce el modelo UI, no el dominio ni la BD
@Immutable
data class TaskItemUi(
    val id: String,
    val title: String,
    val subjectLabel: String,
    val dueText: String,
    val priority: PriorityLevel,
    val priorityLabel: String,
    val isDone: Boolean,
)

@Composable
fun TaskCard(
    item: TaskItemUi,
    onClick: () -> Unit,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
)
```

El *mapper* `Task (dominio) → TaskItemUi` vive en `presentation/` de la feature. El `designsystem` nunca ve `Task`.

### 5.3. Catálogo de componentes (según los wireframes)

| Componente | Nivel | Pantallas donde aparece | Notas |
| :--- | :--- | :--- | :--- |
| `DaioTopBar` | Átomo | Todas | Variantes: título centrado, con volver, con acciones (documentos, compartir, menú). |
| `DaioBottomBar` | Átomo | Principales | Dos variantes: principal (Resumen, Materias, Tareas, Calendario, Ajustes) y académica (Horario, Pensum, Documentos, Rendimiento). |
| `DaioFab` | Átomo | Materias, Documentos | Circular de 56 dp, abajo a la derecha, sobre la barra inferior. |
| `DaioButton` | Átomo | Todas | Primario, secundario y destructivo; ancho completo y 56 dp de alto. |
| `DaioTextField` | Molécula | Login, registro, formularios | Ícono inicial, mostrar/ocultar contraseña, texto de error, contador de caracteres. |
| `DaioSelect` / `DaioAutocomplete` | Molécula | Tipo de evento, docente | Desplegable con sugerencias; el docente autocompleta el correo. |
| `DaioDateField` / `DaioTimeField` | Molécula | Tareas, eventos | Abren el selector nativo de Compose. |
| `DaioChip` / `DaioFilterChip` | Átomo | Filtros de tareas y documentos | Alto táctil de 48 dp. |
| `DaioSegmentedControl` | Molécula | Mes/Semana, Claro/Oscuro/Auto, pestañas de Materias | |
| `DaioStepper` | Molécula | Cantidad de integrantes | `−` y `+` de 48 dp. |
| `DaioDayPicker` | Molécula | Días lectivos (LUN–SÁB) | Selección múltiple. |
| `DaioSwitch`, `DaioCheckbox`, `DaioRadio` | Átomo | Configuración, tareas, alarma | |
| `DaioProgressBar` | Átomo | Resumen, Pensum, Materias | |
| `DaioStatusBadge` | Átomo | Pendiente, En curso, Completado, Entregada | Siempre con texto. |
| `DaioPriorityIndicator` | Átomo | Tareas, detalle, eventos | Punto de color + texto. |
| `DaioStatCard` | Molécula | Resumen, Estadísticas | Etiqueta completa, valor, barra opcional. |
| `DaioListItem` | Molécula | Documentos, materias | Slot para acciones (descargar, compartir, eliminar o menú `⋮`). |
| `DaioBanner` | Molécula | Sincronización, errores | Estado de sync y conexión. |
| `DaioEmptyState` | Molécula | Listas vacías | Texto neutro. |
| `DaioDialog` / `DaioBottomSheet` | Molécula | Confirmaciones (eliminar) | |
| `MonthCalendar` | Organismo (planning) | Calendario | Con marcadores de exámenes y entregas. |
| `LineChart` | Organismo (academic) | Estadísticas | Evolución semestral. |
| `TaskCard`, `SubjectCard`, `EventCard`, `DocumentCard` | Organismo | Tareas, Materias, Calendario, Documentos | Tarjeta completa tocable; sin botones fuera del margen. |

### 5.4. Temas

Tres temas predefinidos, definidos por **datos** (no por código distinto):

| Tema | Identificador | Notas |
| :--- | :--- | :--- |
| Clásico Monocromático | `Monochrome` | El wireframe; `primary = #000000`. Tema por defecto. |
| Violeta | `Violet` | Paleta Vivid Nightfall. |
| Verde | `Green` | Paleta verde. |

Colores principales de los temas con color (valores usados en los mockups):

| Token | Violeta | Verde |
| :--- | :--- | :--- |
| `primary` | `#5A189A` | `#007143` |
| `onPrimary` | `#FFFFFF` | `#FFFFFF` |
| `primaryContainer` | `#3C096C` | `#007D4A` |
| `secondaryContainer` | `#E0AAFF` | `#CDE8DA` |
| `background` / `surface` | `#FAF6FE` | `#F5FAF7` |
| `surfaceContainerLow` | `#F5EDFC` | `#EDF5F0` |
| `surfaceContainer` | `#EFE4FA` | `#E4EFE9` |
| `surfaceContainerHigh` | `#E9DAF7` | `#DAE9E1` |
| `onSurface` | `#10002B` | `#0B1F16` |
| `onSurfaceVariant` | `#4A3563` | `#3E5A4B` |
| `outline` | `#8B72A8` | `#6F9985` |
| `outlineVariant` | `#D8C0EE` | `#C3DBCE` |

Colores de prioridad (fuera de la paleta Material, en `DaioExtendedColors`):

| Prioridad | Monocromático y Violeta | Verde |
| :--- | :--- | :--- |
| Baja | `#16A34A` | `#0284C7` (azul, para no confundirse con el color principal) |
| Media | `#EAB308` | `#EAB308` |
| Alta | `#EA580C` | `#EA580C` |
| Urgente | `#DC2626` | `#DC2626` |

```kotlin
enum class DaioThemeId { Monochrome, Violet, Green }

@Immutable
data class DaioExtendedColors(
    val priorityLow: Color,
    val priorityMedium: Color,
    val priorityHigh: Color,
    val priorityUrgent: Color,
)

val LocalDaioColors = staticCompositionLocalOf<DaioExtendedColors> {
    error("DaioTheme no está provisto")
}

@Composable
fun DaioTheme(
    themeId: DaioThemeId,
    content: @Composable () -> Unit,
) {
    val spec = DaioThemes.of(themeId)             // datos: ColorScheme + DaioExtendedColors
    CompositionLocalProvider(LocalDaioColors provides spec.extended) {
        MaterialTheme(
            colorScheme = spec.colorScheme,
            typography = DaioTypography,
            shapes = DaioShapes,
            content = content,
        )
    }
}
```

**Marca fija:** el icono de Daio y la pantalla de inicio son **siempre negros**, sin importar el tema elegido. La pantalla de inicio se envuelve en `DaioTheme(DaioThemeId.Monochrome)` de forma explícita, y el icono usa un color fijo, no el `primary` del tema.

**Tipografía:** Inter para el cuerpo y Feather Bold para el título "Daio" y encabezados de marca. Si la app se va a publicar, revisar la licencia de Feather Bold antes de incrustarla; Nunito es la alternativa libre.

**Cambio de tema:** la preferencia se guarda en DataStore y el `app` la observa para envolver todo el árbol en `DaioTheme`. La pantalla "Temas predefinidos" solo lee y escribe esa preferencia.

---

## 6. Catálogo de Componentes (`catalog/`)

Una app de escritorio mínima que muestra **todos** los componentes del `designsystem` en los tres temas, con datos de muestra.

- Permite iterar la UI en la laptop sin emulador y sin backend.
- Sirve como documentación viva y como evidencia visual para el TEG (equivale a los mockups).
- Detecta de inmediato si un componente depende por error de algo que no debe (no compilaría, porque `catalog` solo depende de `designsystem`).

---

## 7. Offline-First y Sincronización

### 7.1. Esquema local alineado con el backend (Regla 2 de `ARCHITECTURE.md`)

Toda tabla editable por el estudiante incluye:

```sql
-- SQLDelight: Task.sq
CREATE TABLE task (
    id           TEXT NOT NULL PRIMARY KEY,   -- UUID generado en el cliente
    user_id      TEXT NOT NULL,
    title        TEXT NOT NULL,
    -- ...demás columnas del modelo...
    updated_at   INTEGER NOT NULL,            -- epoch millis UTC
    deleted_at   INTEGER,                     -- borrado lógico
    sync_state   INTEGER NOT NULL DEFAULT 1   -- 0 = sincronizado, 1 = pendiente
);

CREATE INDEX idx_task_active ON task(user_id, updated_at) WHERE deleted_at IS NULL;

upsertFromServer:
INSERT INTO task(id, user_id, title, updated_at, deleted_at, sync_state)
VALUES (?, ?, ?, ?, ?, 0)
ON CONFLICT(id) DO UPDATE SET
    title = excluded.title,
    updated_at = excluded.updated_at,
    deleted_at = excluded.deleted_at,
    sync_state = 0
WHERE excluded.updated_at > task.updated_at;
```

- **IDs:** UUID generado en el cliente, para poder crear sin conexión. Se abstrae en `IdGenerator` (en `core:common`) para poder fijarlo en pruebas.
- **Tiempo:** siempre UTC. Se abstrae en `Clock` para pruebas. El backend resuelve conflictos con el `updated_at` más reciente, por lo que un reloj desajustado en el teléfono puede ganar conflictos indebidamente; conviene que el servidor acote o valide las fechas futuras.
- **Borrado:** nunca `DELETE`; se marca `deleted_at` y se sincroniza.
- **Multiusuario en el mismo dispositivo:** la BD se separa por usuario (archivo por `user_id` o columna `user_id` filtrada siempre) para que un nuevo inicio de sesión nunca vea datos de otro.

### 7.2. Flujo de escritura y sincronización

```mermaid
sequenceDiagram
    participant U as Usuario
    participant VM as ViewModel
    participant R as Repositorio
    participant DB as SQLite
    participant S as SyncEngine
    participant API as Backend (APISIX)

    U->>VM: Crea o edita una tarea
    VM->>R: save(task)
    R->>DB: upsert (updated_at = ahora, sync_state = pendiente)
    DB-->>VM: Flow emite la lista actualizada
    Note over U,VM: La UI se actualiza sin esperar a la red
    S->>DB: lee registros pendientes
    S->>API: POST lote de cambios (RF-22)
    API-->>S: confirmación por registro
    S->>DB: marca sync_state = sincronizado
    S->>API: GET cambios desde la última sincronización
    API-->>S: registros nuevos o modificados
    S->>DB: upsert condicional (solo si updated_at es mayor)
```

### 7.3. Cuándo se dispara la sincronización

- Al abrir la app y al volver a primer plano.
- Tras cada escritura (con *debounce* de algunos segundos).
- Al recuperarse la conectividad.
- De forma periódica en segundo plano: WorkManager en Android y BGTaskScheduler en iOS, detrás de la interfaz `BackgroundScheduler`.
- Manualmente, con "Sincronizar ahora" en Configuración.

### 7.4. Estados que la UI debe poder mostrar

`Sincronizado`, `Sincronizando`, `Pendiente (n cambios)`, `Sin conexión` y `Error de sincronización`. Se exponen desde `core:sync` como un `StateFlow<SyncStatus>` que consume `DaioBanner`.

### 7.5. Búsqueda unificada (RF-12) sin conexión

Se puede resolver localmente con SQLite (consultas `LIKE` o tablas virtuales FTS5) para que la búsqueda funcione sin red.

---

## 8. Autenticación y Sesión

- Token opaco (`Bearer`) guardado en `SecureStorage` (Keystore en Android, Keychain en iOS).
- Ktor agrega el `Authorization` en cada petición. Ante un `401`, `core:network` emite `SessionExpired`; `app` navega al login **sin borrar los datos locales pendientes**.
- Cierre de sesión: llamar al backend (revocación inmediata, RF-01), borrar el token y decidir qué hacer con los cambios pendientes (avisar antes de cerrar si hay cambios sin sincronizar).
- La pantalla de inicio decide el destino: con sesión válida va a Resumen; sin sesión, a Inicio de sesión.

---

## 9. Sincronización con Google Calendar (RF-17)

La app **no** llama a la API de Google. Todo el intercambio de tokens y la sincronización bidireccional los hace el `worker-service`.

```mermaid
sequenceDiagram
    participant App as App Daio
    participant Br as Navegador del sistema
    participant BE as Backend (auth / worker)
    participant G as Google

    App->>BE: Solicita iniciar conexión con Google Calendar
    BE-->>App: URL de autorización
    App->>Br: Abre la URL (Custom Tab / ASWebAuthenticationSession)
    Br->>G: Consentimiento del usuario
    G-->>BE: Código de autorización (redirect al backend)
    BE->>G: Intercambia el código y guarda el refresh token
    BE-->>App: Vuelve por deep link (daio://oauth/google)
    App->>BE: Consulta estado de la conexión
    BE-->>App: Conectado / Desconectado / Requiere reconectar
```

**Responsabilidades del front:**
- `ExternalBrowser` (interfaz en `core:platform`) para abrir la URL, y *deep link* para volver.
- Mostrar el estado de la conexión en Configuración ("Sincronización en la nube") y en el interruptor de Nuevo evento.
- Botón "Sincronizar ahora" y aviso cuando el permiso fue revocado o expiró ("Requiere reconectar").

**Notas sobre Google (verificar el estado vigente en la consola de Google Cloud):**
- El *scope* mínimo necesario es de escritura de eventos (`calendar.events`).
- Los *scopes* de Calendar se consideran sensibles: para publicar la app para usuarios externos se requiere verificación de Google.
- Mientras la pantalla de consentimiento esté en modo de prueba, hay un límite de usuarios de prueba y los *refresh tokens* caducan en pocos días, por lo que en la demostración del TEG puede ser necesario reconectar la cuenta.
- Plan B sin OAuth: escribir en el calendario del propio dispositivo (`CalendarContract` en Android, EventKit en iOS), que luego se sincroniza con la cuenta de Google del teléfono.

---

## 10. Notificaciones y Recordatorios (RF-18, RF-19)

- **Push (servidor):** la app registra su token FCM/APNs en el backend (ver pendientes). El `worker-service` dispara las notificaciones programadas.
- **Locales (sin conexión):** al crear o editar un recordatorio, la app también lo programa localmente con `Notifier` (`AlarmManager`/`WorkManager` en Android, `UNUserNotificationCenter` en iOS), de modo que suene aunque no haya red.
- Hay que evitar duplicados: el `message_id`/id del recordatorio se usa como identificador de la notificación local y de la push.

---

## 11. Navegación

- **Grafo raíz** en `app`: Inicio → Auth (login, registro, recuperar, nueva contraseña) → Principal.
- **Principal:** barra inferior con Resumen, Materias, Tareas, Calendario y Ajustes. Las secciones académicas (Pensum, Documentos, Estadísticas) usan su variante de barra inferior (Horario, Pensum, Documentos, Rendimiento).
- Cada feature expone un grafo:

```kotlin
// feature/planning/navigation
@Serializable sealed interface PlanningRoute {
    @Serializable data object Tasks : PlanningRoute
    @Serializable data class TaskDetail(val taskId: String) : PlanningRoute
    @Serializable data object NewTask : PlanningRoute
}

fun NavGraphBuilder.planningGraph(navController: NavHostController) { /* ... */ }
```

- `app` ensambla: `authGraph(...)`, `academicGraph(...)`, `planningGraph(...)`, `settingsGraph(...)`.
- Los *deep links* (por ejemplo, el retorno de OAuth y el enlace de restablecer contraseña) se registran en `app`.

---

## 12. Estrategia de Pruebas

| Nivel | Qué se prueba | Herramientas |
| :--- | :--- | :--- |
| **Dominio** | Casos de uso y reglas puras (promedios, validaciones, prelaciones) | `kotlin.test`, `commonTest` |
| **ViewModel** | Transiciones de estado y efectos a partir de eventos | `kotlin.test`, Turbine, fakes de repositorio |
| **Datos** | Repositorios, mappers y consultas SQL | SQLDelight con driver JVM en memoria, `MockEngine` de Ktor |
| **Sincronización** | Conflictos por `updated_at`, borrado lógico, reintentos | Fakes de `Clock` y de API |
| **UI** | Previews de componentes en los tres temas; pruebas de captura de pantalla opcionales | Previews de Compose, catálogo de escritorio |

Los fakes comunes viven en `core:testing`.

---

## 13. Checklist de Verificación por Nuevo Componente o Feature

**Componente de UI**
- [ ] ¿Es independiente del dominio? → `core:designsystem`. Si necesita un modelo, usar un modelo UI → `feature/*/ui/components`.
- [ ] ¿Recibe datos y *lambdas*, sin ViewModel ni navegación?
- [ ] ¿Usa solo tokens de `DaioTheme` (sin colores ni medidas fijas)?
- [ ] ¿Tiene área táctil mínima de 48 dp y no depende solo del color?
- [ ] ¿Tiene `@Preview` por variante y se ve bien en los tres temas?

**Feature o pantalla**
- [ ] ¿Sigue `ui / presentation / domain / data / navigation / di`?
- [ ] ¿`domain` evita Compose, Ktor, SQLDelight y Koin?
- [ ] ¿La UI lee solo de la BD local (Flow) y escribe vía repositorio?
- [ ] ¿La tabla editable offline tiene `updated_at`, `deleted_at`, `sync_state` e índice parcial?
- [ ] ¿Las dependencias de plataforma están detrás de una interfaz de `core:platform`?
- [ ] ¿No importa ningún otro `feature:*`?

---

## 14. Pendientes por Definir con el Backend

Al cruzar los wireframes con `ARCHITECTURE.md` hay puntos que el front necesita y que el backend aún no describe:

1. **Descarga de cambios (pull):** el documento define el envío por lote (RF-22), pero no cómo el móvil obtiene los cambios hechos desde otros dispositivos (por ejemplo, `GET /sync?since=<timestamp>`).
2. **Recuperar contraseña:** el front tiene las pantallas (recuperar, enlace enviado, nueva contraseña), pero `auth-service` no lista esos *endpoints* ni un servicio de correo.
3. **Subida y descarga de documentos (RF-10):** existe `core.document`, pero no se ve almacenamiento de archivos (por ejemplo S3 o MinIO) ni el flujo de subida/descarga.
4. **Registro del token de notificaciones:** falta un *endpoint* para que la app registre su token FCM/APNs.
5. **Expiración de sesión:** los tokens son opacos y sin *refresh*; definir su duración y qué hace la app al recibir `401`.
6. **Fechas del cliente:** definir si el servidor acota `updated_at` futuros para evitar que un reloj desajustado gane conflictos.
7. **Exportación PDF (RF-11):** definir cómo la app se entera de que el archivo está listo (notificación, consulta periódica o descarga directa).

---

## 15. Orden de Implementación Sugerido

1. **Base del proyecto:** `app`, convention plugins, catálogo de versiones y módulos vacíos.
2. **`core:designsystem` + `catalog`:** tokens, los tres temas y los átomos y moléculas principales.
3. **`core:common`, `core:network`, `core:platform`:** cliente HTTP, almacenamiento seguro y fakes.
4. **`feature:auth`:** inicio, login, registro y sesión (la más pequeña y la que valida toda la cadena).
5. **`core:database` + `core:sync`:** esquema local, *upsert* condicional y el motor de sincronización con una entidad de prueba.
6. **`feature:academic`:** materias y resumen (lectura primero, luego escritura).
7. **`feature:planning`:** tareas, calendario, recordatorios.
8. **`feature:settings`:** perfil, temas, estado de sincronización y conexión con Google Calendar.
9. **Notificaciones, documentos y exportación PDF.**
10. **iOS:** compilar y probar en un Mac (o en un Mac en la nube/CI), ya con el resto estable.

---

## 16. Decisiones de Modelo de Datos

Decisiones tomadas a partir de la revisión de las pantallas. Los nombres de tablas y campos son tentativos y deben alinearse con el ER y con `schema.sql`.

### 16.1. Docente: catálogo propio del usuario

- Cada usuario tiene su propio catálogo de docentes: `teacher(id, user_id, name, email, updated_at, deleted_at, sync_state)`. No hay catálogo compartido entre usuarios.
- El autocompletado de "Nueva materia" consulta solo ese catálogo. Si el docente no existe, se crea desde el mismo campo ("crear docente").
- La materia referencia `teacher_id`. Un docente con borrado lógico deja de aparecer en las sugerencias, pero las materias que ya lo referencian lo siguen mostrando (la búsqueda por `id` no filtra por `deleted_at`).
- Al seleccionar un docente, el correo se completa automáticamente (editable).

### 16.2. Subentidades con sincronización propia

Cada subentidad lleva su propio `id` (UUID del cliente), `updated_at`, `deleted_at` y `sync_state`, igual que las entidades principales (Regla 2 de `ARCHITECTURE.md`).

| Subentidad | Pertenece a | Contenido |
| :--- | :--- | :--- |
| `schedule_block` | Materia | Días, hora de inicio y fin, tipo (Teoría o Práctica), aula |
| `evaluation` | Materia | Nombre, ponderación, nota, fecha |
| `prelation` | Materia del pensum | Materia que es prerrequisito |
| `task_criterion` | Tarea | Criterio de la rúbrica y su peso |
| `task_attachment` | Tarea | Metadatos del archivo adjunto |
| `event_topic` | Evento | Unidad temática a evaluar y si ya se repasó |
| `event_requirement` | Evento | Material o requisito y si está listo |
| `reminder` | Tarea o evento | Anticipación y canal |

Reglas:
1. **Conflictos por fila:** *last-write-wins* por `updated_at` de cada fila, con el mismo *upsert* condicional de la Regla 2.
2. **Borrado en cascada local:** al eliminar un padre, la misma transacción local marca `deleted_at` en el padre y en todos sus hijos activos, de modo que el backend reciba las marcas de borrado de cada uno.
3. **Padre eliminado manda:** un hijo no se muestra si su padre tiene `deleted_at`, aunque una sincronización tardía lo reactive.
4. **Orden del lote:** primero los *upserts* de padres y luego los de hijos, para respetar las claves foráneas. Esto aplica entre servicios: materias antes que tareas.
5. **Listas ordenadas:** columna `position`; reordenar reescribe solo las filas afectadas.
6. **Invariantes entre hermanos** (los pesos de las evaluaciones o de la rúbrica suman 100 %): se validan al guardar y otra vez tras cada sincronización. Si dos dispositivos editan hermanos distintos y la suma deja de cuadrar, la entidad se marca como "requiere revisión" en lugar de rechazar la sincronización.
7. **Limpieza:** las marcas de borrado ya confirmadas por el servidor se purgan localmente tras un período de retención (por definir).

### 16.3. Pensum armado por el usuario y compartible

- **El usuario arma su propio pensum.** No existe un catálogo global de mallas. Por eso las pantallas de **Pensum** y **Gestionar malla** (crear semestres, agregar materias, electivas, prelaciones y reordenar los semestres proyectados) son funcionalidad central y no opcional.
- **Estructura (tentativa):** `curriculum` (nombre, versión, programa) → semestres → materias del pensum (código, nombre, créditos, semestre, electiva) + `prelation`.
- **Compartir:** el cliente genera una **copia instantánea versionada** (`PensumSnapshot`, JSON con `schemaVersion`), la sube al backend y obtiene un enlace con código de verificación. Quien lo recibe puede verlo en solo lectura y, con sesión, **importarlo** a su cuenta.
- **Contenido del snapshot:** el pensum, sus semestres, materias, créditos, electivas, prelaciones y **los docentes asociados a esas materias**.
- **Importar:** se crean copias nuevas, con UUID nuevos, del pensum, las materias, las prelaciones y los docentes en la cuenta del receptor. Los docentes se comparan contra su catálogo (nombre y correo) y, si hay coincidencia dudosa, se le pregunta. Todo entra con `sync_state` pendiente. Es una copia independiente: los cambios posteriores del autor no se propagan.
- **Pantallas:** "Compartir pensum" (ya existe en el wireframe), **"Importar pensum"** (vista previa y confirmación, nueva) y un *deep link* (`daio://pensum/<código>`).
- **Backend (nuevo):** crear snapshot, consultar snapshot público (ruta sin `forward-auth`, solo lectura) y revocar.

**Por definir (recomendación, no decisión):**
- Los docentes son datos de terceros: lo recomendable es compartir **solo el nombre** por defecto y el correo únicamente si el usuario lo marca, con una confirmación antes de compartir.
- No compartir notas, estados (aprobada o en curso), tareas, eventos ni documentos.
- Definir si se comparten los horarios y aulas, y si el enlace expira o puede revocarse.

### 16.4. Puntos aún abiertos

- Lógica de dominio duplicada entre Rust y Kotlin (promedios, avance, prelaciones, simulador de meta): usar vectores de prueba compartidos.
- Sincronización por servicio: el documento solo ubica el lote RF-22 en `planning-service`, pero materias, evaluaciones, horarios y documentos son de `academic-service`.
- Escalas de calificación (0–20, porcentual, aprobado/no aprobado, letras) y regla para promediar materias con escalas distintas.
- Período activo como estado global (semana del semestre, selector de períodos).
- El calendario como unión de eventos, tareas, bloques de horario y evaluaciones; relación evaluación ↔ evento y motor de recurrencia.
- Temas con dos ejes: paleta (tres temas) y modo Claro/Oscuro/Auto, más escala de tipografía.
- Archivos: cola de subidas, caché de descargas, visor, y selector del sistema en lugar de la API de Drive.
- Borradores locales, mensajes globales (snackbar y diálogos) y "Deshacer" en lugar de "no se puede deshacer".
- Permisos de plataforma (notificaciones, cámara, alarmas), idiomas (es, en, pt) y errores del servidor por código con errores por campo.
- Máquina de estados de la tarea (hoy se mezclan Pendiente, En curso, En progreso, Por entregar, Entregada y Calificada) y estado de sincronización por módulo.
- Respaldo y restauración en JSON con versión de esquema.
- Pantallas que faltan: Horario, Historial académico, Notificaciones, Búsqueda unificada, Etiquetas, Editar (materia, tarea y evento), Visor de documentos y Primer uso (crear el pensum y elegir el período).
- Eliminar cuenta desde la app, si se publica en tiendas (verificar las políticas vigentes).
- Datos inconsistentes en los mockups (escalas 0–20 y 0–5, créditos totales, semestre actual, códigos y horarios de materias, años 2024 y 2025).

---

## 17. Orden de Implementación por Pantallas y Componentes (Checklist)

Refina la sección 15: ordena el trabajo por dependencias, de lo que no depende de nada a lo que consume datos de lo anterior. Cada fase termina cuando se cumple su criterio de "listo".

### Fase 0 — Base y sistema de diseño
- [ ] Proyecto base, catálogo de versiones, módulos y `catalog/`
- [ ] Tokens y `DaioTheme` (tres temas y modo Claro/Oscuro/Auto), tipografía
- [ ] `DaioButton`, `DaioTextField`, `DaioTopBar`, `DaioBottomBar`, `DaioFab`
- [ ] `DaioCard`, `DaioChip`, `DaioSwitch`, `DaioCheckbox`, `DaioRadio`
- [ ] `DaioStatusBadge`, `DaioPriorityIndicator`, `DaioProgressBar`
- [ ] `DaioBanner`, `DaioEmptyState`, `DaioDialog` y anfitrión de mensajes (snackbar)
- **Listo cuando:** el catálogo muestra todos los componentes en los tres temas.

### Fase 1 — Acceso
- [ ] Inicio (siempre en monocromático)
- [ ] Iniciar sesión
- [ ] Crear cuenta
- [ ] Recuperar contraseña y "Enlace enviado"
- [ ] Nueva contraseña
- [ ] Componentes: campo de contraseña con mostrar u ocultar, lista de requisitos, errores por campo
- **Listo cuando:** registro → inicio de sesión → sesión persistente → manejo de `401`.

### Fase 2 — Esqueleto y datos locales
- [ ] Navegación raíz, barra inferior de cinco secciones y grafo por feature
- [ ] Base de datos local, `Clock`, `IdGenerator` y `SecureStorage`
- [ ] `SyncEngine` mínimo, probado con una sola entidad (docente)
- [ ] Pantalla **Primer uso** (crear el pensum y elegir el período activo)
- [ ] Estado global `ActivePeriod`
- **Listo cuando:** un docente creado sin conexión aparece en el servidor tras sincronizar.

### Fase 3 — Materias y docentes
- [ ] Materias (lista, buscador, pestañas, FAB)
- [ ] Nueva materia (autocompletado de docentes, bloques de horario, escala de calificación)
- [ ] Detalle de materia (docente, horario, evaluaciones y ponderación)
- [ ] Editar materia (reutiliza el formulario)
- [ ] Componentes: `DaioAutocomplete`, `DaioSelect`, `DaioDayPicker`, `DaioStepper`, `DaioSegmentedControl`, `SubjectCard`, `ScheduleBlockCard`, `EvaluationRow`
- [ ] Dominio: cálculo de nota por escala y validación de pesos (100 %)
- **Listo cuando:** se crea una materia con docente y horario sin conexión, y sincroniza.

### Fase 4 — Tareas
- [ ] Tareas (lista, filtros, estados)
- [ ] Nueva tarea (modalidad, ponderación, prioridad, rúbrica, recordatorios)
- [ ] Detalle de tarea
- [ ] Editar tarea
- [ ] Componentes: `TaskCard`, `DaioFilterChip`, `DaioDateField`, `DaioTimeField`, lista de criterios, lista de adjuntos
- [ ] Máquina de estados de la tarea y estados según el tiempo
- **Listo cuando:** el ciclo crear → entregar → calificar funciona sin conexión.

### Fase 5 — Calendario y eventos
- [ ] Calendario (mes y semana)
- [ ] Nuevo evento
- [ ] Detalle de evento
- [ ] Editar evento
- [ ] **Horario** (pantalla que falta)
- [ ] Componentes: `MonthCalendar`, vista semanal, `EventCard` (tarjeta tocable), listas de temas y requisitos
- [ ] Motor de recurrencia y relación evaluación ↔ evento
- **Listo cuando:** el calendario muestra eventos, tareas, bloques de horario y evaluaciones sin duplicados.

### Fase 6 — Resumen y estadísticas
- [ ] Resumen
- [ ] Estadísticas, con el simulador de meta académica
- [ ] Componentes: `DaioStatCard`, `LineChart`, filas de progreso
- **Listo cuando:** las cifras coinciden con los vectores de prueba compartidos con el backend.

### Fase 7 — Pensum
- [ ] Pensum (malla por semestres)
- [ ] Gestionar malla (semestres, electivas, prelaciones, reordenar proyectados)
- [ ] Historial académico
- [ ] Compartir pensum
- [ ] **Importar pensum** (vista previa y confirmación)
- [ ] Componentes: sección de semestre plegable, insignia de prerrequisito, hoja de compartir
- **Listo cuando:** un pensum compartido se importa en otra cuenta, con sus docentes.

### Fase 8 — Documentos y archivos
- [ ] Documentos (lista, filtros por categoría)
- [ ] Subir y digitalizar apuntes
- [ ] Visor de documentos
- [ ] Componentes: `DocumentCard`, cola de subidas con reintento, indicador de descarga
- **Listo cuando:** se sube un archivo sin conexión y se completa al volver la red.

### Fase 9 — Perfil, configuración y temas
- [ ] Perfil (con verificación de correo y foto)
- [ ] Configuración (idioma, notificaciones, tipografía, estado de sincronización por módulo)
- [ ] Temas predefinidos
- [ ] Respaldar y restaurar (JSON)
- [ ] Componentes: `ThemePresetCard`, selector de modo
- **Listo cuando:** cambiar de tema, modo e idioma se aplica al instante y persiste.

### Fase 10 — Integraciones y notificaciones
- [ ] Conectar Google Calendar (en Configuración y en Nuevo evento)
- [ ] Notificaciones (bandeja) y registro del token push
- [ ] Recordatorios locales y permisos de plataforma
- [ ] Búsqueda unificada y Etiquetas
- **Listo cuando:** un recordatorio suena sin conexión y un evento aparece en Google Calendar.

### Fase 11 — Cierre
- [ ] Eliminar cuenta
- [ ] Pulido, accesibilidad (áreas táctiles de 48 dp) y pruebas
- [ ] Compilación y prueba en iOS (Mac o Mac en la nube/CI)
