# Pangwali Language Preservation Fieldwork Engine (BhasaSetu)

An enterprise-grade, offline-first Android application engineered for language documentation, audio fieldwork, and sociolinguistic data preservation. Specifically configured for **Pangwali** (`pgg`), an endangered Indo-Aryan language spoken in the Pangi Valley of Chamba district, Himachal Pradesh, India, and its associated speech varieties (**Sach**, **Killar**, **Dharwasi**, **Purthi**, **Banoshi**, **Bhyunshi**).

## Current fieldwork improvements

The 2.0 app remains the product baseline; its screens and research workflows are being preserved while reliability and data handling are improved. The Home screen now opens a side menu with four main destinations and five additional tools. Other changes add a live microphone and storage page, a default anonymous fieldworker profile, export through Android's save picker, speaker-code audio filenames, correct fieldworker-to-session links, and safer recording start/pause/stop handling. The export ZIP is still unencrypted, and Android decides which listed microphone input is active. Read [FIELDWORK_GUIDE.md](FIELDWORK_GUIDE.md) for the recording flow and privacy limits.

---

## Table of Contents
1. [System Overview & Key Features](#system-overview--key-features)
2. [System Design & Architecture](#system-design--architecture)
3. [Class Inheritance & Symbol Relationships](#class-inheritance--symbol-relationships)
4. [Database Entity Relationship Diagram (ERD)](#database-entity-relationship-diagram-erd)
5. [End-to-End Data Flow Diagrams](#end-to-end-data-flow-diagrams)
   - [Audio Recording Data Flow](#1-audio-recording-data-flow)
   - [Elicitation & Prompt Data Flow](#2-elicitation--prompt-data-flow)
   - [Master Dataset Archival Export Data Flow](#3-master-dataset-archival-export-data-flow)
6. [Detailed Module & Function Reference](#detailed-module--function-reference)
   - [Application Core & Navigation](#1-application-core--navigation)
   - [Hardware Audio Recording Engine](#2-hardware-audio-recording-engine)
   - [Database & Storage Layer](#3-database--storage-layer)
   - [Repositories & State Managers](#4-repositories--state-managers)
   - [ViewModels & UI Orchestration](#5-viewmodels--ui-orchestration)
   - [Utility & Archival Export Engine](#6-utility--archival-export-engine)
7. [Directory Structure](#directory-structure)

---

## System Overview & Key Features

* **High-Fidelity Audio Capture**: Real-time 24-bit PCM mono audio recording at 48 kHz sampling rate with automatic fallback to 16-bit PCM for hardware compatibility.
* **Offline-First Architecture**: Powered by Room database with local audio persistence (`audio/master/RAW`, `audio/master/PROMPT`, `audio/master/TRANSCRIBED`), ensuring operational readiness in low-connectivity mountain fieldwork environments.
* **Sociolinguistic Metadata Hierarchy**: Complete metadata tracking across Contributors (Fieldworkers), Sessions, Speakers (Demographics, Age Groups, Dialects), Consents, Recordings, Prompts, Markers, and Lexicons.
* **Elicitation Workflows**: Native support for Prompt-based elicitation, Hindi Wordlist translation, and Lexicon creation with automated mapping to master dataset schemas.
* **46-Column Master Dataset Export**: Standardized single-click Zip archive generator bundling lossless WAV files, 46-column linking CSVs, complete JSON metadata, and individual entity manifests.

---

## System Design & Architecture

The application adopts the **Modern Android Architecture (MVVM + Clean Architecture)** guidelines using **Jetpack Compose** for the UI, **Kotlin Coroutines & Flow** for asynchronous data handling, **Room** for local database persistence, and an Android **Foreground Service** for background hardware audio recording.

```mermaid
graph TD
    subgraph UI_Layer["UI Layer (Jetpack Compose)"]
        NavGraph["PangwaliNavGraph"]
        Screens["Screens: Home, RawRecording, Prompts, Wordlist, Lexicon, Speakers, Export"]
    end

    subgraph State_Layer["ViewModel & State Layer"]
        VMFactory["PangwaliViewModelFactory"]
        VMs["ViewModels: RawRecordingViewModel, HomeViewModel, SpeakersViewModel, ExportViewModel, etc."]
        CtxVM["RecordingContextViewModel"]
    end

    subgraph Domain_Service_Layer["Service & Business Domain Layer"]
        RecService["RecordingService (Foreground Service)"]
        AudioProc["AudioProcessor (WAV Headers, RMS)"]
        HealthCheck["AudioHealthChecker"]
        IDGen["BhasaSetuIdGenerator"]
        CsvParser["CsvParser"]
        ExportEngine["ExportFormats"]
        ContribMgr["ContributorManager"]
    end

    subgraph Repository_Layer["Repository Layer"]
        SpeakerRepo["SpeakerRepository"]
        RecRepo["RecordingRepository"]
        PromptRepo["PromptRepository"]
        LangRepo["LanguageRepository"]
        ConsentRepo["ConsentRepository"]
        SessionRepo["SessionRepository"]
        MarkerRepo["MarkerRepository"]
    end

    subgraph Data_Layer["Data Layer (Room & Storage)"]
        RoomDB[("PangwaliDatabase (Room, v10)")]
        DAOs["11 DAOs (RecordingDao, SpeakerDao, ContributorDao, etc.)"]
        FS["App Storage (audio/master, exports)"]
    end

    NavGraph --> Screens
    Screens --> VMs
    VMs --> Repository_Layer
    VMs --> RecService
    VMFactory --> VMs
    RecService --> AudioProc
    RecService --> FS
    Repository_Layer --> DAOs
    DAOs --> RoomDB
    ExportEngine --> Repository_Layer
```

---

## Class Inheritance & Symbol Relationships

```mermaid
classDiagram
    class Application
    class ComponentActivity
    class Service
    class RoomDatabase
    class ViewModel
    class Factory

    class PangwaliApp {
        +onCreate()
        -ensureArchivalStorageExists()
    }
    class MainActivity {
        +onCreate()
    }
    class RecordingService {
        +startRecording(outputFile: File)
        +stopRecording()
        +pauseRecording()
        +resumeRecording()
    }
    class PangwaliDatabase {
        +contributorDao() ContributorDao
        +sessionDao() SessionDao
        +speakerDao() SpeakerDao
        +recordingDao() RecordingDao
        +getDatabase(context: Context)$ PangwaliDatabase
    }
    class PangwaliViewModelFactory {
        +create(modelClass: Class~T~): T
    }

    class HomeViewModel {
        +toggleAutoSave(enabled: Boolean)
    }
    class RawRecordingViewModel {
        +bindService(context: Context)
        +startRecording(...)
        +stopRecording()
        +togglePause()
        +addMarker(label: String)
    }
    class SpeakersViewModel {
        +addSpeaker(...)
    }
    class ExportViewModel {
        +generateExport()
    }

    Application <|-- PangwaliApp
    ComponentActivity <|-- MainActivity
    Service <|-- RecordingService
    RoomDatabase <|-- PangwaliDatabase
    Factory <|-- PangwaliViewModelFactory
    ViewModel <|-- HomeViewModel
    ViewModel <|-- RawRecordingViewModel
    ViewModel <|-- SpeakersViewModel
    ViewModel <|-- ExportViewModel
```

---

## Database Entity Relationship Diagram (ERD)

The Room database (`PangwaliDatabase`) consists of 11 core tables modeling fieldwork relationships:

```mermaid
erDiagram
    CONTRIBUTORS ||--o{ SESSIONS : "conducts"
    CONTRIBUTORS ||--o{ SPEAKERS : "registers"
    SPEAKERS ||--o{ CONSENTS : "grants"
    SPEAKERS ||--o{ RECORDINGS : "speaks in"
    SESSIONS ||--o{ RECORDINGS : "contains"
    PROMPTS ||--o{ RECORDINGS : "elicits"
    RECORDINGS ||--o{ MARKERS : "has time-stamps"
    LANGUAGES ||--o{ SPEECH_VARIETIES : "has dialects"

    CONTRIBUTORS {
        string uuid PK
        string contributorCode
        string name
        string village
        string role
        long createdAt
    }

    SESSIONS {
        string uuid PK
        string sessionCode
        string contributorUuid FK
        string name
        string location
        long startedAt
        long endedAt
    }

    SPEAKERS {
        string uuid PK
        string speakerCode
        string contributorUuid FK
        string name
        string nativeName
        string ageYears
        enum ageGroup
        string gender
        string village
    }

    CONSENTS {
        string uuid PK
        string speakerUuid FK
        string scope
        string method
        string status
    }

    RECORDINGS {
        string uuid PK
        string recordingCode
        string sessionUuid FK
        string speakerUuid FK
        string promptUuid FK
        enum language
        enum dialect
        enum recordingType
        string subtype
        enum category
        enum status
        string audioPath
        int sampleRate
        int bitsPerSample
        long durationMs
        string transcript
        string translation
    }

    MARKERS {
        string uuid PK
        string recordingUuid FK
        long startMs
        long endMs
        string label
    }

    PROMPTS {
        string uuid PK
        string text
        string category
        string sourceLanguage
    }
```

---

## Action Icon Data Flow Charts (Visual Guide)

This section maps exactly what happens under the hood when a fieldworker taps any action icon in the app interface.

```mermaid
flowchart TD
    subgraph Action_Icons["User Taps Action Icon"]
        MicIcon["🎙️ Tap Record Icon"]
        PauseIcon["⏸️ Tap Pause Icon"]
        MarkerIcon["🚩 Tap Marker Icon"]
        StopIcon["⏹️ Tap Stop Icon"]
        PlayIcon["▶️ Tap Play Audio Icon"]
        SpeakerIcon["➕ Tap Add Speaker Icon"]
        ImportIcon["📥 Tap Import CSV Icon"]
        ExportIcon["📦 Tap Export Zip Icon"]
    end

    subgraph Service_Logic["Execution Logic"]
        MicLogic["Start RecordingService + Notification\nInit AudioRecord 48kHz PCM\nWrite RIFF WAV Header"]
        PauseLogic["Set isPaused=true\nFreeze Audio Stream Writing\nKeep AudioRecord Warm"]
        MarkerLogic["Record Current Timestamp\nStore in Memory Marker List"]
        StopLogic["Stop AudioRecord + Flush PCM\nPatch WAV Header File Size\nInsert Recording & Markers to DB"]
        PlayLogic["Load Audio File in MediaPlayer\nStart Playback Engine"]
        SpeakerLogic["Generate BSU-SPK Code\nInsert Speaker & Digital Consent"]
        ImportLogic["Single-Pass CSV Parse + Tokenize\nMap to Prompts & Master DB"]
        ExportLogic["Build 46-Column Master CSV + JSON\nZip CSVs & WAV Folders"]
    end

    subgraph Output["Result / State Change"]
        MicRes["Live Waveform + Duration Counter"]
        PauseRes["Paused Waveform + Paused Timer"]
        MarkerRes["Marker Tagged at Timestamp"]
        StopRes["WAV File Saved + Metadata Logged"]
        PlayRes["Audio Audio Output Stream"]
        SpeakerRes["Speaker Listed in Database"]
        ImportRes["Prompts / Words Ready for Recording"]
        ExportRes["ZIP Saved in Downloads Directory"]
    end

    MicIcon --> MicLogic --> MicRes
    PauseIcon --> PauseLogic --> PauseRes
    MarkerIcon --> MarkerLogic --> MarkerRes
    StopIcon --> StopLogic --> StopRes
    PlayIcon --> PlayLogic --> PlayRes
    SpeakerIcon --> SpeakerLogic --> SpeakerRes
    ImportIcon --> ImportLogic --> ImportRes
    ExportIcon --> ExportLogic --> ExportRes
```

---

## Detailed Data Flow Diagrams

### 1. Audio Recording Data Flow (Start 🎙️ -> Pause ⏸️ -> Stop ⏹️)

```mermaid
sequenceDiagram
    autonumber
    actor Fieldworker
    participant UI as RawRecordingScreen
    participant VM as RawRecordingViewModel
    participant Service as RecordingService
    participant Hardware as AudioRecord (MIC)
    participant AudioProc as AudioProcessor
    participant Storage as File Storage
    participant DB as PangwaliDatabase (Room)

    Fieldworker->>UI: 🎙️ Tap "Start Recording"
    UI->>VM: startRecording(speakerUuid, recordingType, dialect, category)
    VM->>DB: Insert Draft SessionEntity & RecordingEntity (STATUS: DRAFT)
    VM->>Service: startRecording(outputFile)
    Service->>Hardware: Initialize AudioRecord (48kHz Mono, 24-bit / 16-bit)
    Service->>Storage: Create WAV file & call AudioProcessor.writeWavHeader()
    Hardware-->>Service: PCM ByteArray Buffer Stream
    loop Recording Loop (Dispatchers.IO)
        Service->>Storage: Write PCM bytes to FileOutputStream
        Service->>AudioProc: Calculate RMS & Peak Amplitude
        Service-->>VM: Update amplitude (StateFlow) & timerMs (StateFlow)
        VM-->>UI: Render Waveform & Duration Counter
    end

    Fieldworker->>UI: ⏸️ Tap "Pause Recording"
    UI->>VM: togglePause()
    VM->>Service: pauseRecording()
    Service-->>UI: Freeze Waveform & Hold Timer

    Fieldworker->>UI: 🚩 Tap "Add Marker"
    UI->>VM: addMarker("Marker")
    VM->>VM: Append Timestamp (e.g. 14250ms) to In-Memory Marker List

    Fieldworker->>UI: ⏹️ Tap "Stop Recording"
    UI->>VM: stopRecording()
    VM->>Service: stopRecording()
    Service->>Storage: Flush stream & call AudioProcessor.updateWavHeader()
    VM->>DB: Update RecordingEntity (STATUS: SAVED, durationMs, fileSizeBytes)
    VM->>DB: Insert all tagged MarkerEntities to markers table
    VM->>UI: Display Review Dialog or Return to Home
```

---

### 2. Elicitation & Prompt Data Flow (Tap Item 📝 -> Record Audio 🎙️)

```mermaid
sequenceDiagram
    autonumber
    actor Fieldworker
    participant Screen as PromptsScreen / WordlistScreen
    participant CtxVM as RecordingContextViewModel
    participant RawVM as RawRecordingViewModel
    participant RecScreen as RawRecordingScreen

    Fieldworker->>Screen: 📝 Select Elicitation Item (Hindi Prompt / Word)
    Screen->>CtxVM: setPrompt(id, text, category, RecordingType.TRANSCRIBED)
    Screen->>RawVM: Navigate to RawRecordingScreen
    RawVM->>CtxVM: Read active prompt context
    RawVM->>RecScreen: Pre-populate Prompt Card & set Subtype = "RECORDED_TRANSCRIPTION"
    Fieldworker->>RecScreen: 🎙️ Tap Record Icon to capture spoken Pangwali
    RecScreen->>RawVM: Save Recording tied to promptUuid in Room DB
```
    Screen->>RawVM: Navigate to RawRecordingScreen
    RawVM->>CtxVM: Read active prompt context
    RawVM->>RecScreen: Pre-populate Prompt Card & set Subtype = "RECORDED_TRANSCRIPTION"
    Fieldworker->>RecScreen: Record Prompt Audio
    RecScreen->>RawVM: Save Recording tied to promptUuid
```

---

### 3. Master Dataset Archival Export Data Flow

```mermaid
sequenceDiagram
    autonumber
    actor Fieldworker
    participant UI as ExportScreen
    participant VM as ExportViewModel
    participant Formats as ExportFormats
    participant Repos as Repositories (Speaker, Recording, Session, etc.)
    participant FS as File System (Zip & Downloads)

    Fieldworker->>UI: Tap "Export Master Dataset"
    UI->>VM: generateExport()
    VM->>Repos: Query all Speakers, Recordings, Sessions, Contributors, Consents, Markers
    VM->>Formats: generateMasterDatasetCsv() [46-Column Linking CSV]
    VM->>Formats: generateContributorCsv(), generateSpeakerCsv(), generateMarkerCsv()
    VM->>Formats: generateCompleteMetadataJson()
    VM->>FS: Create ZipOutputStream ("Pangwali_Master_Dataset_<timestamp>.zip")
    VM->>FS: Write MASTER_DATA.csv, METADATA.csv, individual CSVs & JSON
    VM->>FS: Compress audio files into AUDIO/RAW/, AUDIO/PROMPT/, AUDIO/TRANSCRIBED/
    VM-->>UI: Display Export Success Path in Downloads Directory
```

---

## Detailed Module & Function Reference

### 1. Application Core & Navigation

| File / Class | Function / Member | Purpose & Description |
| :--- | :--- | :--- |
| `PangwaliApp` | `onCreate()` | App entry point; initializes storage paths and logs fieldwork engine setup. |
| `PangwaliApp` | `ensureArchivalStorageExists()` | Verifies and creates `audio/master` and `exports` directories on external storage. |
| `MainActivity` | `onCreate(savedInstanceState)` | Initializes Room DB, instantiates repositories, builds `PangwaliViewModelFactory`, and sets Jetpack Compose content with `BhasaSetuTheme`. |
| `PangwaliNavGraph` | `PangwaliNavGraph(...)` | Composable declaration handling navigation between `ContributorSetup`, `Home`, `RawRecording`, `Prompts`, `Lexicon`, `Recordings`, `Speakers`, `Map`, and `Export` screens. |
| `Screen` | `Screen(route)` | Sealed class defining unique navigation routes (`home`, `raw_recording`, `speakers`, `export`, etc.). |

---

### 2. Hardware Audio Recording Engine

| File / Class | Function / Member | Purpose & Description |
| :--- | :--- | :--- |
| `RecordingService` | `startRecording(outputFile)` | Configures `AudioRecord` at 48kHz mono, attempts 24-bit PCM initialization (`ENCODING_PCM_24BIT_PACKED`), falls back to 16-bit PCM, starts foreground service notification, and writes audio stream to disk. |
| `RecordingService` | `pauseRecording()` | Pauses PCM reading and timer accumulation without closing audio stream. |
| `RecordingService` | `resumeRecording()` | Resumes PCM buffer reading and updates paused time metrics. |
| `RecordingService` | `stopRecording()` | Stops `AudioRecord`, flushes `FileOutputStream`, triggers WAV header byte update, and stops foreground service. |
| `AudioProcessor` | `writeWavHeader(out, rate, channels, bits)` | Writes 44-byte RIFF/WAVE header placeholder into `FileOutputStream`. |
| `AudioProcessor` | `updateWavHeader(file)` | Opens `RandomAccessFile` in `"rw"` mode to patch accurate RIFF chunk size and data byte count after recording completes. |
| `AudioProcessor` | `calculateRms(buffer: ShortArray)` | Computes Root Mean Square (RMS) signal energy for 16-bit PCM arrays. |
| `AudioProcessor` | `calculateRms24Bit(buffer: ByteArray, bytesRead)` | Decodes 3-byte little-endian 24-bit PCM samples and calculates RMS amplitude. |

---

### 3. Database & Storage Layer

| File / Class | Function / Member | Purpose & Description |
| :--- | :--- | :--- |
| `PangwaliDatabase` | `getDatabase(context)` | Thread-safe singleton instantiation of Room Database with migrations and initial data seeding. |
| `PangwaliDatabase` | `seedPangwaliData(db)` | Pre-populates default `LanguageEntity` ("Pangwali", `pgg`) and speech varieties ("Sach", "Bhyunshi", "Banoshi"). |
| `MIGRATION_9_10` | `migrate(db)` | Database migration adding `dialectSource` and `subtype` columns while normalizing legacy recording types. |
| `SpeakerDao` | `getAllSpeakers()`, `insertSpeaker()`, etc. | Reactive Flow queries and CRUD operations for `speakers` table. |
| `RecordingDao` | `getAllRecordings()`, `getTotalDurationMs()`, etc. | Reactive queries for recording catalog and aggregate statistics. |
| `SpeakerFolderManager`| `createSpeakerFolderStructure(...)` | Creates dedicated disk directory layout per speaker (`speakers/<speakerCode>/audio/...`). |

---

### 4. Repositories & State Managers

| File / Class | Function / Member | Purpose & Description |
| :--- | :--- | :--- |
| `SpeakerRepository` | `allSpeakers`, `setActiveSpeaker()`, `insertSpeaker()` | Exposes active speakers flow and manages selected speaker state. |
| `RecordingRepository`| `allRecordings`, `insertRecording()`, `getTotalDurationMs()` | Centralized recording data access layer. |
| `ContributorManager` | `resolveContributor()`, `createProfile()` | Manages current fieldworker profile state and resolves existing self-contributor records. |
| `SettingsRepository` | `isAutoSaveEnabled`, `setAutoSaveEnabled()` | Manages fieldworker app preferences using `SharedPreferences`. |

---

### 5. ViewModels & UI Orchestration

| File / Class | Function / Member | Purpose & Description |
| :--- | :--- | :--- |
| `PangwaliViewModelFactory` | `create(modelClass)` | Instantiates all application ViewModels with required repository dependencies. |
| `RawRecordingViewModel` | `bindService()`, `startRecording()`, `stopRecording()`, `addMarker()` | Binds to `RecordingService`, orchestrates audio capture state, updates amplitude state flows, and manages recording drafts. |
| `HomeViewModel` | `uiState`, `toggleAutoSave()` | Aggregates progress metrics for Hindi prompts, natural speech targets, recent speaker list, and total duration. |
| `SpeakersViewModel` | `addSpeaker(...)` | Generates standardized speaker code (`SPK-C001-0001`), creates speaker entity, and registers consent record. |
| `RecordingsViewModel` | `playRecording(path)`, `stopPlayback()` | Manages Android `MediaPlayer` audio preview for recorded field files. |
| `ExportViewModel` | `generateExport()` | Asynchronously executes full archival package zip export with CSV master datasets and metadata. |
| `RecordingContextViewModel` | `setPrompt()`, `setDialect()`, `clearPrompt()` | Preserves shared elicitation context across navigation screens. |

---

### 6. Utility & Archival Export Engine

| File / Class | Function / Member | Purpose & Description |
| :--- | :--- | :--- |
| `ExportFormats` | `generateMasterDatasetCsv(...)` | Generates 46-column Master Data CSV linking recordings, speakers, sessions, contributors, and consents. |
| `ExportFormats` | `generateCompleteMetadataJson(...)` | Constructs a structured, pretty-printed JSON document with export statistics and complete entity trees. |
| `ExportFormats` | `generateManifestCsv(recordings)` | Creates subset CSV manifests for individual audio folders (`AUDIO/RAW`, `AUDIO/PROMPT`, `AUDIO/TRANSCRIBED`). |
| `BhasaSetuIdGenerator`| `generateContributorId()`, `generateSpeakerId()`, `generateRecordingId()` | Generates standardized field identifiers (`BSU-C001`, `SPK-C001-0001`, `REC-C001-SPK0001-0001`). |
| `CsvParser` | `detectAndParse()`, `parsePromptsCsv()`, `mapToRecordingEntities()` | Inspects uploaded CSV headers, categorizes schema type, and converts rows into Room entities. |
| `AudioHealthChecker` | `checkHealth(audioFile, durationMs)` | Performs health verification on audio recordings (file integrity, duration thresholds, clipping). |

---

## Directory Structure

```
app/src/main/java/org/pangwali/preservation/
├── PangwaliApp.kt                    # Application Entry & Archival Storage Setup
├── MainActivity.kt                   # ComponentActivity & ViewModel Factory Setup
├── audio/
│   └── RecordingService.kt           # 24-bit/16-bit PCM Foreground Recording Service
├── data/
│   ├── ContributorManager.kt         # Fieldworker Profile Resolution & Creation
│   ├── db/
│   │   ├── DAOs.kt                   # 11 Room Data Access Objects
│   │   ├── Entities.kt               # Database Entities & Sociolinguistic Enums
│   │   ├── PangwaliDatabase.kt       # Room Database Definition & Migrations
│   │   └── TypeConverters.kt         # Room Type Converters
│   ├── repository/                   # Domain Repositories
│   │   ├── ConsentRepository.kt
│   │   ├── ContributorRepository.kt
│   │   ├── LanguageRepository.kt
│   │   ├── MarkerRepository.kt
│   │   ├── PromptRepository.kt
│   │   ├── RecordingRepository.kt
│   │   ├── SessionRepository.kt
│   │   └── SpeakerRepository.kt
│   ├── settings/
│   │   └── SettingsRepository.kt     # App Settings & Preferences
│   └── storage/
│       └── SpeakerFolderManager.kt   # Per-Speaker Directory Layout Manager
├── ui/
│   ├── PangwaliViewModelFactory.kt   # Central ViewModel Factory
│   ├── components/                   # Reusable UI Composables
│   │   └── AudioVisualizer.kt
│   ├── navigation/                   # Jetpack Compose Navigation Graph & Routes
│   │   ├── PangwaliNavGraph.kt
│   │   └── Screen.kt
│   ├── screens/                      # UI Screens & ViewModels
│   │   ├── contributor/
│   │   ├── export/
│   │   ├── home/
│   │   ├── lexicon/
│   │   ├── map/
│   │   ├── prompts/
│   │   ├── recording/
│   │   ├── recordings/
│   │   ├── speakers/
│   │   └── wordlist/
│   └── theme/                        # Material 3 Color, Theme & Typography
└── utils/
    ├── AudioHealthChecker.kt         # Audio Integrity & Health Inspection
    ├── AudioProcessor.kt             # RIFF/WAVE Header & RMS Amplitude Engine
    ├── BhasaSetuIdGenerator.kt       # Fieldwork Entity ID Generator
    ├── CsvParser.kt                  # CSV Elicitation & Import Parser
    └── ExportFormats.kt              # 46-Column Master Dataset & JSON Export Engine
```
