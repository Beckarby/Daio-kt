# Redacción de Secciones del Capítulo IV — TEG

Este documento contiene la redacción académica de las secciones **4.2.3**, **4.4.1** y **4.4.2** del Capítulo IV (*Análisis y Discusión de Resultados*), basada directamente en la implementación real de la aplicación **DAIO** (`Daio-kt`).

---

## 4.2.3. Construcción de Prototipos

Con base en los wireframes de baja fidelidad y los mockups de interfaz definidos en las secciones anteriores, se procedió a la construcción de un prototipo funcional de alta fidelidad que materializa la experiencia de usuario (UX) y la identidad visual de la aplicación **DAIO**. A diferencia de un prototipo estático convencional, se optó por desarrollar un prototipo ejecutable directamente sobre **Compose Multiplatform** y **Material 3**, lo que permitió validar de manera interactiva los flujos de navegación, la jerarquía visual, la adaptabilidad entre plataformas y la respuesta ante distintos estados de la información (carga, listas vacías, validación de formularios y estados de conectividad).

Para asegurar la consistencia estética y estructural en todas las pantallas, se diseñó e implementó un sistema de diseño centralizado en el módulo `:core:designsystem`. Este módulo agrupa los *tokens* visuales fundamentales de la aplicación: paleta cromática (`DaioColor`), escala tipográfica (`DaioTypography`), sistema de espaciado (`DaioSpacing`), geometría de contenedores (`DaioShapes`) y especificaciones de movimiento (`DaioMotion`). Sobre estos fundamentos se construyó una biblioteca de componentes reutilizables adaptados al dominio académico, entre los que destacan:

- **Navegación y estructura:** barra superior contextual (`DaioTopBar`), barra de navegación inferior de cinco secciones (`DaioBottomBar`), botón de acción flotante (`DaioFab`) y logotipo adaptable (`DaioBrandLogo`).
- **Entrada de datos y controles:** campos de texto con validación (`DaioTextField`), botones con variantes semánticas (`DaioButton`), selectores y controles de formulario (`DaioFormControls`, `DaioSelectionControls`) y etiquetas interactivas (`DaioChip`).
- **Visualización académica y retroalimentación:** tarjetas de métricas (`DaioStatCard`), tarjetas de contenido (`DaioCard`), barras de progreso (`DaioProgressBar`), indicadores de prioridad (`DaioPriorityIndicator`), insignias de estado (`DaioStatusBadge`), gráficos de evolución de rendimiento (`DaioLineChart`), banners de estado y sincronización (`DaioBanner`), diálogos modales (`DaioDialog`) y vistas de estado vacío (`DaioEmptyState`).

Asimismo, con el objetivo de verificar de forma aislada el comportamiento visual de cada elemento del sistema de diseño, se incorporó un módulo de catálogo interactivo (`:catalog`) que renderiza los componentes bajo distintas combinaciones de configuración. El prototipo integra personalización visual en tiempo real mediante tres temas cromáticos predefinidos (`Monochrome`, `Violet` y `Green`), tres modos de brillo (`Light`, `Dark` y `Auto`), escalado tipográfico configurable y soporte bilingüe dinámico (español e inglés) gestionado a través del repositorio de cadenas `DaioStrings`.

Finalmente, se implementaron las transiciones animadas entre pantallas mediante `AnimatedContent` y las especificaciones de `DaioMotion` (deslizamiento horizontal direccional para navegación hacia adelante y atrás dentro de cada flujo, desvanecimiento suave para el cambio entre pestañas y pantallas raíz, y transición vertical para vistas superpuestas como búsqueda unificada y notificaciones). De esta manera, el prototipo funcional abarca la totalidad de los flujos diseñados:

