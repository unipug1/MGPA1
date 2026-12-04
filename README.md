# MGP A1 - Study App

**DX1234 Mobile Game Programming · AY2026 S2**

## Team Members

| Name | Admin Number |
|---|---|
| New Kai Zheng Kaiser | 250383L |
| Wong Sze Yee | 250384T |

## How to Build and Run the Project

### Prerequisites

- **IDE:** Android Studio 2026.1
- **SDK Platform:** Android 16 (API Level 36 or compatible)
- **Emulator:** Pixel 8 (API 36) or a compatible physical Android device
- **SDK Tools:** Android SDK Build-Tools, Android Emulator and Android SDK Platform-Tools
- **Internet Connection:** Required for Gradle dependencies and API requests.
- **Permissions:** The `INTERNET` permission is declared in `AndroidManifest.xml`.

### Part A: Install Android Studio

1. Download [Android Studio 2026.1](https://developer.android.com/studio).
2. Install Android Studio by following the [installation guide](https://developer.android.com/studio/install) for your operating system.
3. Launch Android Studio and complete the Setup Wizard.
   - Select the **Standard** installation option.
   - Allow Android Studio to download the Android SDK, emulator and build tools.
   - Wait for the installation to complete.

### Part B: Configure the SDK and Emulator

1. From the Android Studio welcome screen, select **More Actions → SDK Manager**.
2. Under the **SDK Platforms** tab, select **Android 16 (API 36)**.
3. Under the **SDK Tools** tab, ensure the following are installed:
   - Android SDK Build-Tools
   - Android Emulator
   - Android SDK Platform-Tools
4. Click **Apply** and wait for the downloads to complete.
5. For Windows users, ensure virtualisation is enabled:
   - Open **Task Manager → Performance → CPU**.
   - Check that **Virtualization** is enabled.
   - If disabled, enable it through the BIOS.
   - Mac users can skip this step.
6. Create an Android Virtual Device (AVD):
   - Select **More Actions → Virtual Device Manager → +**.
   - Select **Pixel 8** as the device.
   - Select an **Android 16 (API 36)** system image.
   - Use `arm64` for Apple Silicon Macs or `x86_64` for Intel/AMD computers.
   - Complete the setup and start the emulator.
7. Ensure the emulator displays the Android home screen before proceeding.

For more information, refer to the [Android Virtual Device guide](https://developer.android.com/studio/run/managing-avds).

### Part C: Open, Build and Run the Project

1. Clone this Git repository or download and extract the project as a ZIP file.
2. Launch Android Studio and select **File → Open**.
3. Select the root project folder containing the Gradle configuration files. Do not open an individual source file.
4. Wait for Gradle sync to complete without errors. The first sync may take several minutes as the required dependencies are downloaded.
5. Select the configured **Pixel 8 (API 36)** emulator from the device dropdown.
6. Click **Run (▶)** to build and launch the Study App.
7. Ensure the application launches successfully.

### Part D: Run on a Physical Android Device

1. Enable Developer Options on the Android device:
   - Open **Settings → About phone**.
   - Tap **Build number** seven times.
   - For Samsung devices, navigate to **Settings → About phone → Software information → Build number**.
2. Enable **USB debugging** under **Settings → Developer options**.
3. Connect the Android device to the computer using a USB data cable.
4. Accept the **Allow USB debugging?** prompt on the device and select **Always allow from this computer**.
5. Select the connected Android device from the device dropdown in Android Studio.
6. Click **Run (▶)** to build, install and launch the application.
7. The application remains installed on the device after the USB cable is disconnected.

### Part E: Generate and Install the APK

#### Generate the Debug APK

1. In Android Studio, navigate to:
   **Build → Generate App Bundles or APKs → Generate APKs**
2. Wait for the build to complete and click **Locate**.
3. The generated debug APK can be found at:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```

#### Install the APK Using ADB (Windows)

1. Connect the Android device to the computer with USB debugging enabled.
2. Open PowerShell in the folder containing `app-debug.apk`.
3. Verify that the device is connected:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
   ```
4. Ensure the connected device is listed with the status `device`. If the status is `unauthorized`, accept the USB debugging prompt on the phone.
5. Install the APK:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app-debug.apk
   ```
   The `-r` flag replaces an existing installation if the application signatures match.
6. Open the Study App from the device's app drawer.

#### Alternative APK Installation

1. Transfer `app-debug.apk` to the Android device using Google Drive, a messaging application or USB file transfer.
2. Open the APK file on the device.
3. Allow **Install unknown apps** when prompted.
4. Complete the installation and launch the Study App.

## Who did what

### Kaiser
* **UI Screens:** Login Page, To-Do Page, Calendar Page, Music Page, and Settings Page.
* **Data Layer & Networking:** Integrated MockAPIDog for data retrieval. Implemented Loading, Success and Error UI states, asynchronous network requests, connection timeouts and retry mechanisms.
* **State & Validation:** Implemented state preservation across screen navigation and device rotation using ViewModels, StateFlow, rememberSaveable and state holders. Handled empty lists, missing data, network failures, input validation and Android back navigation.
* **Animations:** Implemented swiping animations across music, calendar and growing dialog animation with music

### Sze Yee
* **Screens:** Home Page, Groups Page, Flashcards Page, Rankings Page, and Statistics Page.
* **Data Layer & Networking:** Integrated MockAPIDog for data retrieval. Implemented Loading, Success and Error UI states, asynchronous network requests, connection timeouts and retry mechanisms.
* **State & Edge Cases:** Implemented state preservation across screen navigation and device rotation using ViewModels, StateFlow, rememberSaveable and state holders. Handled empty lists, missing data, network failures, input validation and Android back navigation.
* **Animations:** Implemented flashcard swipe and rotation animations, animated memorisation progress indicators, swipe to remove group member animation, ranking progress bar animations, and animated transitions between study screen pages.

### Both (Kaiser & Sze Yee)
* App integration, merging feature branches and error state testing.

---

## GenAI Acknowledgement

### ChatGPT — OpenAI
* **What it was used for:** Generating mock data and explaining advanced Kotlin coroutine concepts.
* **How it was used:** Used to generate sample data for the APIs, debugging and to understand concepts not covered in class such as `currentCoroutineContext().ensureActive()`, which prevents a cancelled network request from publishing its result.


### Claude — Anthropic
* **What it was used for:** Debugging and learning UI components.
* **How it was used:** Used to help identify and fix bugs in the codebase, and to learn how to implement Jetpack Compose features like `DatePicker`.

---

## MockAPI Endpoints:

### Kasier
- get events: https://1kc618.mockapi.dog/events/list/
- get users: https://1kc618.mockapi.dog/users/
- post events: https://1kc618.mockapi.dog/events/create/
- post accounts: https://1kc618.mockapi.dog/accounts/

### Sze Yee
- get groups: https://3bj90x.mockapi.dog/api/groups
- post groups: https://3bj90x.mockapi.dog/api/groups 
- get rankings: https://3bj90x.mockapi.dog/api/rankings
- get statistics: https://3bj90x.mockapi.dog/api/statistics
- get subjects: https://3bj90x.mockapi.dog/api/subjects 

## Broken / Unused Branches
The following branches were used during development and testing (but are now obsolete/broken):
- szeyee-groupspage
- szeyee
- integration-2