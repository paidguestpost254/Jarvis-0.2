# Jarvis AI Android
Native Android AI companion starter with OpenAI/Gemini chat, speech input, text-to-speech, four selectable character themes, and an optional floating overlay.

## Build APK
1. Open the repository's **Actions** tab.
2. Select **Build Jarvis APK** and wait for the run to finish.
3. Download the **Jarvis-debug-apk** artifact from the completed run.

A push to `main` also starts the build automatically.

## Configure
Install the APK, open Settings, choose Gemini or OpenAI, and paste your own API key. Keys are currently stored in app-private SharedPreferences on the device. This is a prototype; for public distribution, move AI requests behind a secure backend and do not ship personal API keys in an APK.

Floating companion requires Android's **Display over other apps** permission.

## Prototype limitations
The four character choices currently use themed emoji placeholders rather than finished 3D human character models. The floating overlay is a simple character badge, not yet a full-body animated companion. Full 3D models, hand/leg animation, draggable controls, and persistent background voice features need a separate asset and interaction phase.
