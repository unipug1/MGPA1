# MGP A1 - Study App

**DX1234 Mobile Game Programming · AY2026 S2**

## Team Members

| Name | Admin Number |
|---|---|
| New Kai Zheng Kaiser | 250383L |
| Wong Sze Yee | 250384T |

## How to Build and Run the Project

### Prerequisites
* **SDK Platform:** Android 16 (API Level 36.0 or compatible)
* **Permissions:** Requires `INTERNET` permissions (declared in `AndroidManifest.xml` as `<uses-permission android:name="android.permission.INTERNET"/>`)

### Instructions

1. **Clone & Open in Android Studio:**
   ```bash
   git clone <your-repository-url>
   cd <your-project-folder>
   ```
   Open the project folder in Android Studio and wait for Gradle to finish syncing.

2. **Run on an Emulator or Physical Device:**
   * **Emulator:** Select a configured Android Emulator (API 36) from the top device dropdown and click **Run (`▶`)**.
   * **Physical Device:** Enable **Developer Options** (tap *Build number* 7 times in phone settings) and turn on **USB debugging**. Connect the phone via USB, accept the debugging prompt, select your device from the top dropdown, and click **Run (`▶`)**.

3. **Alternative: Build or Sideload the Debug APK:**
   * **Generate APK:** In Android Studio, go to **Build → Generate App Bundles or APKs → Generate APKs** (outputs to `app/build/outputs/apk/debug/app-debug.apk`).
   * **Install via ADB:** Connect a device with USB debugging enabled and run:
     ```bash
     adb install -r app/build/outputs/apk/debug/app-debug.apk
     ```
     *(Alternatively, transfer `app-debug.apk` to the phone and allow "Install unknown apps" when prompted.)*

---

## Build (Remove?)

```bash
./gradlew installDebug
```

---

## Who did what

### Kaiser
* **UI Screens:** Login Page, To-Do Page, Calendar Page, Music Page, and Settings Page.
* **Data Layer & Networking:** Integrated MockAPIDog for data retrieval. Implemented Loading, Success and Error UI states, asynchronous network requests, request cancellation, connection timeouts and retry mechanisms.
* **State & Validation:** Implemented state preservation across screen navigation and device rotation using ViewModels, StateFlow, rememberSaveable and state holders. Handled empty lists, missing data, network failures, input validation and Android back navigation.
* **Animations:** Implemented swiping animations across music, calendar and growing dialog animation with music

### Sze Yee
* **Screens:** Home Page, Groups Page, Flashcards Page, Rankings Page, and Statistics Page.
* **Data Layer & Networking:** Integrated MockAPIDog for data retrieval. Implemented Loading, Success and Error UI states, asynchronous network requests, request cancellation, connection timeouts and retry mechanisms.
* **State & Edge Cases:** Implemented state preservation across screen navigation and device rotation using ViewModels, StateFlow, rememberSaveable and state holders. Handled empty lists, missing data, network failures, input validation and Android back navigation.
* **Animations:** Implemented flashcard swipe and rotation animations, animated memorisation progress indicators, swipe to remove group member animation, ranking progress bar animations, and animated transitions between study screen pages.

### Both (Kaiser & Sze Yee)
* App integration, merging feature branches and error state testing.

---

## GenAI Acknowledgement

### ChatGPT — OpenAI
* **What it was used for:** Generating mock data and explaining advanced Kotlin coroutine concepts.
* **How it was used:** Used to generate sample data for the APIs, and to understand concepts not covered in class such as `currentCoroutineContext().ensureActive()`, which prevents a cancelled network request from publishing its result.


### Claude — Anthropic
* **What it was used for:** Debugging and learning UI components.
* **How it was used:** Used to help identify and fix bugs in the codebase, and to learn how to implement Jetpack Compose features like `DatePicker`.

---

## Broken / Unused Branches
The following branches were used during development and testing (but are now obsolete/broken):
- szeyee-groupspage
- szeyee
- integration-2