1. **Autenticación y primer uso:** bienvenida, inicio de sesión, registro, recuperación de contraseña, acceso en modo *offline* y configuración inicial del programa, pensum y período académico.
2. **Resumen y estadísticas:** panel principal con indicadores de progreso, próximas evaluaciones y pantalla de estadísticas de rendimiento.
3. **Gestión académica:** listado de materias, creación y edición de materias con horarios y evaluaciones ponderadas, vista interactiva del pensum académico con prelaciones y gestión de documentos asociados.
4. **Planificación y tareas:** lista filtrable de tareas por estado y prioridad, formulario de creación/edición y detalle con criterios de evaluación y adjuntos.
5. **Calendario y eventos:** vista semanal y mensual de eventos académicos, detalle de eventos con temario y recordatorios, y creación de nuevos eventos.
6. **Configuración y utilidades transversales:** perfil de usuario, personalización de tema, idioma y tipografía, gestión de períodos, búsqueda unificada con etiquetas y centro de notificaciones.

---

## 4.4. Desarrollar la infraestructura técnica y los diferentes servicios de la aplicación.

En esta sección se documenta el desarrollo técnico de la aplicación cliente multiplataforma y los mecanismos de persistencia local y sincronización que sustentan la operación del sistema.

### 4.4.1. Codificación Multiplataforma

Para cumplir con el requerimiento de disponibilidad en múltiples sistemas operativos móviles y de escritorio sin duplicar la lógica de negocio ni sacrificar rendimiento nativo, la aplicación cliente se desarrolló utilizando **Kotlin Multiplatform (KMP)** (Kotlin 2.4.21) en conjunto con **Compose Multiplatform** (1.12.2). Este enfoque permite compartir en un único código base común (`commonMain`) las capas de dominio, datos, red, persistencia local, sincronización e interfaz de usuario declarativa, compilando de forma nativa para **Android**, **iOS** y **Escritorio (JVM)**.

El proyecto se estructuró bajo una **arquitectura modular orientada a características y capas** (*feature-based modular architecture*), gestionada mediante convenciones de compilación centralizadas en `build-logic` y catálogo de versiones en Gradle. Esta separación reduce el acoplamiento, facilita el mantenimiento y permite probar cada dominio de forma independiente. La organización de módulos implementada se detalla en la siguiente tabla:

| Módulo                                   | Capa / Rol        | Responsabilidad Principal                                                                                                                                                                                       |
| :--------------------------------------- | :---------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `:core:common`                           | Núcleo            | Utilidades transversales: generación de UUID (`UuidIdGenerator`), abstracción de reloj (`DaioClock`), resultados y manejo del período académico activo (`ActivePeriodStore`).                                   |
| `:core:designsystem`                     | Presentación      | Sistema de diseño DAIO: temas, tipografía, espaciado, animaciones (`DaioMotion`), internacionalización (`DaioStrings`) y componentes UI reutilizables.                                                          |
| `:core:database`                         | Datos             | Esquema SQLite con SQLDelight, controladores por plataforma (`DatabaseDriverFactory`), repositorios locales y almacenamiento de configuración inicial (`OnboardingLocalStore`).                                 |
| `:core:network`                          | Datos             | Cliente HTTP multiplataforma con Ktor (motores OkHttp en Android/JVM y Darwin en iOS), serialización JSON (`kotlinx.serialization`), DTOs de sincronización y bus de expiración de sesión (`SessionExpiryBus`). |
| `:core:platform`                         | Infraestructura   | Contratos multiplataforma (`expect`/`actual`) para almacenamiento seguro persistente, selector y guardado de archivos, apertura de navegador externo, monitoreo de conectividad y notificaciones.               |
| `:core:sync`                             | Dominio / Datos   | Motor de sincronización bidireccional (`SyncEngine`), contratos de *gateways* remotos y publicación del estado de sincronización (`SyncStatus`).                                                                |
| `:feature:auth`                          | Funcionalidad     | Flujo de bienvenida, autenticación, registro, recuperación de contraseña, modo *offline* y pantalla de primer uso.                                                                                              |
| `:feature:academic`                      | Funcionalidad     | Resumen académico, estadísticas de rendimiento, gestión de materias, evaluaciones, horarios, pensum interactivo y documentos.                                                                                   |
| `:feature:planning`                      | Funcionalidad     | Gestión de tareas, criterios, adjuntos, calendario semanal/mensual, eventos, búsqueda unificada, etiquetas y notificaciones.                                                                                    |
| `:feature:settings`                      | Funcionalidad     | Perfil de usuario, preferencias de tema/idioma/fuente, gestión de períodos, sincronización manual y cierre o eliminación de cuenta.                                                                             |
| `:shared`                                | Integración       | Composición raíz de la aplicación (`App.kt`) y contenedor principal de navegación (`MainShell.kt`) que conecta todos los módulos de dominio y presentación.                                                     |
| `:androidApp` / `:desktopApp` / `iosApp` | Puntos de entrada | Empaquetado y arranque específico para Android, escritorio JVM e iOS.                                                                                                                                           |
| `:catalog`                               | Validación UI     | Aplicación ejecutable de catálogo visual para inspección de componentes y temas.                                                                                                                                |

