# BhasaSetu fieldwork guide

This guide explains how the existing 2.0 app records audio and where its research data is stored.

## Recording flow

1. On launch, the app checks for the saved fieldworker profile. If none exists, create one. The default profile is anonymous; name and village are optional.
2. From Home, choose **Start Recording**. Select a speaker and recording profile, then tap the microphone button. Android asks for microphone permission the first time.
3. The recording ViewModel links a session to the saved fieldworker profile and creates an incomplete draft row. It stores audio in app-specific storage and uses the speaker code, not the speaker's name, in the WAV filename.
4. `RecordingService` tries packed 24-bit PCM on Android 12 and newer, then falls back to 16-bit if the input cannot initialize it. Android 10 and 11 use 16-bit. Both request 48 kHz mono PCM when the device supports it.
5. The service reads PCM chunks without blocking pause controls and writes them after a 44-byte WAV header. It publishes the timer, active bit depth, and RMS level for the waveform.
6. **Pause** keeps reading and discards incoming audio; the timer excludes paused time. **Mark** saves the current timer position in the catalog.
7. **Stop** requests an orderly end. The service closes the file and updates the WAV header before the ViewModel saves the final duration and status in Room. If capture or storage fails, the partial WAV is kept and marked incomplete when it is long enough to use.

The app separates sound from its description: the WAV file contains audio, while the Room database stores speaker/session/consent context, file path, review fields, and markers.

```mermaid
flowchart LR
  Screen[Record screen] --> VM[Recording ViewModel]
  VM -->|speaker/session + file path| Service[Foreground RecordingService]
  Service --> Input[Android AudioRecord]
  Input -->|PCM chunks| Wav[WAV file in app storage]
  Service -->|timer + RMS| Screen
  VM -->|metadata + markers| DB[(Room database)]
  Wav --> DB
```

## Where to find things

- Tap the Home screen's menu button to open the side menu. It groups four main destinations—Home, Start recording, Dataset Library, and Speaker Profiles—above five additional tools.
- **Speakers** stores speaker profiles and consent information.
- **Translation Data Prompts**, **Lexicon**, and **Wordlist** are the elicitation tools.
- **Dataset Library** shows recordings and review actions.
- **Settings & Microphones** lists Android-reported input microphones, their advertised sample rates, channel counts, and encodings; it also shows audio storage use and privacy information.
- **Export Package** writes the research archive to a location you select with Android's file picker.

## What the microphone list means

The Settings page shows inputs Android reports as connected. Those capability values are advisory. The recorder asks Android for its active/default input; it does not yet let you lock a specific USB or Bluetooth input. Check the saved take and its sound before collecting important material.

## Privacy

- The app requests microphone access but does not request internet access or GPS location. Android backup is disabled. A speaker's village is entered manually and can appear in exported research metadata.
- Audio stays in app-specific storage until an export is created. It is private to the app, but it is not separately encrypted at rest.
- The export archive includes WAV audio and identifying research metadata. It is not encrypted. Choose a controlled location and handle the resulting ZIP as sensitive data.
- The fieldworker profile defaults to an anonymous code. Speaker names and other details can still be included in the dataset; review the export before sharing it. Audio filenames use speaker codes rather than names.

## Remaining checks before important fieldwork

The recorder now guards 24-bit support, keeps pause timing aligned with saved audio, interprets signed 24-bit samples for its level meter, and waits for WAV finalization before completing a take. A build cannot prove how a particular phone or USB microphone sounds. Before important fieldwork, make a quiet-room test take, listen back, inspect the WAV, then repeat with each external microphone you plan to use.
