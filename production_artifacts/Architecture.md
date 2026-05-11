# Architecture - Universal Telemetry Management

## 1. System Overview
The architecture is evolving from a split system (Hardcoded vs. Custom) to a **Unified Signal Registry**. All signals—whether factory-defined or user-discovered—will be treated as mutable `SignalMapping` objects within the `VehicleRepository`.

## 2. Updated Data Flow
```mermaid
graph TD
    subgraph Registry Layer
        FR[Factory Registry]
        UR[User Registry]
        MR[Merged Registry]
    end

    subgraph UI Layer
        TS[Telemetry Screen]
        BS[Universal Calibration BottomSheet]
    end

    CD[Can Decoder] --> MR
    FR --> MR
    UR --> MR
    MR --> TS
    TS --> BS
    BS --> UR
    UR --> CD
```

## 3. Factory Signal Overrides
1.  **Initialization**: `CanDecoder` loads factory defaults.
2.  **Override Check**: `VehicleRepository` loads user-defined mappings. If a user mapping has the same **ID and Name** as a factory mapping, the user mapping takes precedence.
3.  **UI Exposure**: The `TelemetryScreen` no longer uses a static list of items. It iterates through the `Merged Registry` to generate cards.

## 4. Universal Calibration UI
The `CalibrationBottomSheet` remains the single point of entry for editing. 
- **Factory Signals**: When editing a factory signal, the UI pre-loads the original constants. Saving creates an override.
- **Custom Signals**: Direct modification of the user registry.
- **Reset Logic**: A new "Reset to Factory" action will be added to the repository to delete overrides and restore the original decoding logic.

## 5. Persistence Strategy
The `user_signals.json` store will now contain both discovered signals and overrides for factory signals. The repository will handle the merging logic at startup.

🏛️ **Architecture Approved?**