A nivel de arquitectura interna, cada módulo funcional sigue el patrón **MVVM (Model-View-ViewModel)** reactivo combinado con principios de **Arquitectura Limpia**:

- **Capa de Dominio y Repositorios:** define modelos inmutables de dominio e interfaces de repositorio desacopladas de los detalles de almacenamiento o transporte.
- **Capa de Presentación (`ViewModel`):** utiliza `androidx.lifecycle.ViewModel` multiplataforma junto con **Kotlinx Coroutines** y flujos reactivos (`StateFlow` y `Flow`) para exponer estados inmutables a la interfaz de usuario, garantizando actualizaciones automáticas ante cualquier cambio en la base de datos local o en la red.
- **Capa de Interfaz de Usuario (Compose):** pantallas declarativas sin estado directo de negocio, organizadas mediante flujos de navegación encapsulados (`AuthFlow`, `SummaryFlow`, `AcademicFlow`, `PlanningFlow`, `CalendarFlow` y `SettingsFlow`) coordinados por `MainShell`.

Para las capacidades dependientes del sistema operativo, se empleó el mecanismo `expect`/`actual` de Kotlin Multiplatform dentro del módulo `:core:platform`. Esto permitió mantener una API uniforme en `commonMain` mientras se delegan implementaciones nativas específicas en `androidMain`, `iosMain` y `jvmMain` para el almacenamiento seguro de sesiones (`PlatformSecureStorage`), la selección y exportación de documentos (`FilePicker`, `FileSaver`) y la apertura de enlaces externos (`ExternalBrowser`).

Adicionalmente, se implementó una batería de pruebas unitarias automatizadas ejecutables sobre la JVM (`jvmTest`) que valida la lógica de repositorios, cálculos académicos, flujos de autenticación, planificación y el comportamiento del motor de sincronización, verificando la integridad del código compartido junto con la compilación de los módulos de escritorio y catálogo.

---

### 4.4.2. Implementación Offline-First

En correspondencia con los hallazgos obtenidos en la fase diagnóstica —donde la intermitencia de la conectividad a internet se identificó como una de las principales barreras para el uso continuo de herramientas académicas digitales— se implementó una arquitectura **Offline-First** en la que la base de datos local constituye la única fuente de verdad (*Single Source of Truth*) para la interfaz de usuario. Bajo este modelo, todas las operaciones de lectura y escritura se ejecutan inmediatamente sobre el almacenamiento local del dispositivo, garantizando tiempos de respuesta instantáneos y disponibilidad total incluso en ausencia de conexión a la red.

La implementación de esta estrategia se articula en cuatro pilares técnicos:

