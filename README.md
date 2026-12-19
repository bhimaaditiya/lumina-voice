# LUMINA Voice

Native Android foundation for on-device, real-time voice conversion.

## Current milestone
This first milestone establishes the Android app shell, microphone permission flow, a safe audio-input diagnostic, and a GitHub Actions debug-APK build. It does **not** yet include an RVC inference engine, a trained voice model, or system-wide virtual-microphone routing.

## Initial device target
Samsung Galaxy A32 4G (Helio G80, Android 13, ARM64). CPU performance and end-to-end latency must be measured on-device before promising real-time conversion.

## Roadmap
1. Native Android app and build pipeline.
2. Microphone capture and latency/input diagnostics.
3. Integrate a legally compatible, optimized RVC/ONNX engine and user-imported model.
4. Shizuku-based routing for compatible apps, tested app by app.
5. Evaluate cellular-call routing separately; Android/OEM restrictions mean this is not guaranteed.

## Privacy
The starter app does not upload microphone audio. Network audio streaming must require explicit user-facing opt-in.

## Build
Open with Android Studio, or use GitHub Actions to build a debug APK.
