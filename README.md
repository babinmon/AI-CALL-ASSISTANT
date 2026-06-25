# AI Contact Assistant

Hands‑free Android assistant for voice‑controlled calls and messaging. Built with Jetpack Compose, Hilt for DI, Room for nickname management, and Android’s native SpeechRecognizer/TextToSpeech APIs. Features natural‑language command parsing, Levenshtein distance contact matching, and a conversation state machine that disambiguates contacts and confirms actions before execution for seamless, eyes‑off communication.


## Tech Stack
- **UI**: Jetpack Compose + Material3
- **Architecture**: MVVM + Clean Architecture
- **DI**: Hilt
- **Local Storage**: Room
- **Navigation**: Navigation3
- **Voice**: Android SpeechRecognizer + TextToSpeech
- **Kotlin**: 2.1.0
- **Coroutines**: 1.10.2


## Setup Instructions

### 1. Prerequisites
- Android Studio Koala or later (or any IDE that supports AGP 9.0.1)
- JDK 17 or later
- Android SDK with API 26+ (minSdk)
- An Android device (recommended, as emulators may have voice recognition limitations)

### 2. Clone or Open the Project
1. Open the project in Android Studio
2. Let Gradle sync the dependencies

### 3. Configure Gradle (Optional)
- The project includes `gradle.properties` with custom settings to prevent OneDrive file locking:
  ```properties
  org.gradle.project.buildDir=C:\\BuildCache\\AIContactAssistant
  ```
  If you want to use the default build directory, comment out or remove this line.

- Also verify the Java home path matches your system:
  ```properties
  org.gradle.java.home=C:\\Program Files\\Java\\jdk-22
  ```

### 4. Run the App
1. Connect your Android device or start an emulator
2. Click **Run** in Android Studio or use the Gradle command:
   ```bash
   ./gradlew installDebug
   ```

### 5. Grant Permissions
When you first open the app, grant these permissions:
- **Microphone** for speech recognition
- **Contacts** to read your contacts
- **Phone** to make calls
- **SMS** to send messages (optional)


## Usage
- Say "Call John" to initiate a call
- Say "Message John I'm running late" to open the SMS app with a pre‑filled message
- Use nicknames by assigning them in the Nickname screen
- The assistant will confirm actions before executing them


## Features
- Voice command parsing for calls and messages
- Fuzzy contact matching with Levenshtein distance
- Custom nickname support (stored locally in Room)
- Multi‑step conversation flow (disambiguation + confirmation)
- Completely hands‑free operation
- Material3 UI with Jetpack Compose
