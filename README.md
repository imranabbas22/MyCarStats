# My Car Stats

A high-performance Android application for real-time CAN bus analysis and vehicle telemetry.

## Features
- **Real-time Gauges**: RPM, Speed, Temp, and Voltage monitoring.
- **CAN Decoding**: Automatic and manual mapping of unknown CAN IDs.
- **Offline AI Assistant**: Local LLM inference for analyzing CAN traffic without an internet connection.
- **Hugging Face Integration**: Download required LLMs (Gemma 4 E2B/E4B IT) directly to your device.

## Getting Started
1. Connect to your vehicle's ESP32 CAN Bridge via Wi-Fi.
2. Go to the **Dashboard**.
3. Scroll to the bottom to the **Offline AI Assistant** section.
4. Select your preferred model and tap **Download**.
5. Once the system is "READY", tap **Analyze CAN Traffic** to decode complex signals.

## Technologies
- Kotlin & Jetpack Compose
- MediaPipe GenAI (LiteRT)
- OkHttp & DownloadManager
- Material 3 Design
