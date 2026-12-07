# Libreta Offline

![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Compose%20BOM-2026.02.01-4285F4?logo=jetpackcompose&logoColor=white)
![Room](https://img.shields.io/badge/Room-2.8.5%20(v2)-00897B)
![Hilt](https://img.shields.io/badge/Hilt-2.60.1%20%2B%20KSP-4CAF50)
![Min SDK](https://img.shields.io/badge/Android-API%2028%2B-3DDC84?logo=android&logoColor=white)
![Tests](https://img.shields.io/badge/Unit%20Tests-25%20JVM%20passing-success)

Aplicación **Android nativa moderna (MAD)** 100% offline construida con **Kotlin + Jetpack Compose + Material 3**, enfocada en persistencia relacional local (**Room + KSP** con migración versionada `v1 → v2`), inyección de dependencias (**Hilt**), adjuntos multimedia privados (**Photo Picker + Cámara + Coil 3**), generación y compartición segura de comprobantes **PDF** (`PdfDocument` + **`FileProvider`**) y recordatorios diferidos con **`WorkManager`** y permiso runtime **`POST_NOTIFICATIONS`**.

---

## Funcionalidades

- **Listado maestro y búsqueda reactiva en vivo:**
  - Consultas SQL reactivas (`Flow<List<FichaSummary>>`) que filtran conforme se escribe por título o subtítulo de ficha y por título, observación o categoría de sus registros hijos (con escape seguro de comodines `LIKE`).
  - Totales acumulados y cantidad de registros calculados directamente en SQLite (`LEFT JOIN` + `GROUP BY`).
- **Relación 1:N (`Ficha` → `Registro`) con CRUD completo:**
  - Alta y edición reutilizable de fichas y registros con borradores respaldados en `SavedStateHandle` ante rotación y *Process Death*.
  - Categorización de registros (`General`, `Pago`, `Comprobante`, `Mantenimiento`, `Nota`), montos opcionales en centavos sin errores de punto flotante (`MoneyFormatter`) y selectores Material 3 de fecha y hora con conversión UTC segura (`LibretaDateTime`).
  - Borrado en cascada (`ForeignKey.CASCADE`) con confirmación explícita y limpieza automática de fotos asociadas.
- **Fotos adjuntas en almacenamiento privado (`filesDir/photos/`):**
  - Selección desde galería con **Android Photo Picker** (`PickVisualMedia`) y captura rápida con cámara (`TakePicture` + `FileProvider`, sin declarar permiso `CAMERA`).
  - Copia privada en `context.filesDir/photos/`, validación de archivos no vacíos y contención canónica, vista previa y miniaturas clicables con **Coil 3**.
- **Exportación y compartición de PDFs (`filesDir/pdfs/`):**
  - Generación local de comprobantes A4 con `android.graphics.pdf.PdfDocument`, `StaticLayout` y paginación automática (por registro individual con foto embebida y por ficha completa).
  - Apertura en visor externo (`ACTION_VIEW`) y compartición (`ACTION_SEND` con `ClipData.newUri`) vía `FileProvider` (`content://` + `FLAG_GRANT_READ_URI_PERMISSION`).
- **Recordatorios programados en segundo plano (`WorkManager`):**
  - Programación (`10s`, `1m`, `15m`, `1h` + nota opcional), reprogramación y cancelación de trabajos únicos (`OneTimeWorkRequest` + `@HiltWorker`).
  - Canal de notificaciones (`libreta_reminders`), icono monocromático dedicado, solicitud en tiempo de ejecución de `POST_NOTIFICATIONS` (API 33+) con acceso a Ajustes ante rechazo, y deep-link directo al detalle de la ficha al tocar la notificación.
- **Migración explícita Room `v1 → v2`:**
  - Incorpora la columna `category TEXT NOT NULL DEFAULT 'General'` en `registros` mediante `LibretaDatabaseMigrations.MIGRATION_1_2` sin pérdida de datos y sin `fallbackToDestructiveMigration()`.

---

## Arquitectura (MAD + UDF)

La app sigue la **Guide to App Architecture** con **Single-Activity** (`enableEdgeToEdge()`), **Unidirectional Data Flow** (`StateFlow` + `collectAsStateWithLifecycle()`), separación `*Route` / `*Screen` stateless e inyección de dependencias con **Hilt + KSP**.

```mermaid
flowchart LR
    UI["Compose UI (Stateless Screen)"] -->|Eventos| VM["Hilt ViewModel (StateFlow / UDF)"]
    VM -->|UiState inmutable| UI
    VM --> SSH["SavedStateHandle (Borradores y búsqueda)"]
    VM --> Repo["RoomLibretaRepository (withTransaction)"]
    Repo --> Room["LibretaDatabase v2 (FichaDao / RegistroDao)"]
    VM --> Media["LocalPhotoStorage / AndroidPdfExporter (filesDir + FileProvider)"]
    VM --> Work["WorkManagerReminderScheduler"]
    Work --> Worker["FichaReminderWorker (@HiltWorker)"]
    Worker --> Repo
    Worker --> Notif["ReminderNotificationHelper (Channel + Deep-link)"]
```

### Decisiones técnicas destacadas
- **Sin `Long?` en rutas `@Serializable`:** Navigation Compose utiliza `NO_ID = -1L` como centinela tipado en lugar de `Long?`.
- **Bitmap software para `PdfDocument`:** `AndroidPdfExporter` fuerza `ImageDecoder.ALLOCATOR_SOFTWARE` al decodificar fotos para dibujarlas sobre el `Canvas` de `PdfDocument` sin lanzar excepción por *Hardware Bitmaps*.
- **WorkManager inicializado por Hilt:** `AndroidManifest.xml` deshabilita `androidx.work.WorkManagerInitializer` mediante `androidx.startup.InitializationProvider` para que `LibretaOfflineApplication` (`Configuration.Provider`) provea `HiltWorkerFactory`.
- **Tests de migración `v1 → v2` sin emulador:** `LibretaDatabaseMigrationTest` ejecuta los esquemas exportados reales (`1.json` → `2.json`) sobre SQLite nativo en JVM mediante `androidx.sqlite:sqlite-bundled-jvm`, complementado por `LibretaDatabaseInstrumentedMigrationTest` (`MigrationTestHelper`) en `androidTest`.

---

## Stack técnico

Versiones centralizadas en [`gradle/libs.versions.toml`](gradle/libs.versions.toml):

| Componente | Versión / Referencia | Uso principal |
| :--- | :--- | :--- |
| **Android Gradle Plugin (AGP)** | `9.5.3` | Compilación con Kotlin built-in (`minSdk 28`, `compileSdk / targetSdk 37`) |
| **Kotlin + KSP** | `2.2.10` / `2.3.7` | Lenguaje, coroutines, serialización y procesamiento de anotaciones |
| **Jetpack Compose BOM** | `2026.02.01` | UI declarativa + Material 3 + `material-icons-core` |
| **AndroidX Lifecycle & Navigation** | `2.11.1` / `2.10.2` | `ViewModel`, `SavedStateHandle`, `collectAsStateWithLifecycle()` y rutas `@Serializable` |
| **Hilt + AndroidX Hilt** | `2.60.1` / `1.4.0` | DI en app, ViewModels (`hilt-lifecycle-viewmodel-compose`) y `WorkManager` (`hilt-work`) |
| **Room** | `2.8.5` | Persistencia relacional 1:N, `Flow`, transacciones, exportación de esquemas y `Migration(1, 2)` |
| **Coil 3 (`coil-compose`)** | `3.3.0` | Carga asíncrona de fotos locales desde `filesDir` |
| **WorkManager (`work-runtime-ktx`)** | `2.11.0` | Recordatorios diferidos únicos (`OneTimeWorkRequest`) |
| **SQLite Bundled JVM (`sqlite-bundled-jvm`)** | `2.6.2` | Test real de migración `v1 → v2` en JVM sin Robolectric |

---

## Estructura del proyecto

```text
app/
├── schemas/com.tufdora.libretaoffline.data.local.LibretaDatabase/
│   ├── 1.json                                     # Esquema exportado Room v1
│   └── 2.json                                     # Esquema exportado Room v2 (+ category)
└── src/
    ├── main/java/com/tufdora/libretaoffline/
    │   ├── LibretaOfflineApplication.kt           # @HiltAndroidApp + Configuration.Provider + canal
    │   ├── MainActivity.kt                        # Activity Edge-to-Edge + deep-link de notificaciones
    │   ├── model/LibretaModels.kt                 # Ficha, FichaSummary, Registro, RegistroCategory, FichaDetail
    │   ├── data/
    │   │   ├── LibretaRepository.kt               # Contrato único de datos
    │   │   ├── RoomLibretaRepository.kt           # Transacciones Room + limpieza de fotos huérfanas
    │   │   ├── local/                             # Entities, DAOs, LibretaDatabase v2, LibretaDatabaseMigrations
    │   │   ├── media/                             # PhotoStorage + LocalPhotoStorage (filesDir/photos)
    │   │   ├── pdf/                               # PdfExporter + AndroidPdfExporter (PdfDocument)
    │   │   └── reminder/                          # FichaReminderWorker, ReminderNotificationHelper, Scheduler
    │   ├── di/                                    # DatabaseModule, RepositoryModule, MediaModule, ReminderModule
    │   ├── navigation/                            # AppRoutes (@Serializable) + LibretaNavHost
    │   ├── ui/                                    # fichas/, detail/, fichaform/, registroform/, theme/
    │   └── util/                                  # MoneyFormatter, LibretaDateTime, SqlLikeEscaper, PdfContentBuilder, PdfShareIntents, ReminderMessageBuilder
    ├── androidTest/java/com/tufdora/libretaoffline/
    │   └── data/local/LibretaDatabaseInstrumentedMigrationTest.kt
    └── test/java/com/tufdora/libretaoffline/
        ├── data/                                  # Fakes en memoria + LibretaDatabaseMigrationTest (SQLite real)
        ├── ui/                                    # FichasListViewModelTest, FichaDetailViewModelTest, FichaFormViewModelTest, RegistroFormViewModelTest
        └── util/                                  # MoneyFormatterTest, LibretaDateTimeTest, SqlLikeEscaperTest, PdfContentBuilderTest, ReminderMessageBuilderTest
```

---

## Cómo compilar y probar

### Requisitos
- **Android Studio** reciente (o **JDK 21/25** compatible con Gradle 9.9 y Android SDK 37).
- Dispositivo Android (API 28+, idealmente API 33+ para probar el diálogo de `POST_NOTIFICATIONS`) o emulador con KVM.

### Comandos

```bash
# Compilar APK debug
./gradlew :app:assembleDebug

# Ejecutar las 10 suites / 25 tests unitarios JVM (incluye migración Room v1 -> v2 en SQLite real)
./gradlew :app:testDebugUnitTest

# Compilar tests instrumentados (incluye MigrationTestHelper)
./gradlew :app:compileDebugAndroidTestKotlin

# Ejecutar tests instrumentados en emulador o teléfono conectado
./gradlew :app:connectedDebugAndroidTest
```

### Verificación manual recomendada en dispositivo / emulador
1. **Migración `v1 → v2` sin pérdida de datos:** instalar primero la build del Bloque 1/2/3 (`version = 1`), crear fichas y registros, actualizar con `./gradlew :app:installDebug` (sin desinstalar) y verificar que los registros previos siguen visibles con categoría `General`.
2. **Fotos y PDF:** adjuntar una foto desde galería o cámara en un registro, eliminar la foto original de la galería y confirmar que sigue visible en la app; luego exportar un PDF y abrirlo o compartirlo.
3. **WorkManager y notificaciones:** programar un recordatorio a `10 segundos`, cerrar la app desde Recientes, esperar la notificación, tocarla para validar el deep-link a la ficha e inspeccionar trabajos con:
   ```bash
   adb shell dumpsys jobscheduler | grep -A 5 com.tufdora.libretaoffline
   ```
