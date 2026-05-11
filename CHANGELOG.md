# Changelog

All notable changes to this project will be documented in this file.

## [1.2.6] - 2026-05-05
### Added
- **Temporal CAN Sampling**: AI snapshots are now sampled at 5 FPS (every 200ms), limiting analysis to 25 frames to prevent context bloat and speed up processing.
- **LLM Prompt Optimization**: Streamlined system prompts and reduced chat history window for faster response times.
- **Visual Bit Selector**: Introduced an 8x8 bit grid in the calibration dialog for intuitive signal range selection.
- **Byte Index Boxes**: Replaced sliders with numerical boxes for easier byte-level signal mapping.
- **Signal Deletion**: Added the ability to remove custom signals directly from the Telemetry and Diagnostic edit dialogs.
- **Real-time Calibration Preview**: The displayed signal value now updates instantly as you adjust factor, offset, or bit range.
- **Diagnostic Sorting**: Automatically sort raw CAN frames by ID to provide a stable and organized interrogator view.

### Fixed
- **LLM Token Looping**: Implemented a stream sanitizer to filter out `<eos>`, `<turn|>`, and other internal control tokens that were leaking into the chat UI.
- **Inference Stop Logic**: Added automatic stream termination when the model reaches an end-of-turn marker.
- **GPU Initialization Crash**: Implemented an automatic CPU fallback for the LLM engine to prevent `RET_CHECK` crashes on devices with incompatible OpenCL drivers.
- **Phi-2 Model URL**: Fixed a missing URL for the Phi-2 reasoning model, enabling downloads from the LiteRT-community repository.
- **Decimal Input Regression**: Fixed an issue where decimal points couldn't be typed in the factor and offset fields.
- **Keyboard Type**: Set factor/offset fields to `Decimal` keyboard type.

## [1.2.5] - 2026-05-05
### Fixed
- **LLM Race Conditions**: Implemented thread-safe initialization in `LocalModelManager` using coroutine Mutex to prevent crashes during rapid tab switching.
- **Context Truncation**: Fixed an issue where the AI would "forget" earlier parts of the conversation by increasing the token limit from 512 to 4096.
- **Resource Leaks**: Added proper flow lifecycle management to ensure LLM resources are handled correctly upon flow cancellation.
- **Instruction Following**: Refined the system prompt to enforce strict JSON output for signal discovery.

## [1.2.4] - 2026-05-04
### Added
- **Streaming AI Chat**: Replaced blocking AI responses with real-time streaming, eliminating "infinite loading" hangs.
- **Reasoning-First Discovery**: Updated the local LLM to prioritize logical reasoning over raw data processing, making it significantly faster on mobile.
- **Phi-2 Support**: Added infrastructure for the Phi-2 reasoning model.

## [1.2.3] - 2026-05-04
### Added
- **Universal Telemetry Editing**: All signals (including RPM, Speed, Temp, etc.) are now fully editable from the Telemetry screen.
- **Unified Registry**: Consolidated hardcoded and user-defined signals into a single, modifiable stream.
- **Factory Reset**: Added capability to restore original factory calibrations for core signals.
- **Dynamic UI**: The Telemetry grid now generates its content dynamically from the signal registry.

## [1.2.2] - 2026-05-04
### Added
- **Advanced Diagnostic Decoding**: Manual bit-level range selection (Bit Start/Length) in the calibration interface.
- **Multi-Endianness Support**: Support for both Motorola (Big Endian) and Intel (Little Endian) decoding.
- **Dynamic Telemetry**: Decoded signals from the Diagnostic screen are now automatically added to the Telemetry grid.
- **Signal Management**: Edit and Delete capabilities for custom signals directly within the Telemetry screen.
- **Extended Decoding**: Improved `CanDecoder` to handle non-byte-aligned signals across multiple bytes.

### Fixed
- Fixed compilation errors in `ChatViewModel` and `DashboardViewModel` following the `SignalMapping` refactor.
- Corrected syntax error in `PremiumComponents.kt` for `StatGridItem` interaction handling.
- Restored missing WebSocket listener methods in `VehicleRepositoryImpl`.

