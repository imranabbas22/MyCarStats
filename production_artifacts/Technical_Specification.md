# Technical Specification - UI/UX Premium Overhaul

## 1. Goal
Transform the "My Car Stats" app from a functional tool into a premium, high-end automotive interface with advanced aesthetics, responsive interactions, and curated theme options.

## 2. Technical Stack
- **Framework**: Jetpack Compose (Material 3).
- **Theme Engine**: Custom `ThemeManager` to switch between "Stealth" and "Cyber" modes.
- **Design Patterns**: Glassmorphism, Neon Glows, and Micro-animations.

## 3. Architecture Proposed

### Theme Management
- **Themes**:
    - **Stealth Performance**: Matte Black background, Amber/Racing Red accents, high contrast.
    - **Cyber Ocean**: Deep Midnight Blue background, Teal/Cyan accents, subtle glows.
- **Dynamic Switching**: User can toggle theme from the UI.

### Component Overhaul
- **Cards**: Replace solid backgrounds with `Surface` components using subtle gradients and `1.dp` translucent borders.
- **Gauges**: Add subtle shadows and gradients to create depth.
- **Typography**: Refactor `Type.kt` to use distinct weights for telemetry data (Heavy for values, Light for labels).

## 4. Proposed Changes

### UI & Theme Layer
- **Color.kt**: Define new color palettes for "Stealth" and "Cyber" themes.
- **Theme.kt**: Update `MyCarStatsTheme` to support multiple `ColorScheme` objects.
- **DashboardScreen.kt**: 
    - Implement a "Glassy" header.
    - Add horizontal scrolling for "Body Status" if overflowed.
    - Refactor AI Assistant card for a more integrated feel.
- **TelemetryScreen.kt**:
    - Convert the simple list into a structured grid of data cards.
    - Use icons for common metrics (RPM, Speed, Fuel).
- **DiagnosticScreen.kt**:
    - Improve the "ByteBox" with subtle depth and glowing trend arrows.
    - Clean up the global log footer to feel less like a "footer" and more like a "command center".

### UX Improvements
- **Tab Transitions**: Add subtle horizontal slide animations between screens.
- **Interactions**: Add haptic feedback (where available) and scale animations on button presses.

## 5. Implementation Plan
1.  **Theme Foundation**: Define the new color system and typography in `ui.theme`.
2.  **Shared Components**: Create a library of premium components (GlassCard, GlowText, PerformanceButton).
3.  **Screen Refactor**: Apply the new styles to Dashboard, Telemetry, and Diagnostic screens one by one.
4.  **Transitions & Polish**: Implement screen-level animations and edge-to-edge layout optimizations.

## 6. Questions & Clarifications
1.  Do you have a preference for the default theme (Stealth vs. Cyber)?
2.  Should we include a "High Contrast" mode for bright daylight use (Race/Track mode)?
3.  Would you like an "Animation Intensity" setting for users who prefer a snappier, less-animated feel?

✅ Approve this spec to proceed?