#### 1. Persistencia local reactiva con SQLDelight
El almacenamiento estructurado en el dispositivo se construyó mediante **SQLDelight** (2.1.0) sobre SQLite, utilizando controladores nativos específicos por plataforma (`android-driver` en Android, `native-driver` en iOS y `sqlite-driver` en JVM/Desktop). El esquema local (`DaioDatabase`) se divide en diez archivos de definición SQL (`.sq`): `AcademicPeriod`, `Curriculum`, `Document`, `Event`, `Integrations`, `Pensum`, `Subject`, `Task`, `Teacher` y `UserSettings`. Mediante la extensión `sqldelight-coroutines`, cada consulta se expone como un `Flow` reactivo que notifica automáticamente a los `ViewModel` y a las pantallas de Compose cuando ocurren inserciones, actualizaciones o eliminaciones locales.

#### 2. Control de cambios, identificadores UUID y borrado lógico
Para permitir la creación y modificación de registros sin coordinación previa con el servidor y evitar colisiones de claves primarias entre múltiples dispositivos, todas las entidades mutables utilizan **identificadores únicos universales (UUID)** generados localmente (`UuidIdGenerator`). Asimismo, las tablas sincronizables incorporan tres columnas de control diseñadas específicamente para la reconciliación incremental:

- `updated_at`: marca de tiempo en milisegundos de la última modificación local o remota, utilizada para el seguimiento incremental y la resolución de conflictos.
- `deleted_at`: marca de tiempo de borrado lógico (*soft delete*), acompañada de índices parciales (`WHERE deleted_at IS NULL`) que mantienen el rendimiento óptimo de las consultas activas sin perder el rastro de eliminaciones pendientes de propagar al servidor.
- `sync_state`: indicador de estado de sincronización del registro (valor por defecto `1` al crearse o modificarse localmente, y actualizado a estado sincronizado tras la confirmación remota).

#### 3. Autonomía operativa en modo Offline
La aplicación contempla de forma explícita el uso sin cuenta remota mediante la opción de continuar en modo *offline* desde el flujo de autenticación. Al seleccionar esta modalidad, el sistema persiste una sesión local segura a través de `PlatformSecureStorage`, habilitando inmediatamente la configuración de primer uso (programa, pensum y período académico) y el acceso completo a todos los módulos de gestión académica, planificación, calendario y documentos sin requerir conectividad previa.

#### 4. Motor de sincronización ordenada y visibilidad de estado
La reconciliación entre el estado local y los servicios remotos es orquestada por la clase `SyncEngine` en el módulo `:core:sync`, en coordinación con `ConnectivityMonitor` y los *gateways* de dominio (`TeacherSyncGateway`, `AcademicSyncGateway`, `PlanningSyncGateway` y `EventSyncGateway`). Cuando el dispositivo cuenta con conectividad y se dispara un ciclo de sincronización (`syncNow`), el motor ejecuta las siguientes etapas:

1. **Detección de cambios pendientes:** consulta en SQLite todos los registros con sincronización pendiente por usuario (docentes, materias, bloques de horario, evaluaciones, tareas, criterios, adjuntos, eventos, temas y requisitos).
2. **Envío ordenado por integridad referencial (*Push*):** transmite las entidades en orden jerárquico —primero entidades padre y luego entidades dependientes (por ejemplo, docentes → materias → bloques de horario y evaluaciones)— dentro de transacciones locales que marcan cada registro como sincronizado únicamente tras la confirmación exitosa del *gateway*.
3. **Actualización incremental (*Pull*):** recupera las modificaciones remotas posteriores a la última marca de sincronización (`lastSyncedAtMillis`) y las aplica sobre la base de datos local, refrescando automáticamente la interfaz reactiva.
4. **Retroalimentación al usuario:** el motor publica su estado en tiempo real mediante la jerarquía sellada `SyncStatus` (`Synced`, `Syncing`, `Pending(count)`, `Offline` y `Error`), la cual se refleja en la interfaz principal (`MainShell`) a través de `SyncStatusBanner`, informando al estudiante cuántos cambios esperan sincronización y ofreciendo un control directo para sincronizar manualmente al restablecer la conexión.