## [1.2.1] - 2026-05-04

### Fixed
- **Local LLM Hangs**: Resolved a critical issue where the "AI is thinking..." state would persist indefinitely. This was caused by the synchronous LLM inference blocking on excessively large CAN log snapshots (5s of raw data).
- **Inference Optimization**: Reduced the prompt payload by limiting the CAN snapshot to the last 40 unknown frames, significantly decreasing token count and processing time.
- **Hardware Acceleration Fallback**: Re-enabled GPU acceleration by default with an automatic fallback to CPU if initialization fails. This ensures maximum performance on compatible hardware while maintaining stability.
- **Context Capacity**: Increased the LLM context window from 1024 to 4096 tokens to accommodate conversational history and telemetry data without internal engine overflow.
- **Resource Management**: Added explicit `.close()` calls to `LlmInference` when switching models or re-initializing to prevent memory leaks and native-layer conflicts.

## [1.2.0] - 2026-05-03

### Added
- **Internal Gemma Chat Assistant**: Transformed the static CAN bus analysis dialog into a persistent, context-aware chat interface.
- **Context Injection**: Gemma now automatically reads the latest 5-second CAN data snapshot whenever a message is sent.
- **Action Cards**: The LLM can suggest signal mappings directly in the chat, allowing users to apply them with a single tap.
- **Model Download Authenticator**: Added Hugging Face token support for downloading gated Gemma `.litertlm` models directly from `litert-community`.

### Changed
- Replaced the `START ANALYSIS` popup with a dynamic chat tab on the Diagnostic screen.
- Moved from single-shot LLM inference to a conversational history-backed prompt structure.

### Fixed
- **Model Load Failure**: Fixed an issue where corrupted or invalid HTML error pages (e.g., from an invalid Hugging Face token) were incorrectly saved and treated as valid LLM binaries, causing GPU/CPU initialization to fail silently.
- **Download Integrity**: Added a >100MB file size validation check and forced old corrupted files to delete before enqueuing a new download to prevent Android `DownloadManager` filename appending bugs.
- **LiteRT-LM Initialization**: Upgraded `com.google.mediapipe:tasks-genai` to `0.10.33` to resolve `RET_CHECK` failures and "modelError building tflite model" crashes caused by the older SDK's inability to parse the newer `.litertlm` format. Removed deprecated async listeners and inference tuning parameters (`setTemperature`, `setTopK`) to comply with the updated synchronous API constraints.

### Optimized
- **Hardware Backend Arbitration**: Explicitly forced `LlmInferenceOptions` to use `LlmInference.Backend.CPU`. This bypasses poorly optimized general OpenCL delegates on MediaTek/Mali GPUs (e.g., Dimensity 7300x), transferring the workload entirely to the CPU and high-speed RAM. This dramatically reduces inference latency and "huge lag" during chat.

## [1.1.0] - 2026-05-03

### Added
- **Premium UI/UX Overhaul**: Complete redesign using Glassmorphism, Neon glows, and structured information hierarchy.
- **Multi-Theme Engine**: Toggle between **Cyber Ocean** (Default), **Stealth Mode** (Amber), and **Track Mode** (High-Contrast Daylight).
- **Animated Navigation**: Smooth slide-and-fade transitions when switching between Dashboard, Telemetry, and Diagnostic tabs.
- **Shared Design System**: New `GlassCard` and `StatGridItem` components for a unified, high-end feel.
- **Diagnostic Trend Analysis**: Real-time up/down arrows for unknown CAN bytes to visualize value changes.
### Removed
- **Intrusive Popups**: Abolished the `DiscoveryDialog` to prevent workflow interruptions.

### Changed
- Switched model storage from internal `filesDir` to `getExternalFilesDir(null)` to support large model files.
- Refactored `ModelDownloader` from `OkHttp` to `DownloadManager` for better reliability.

### Fixed
- Navigation state inconsistency in `MainActivity`.
- Unresolved references in `ModelDownloader` progress logic.
