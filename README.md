# Murder Sudoku: Clue Files

Offline-first, 100% ad-free Android murder-mystery logic deduction puzzle game built in **Kotlin + Jetpack Compose** with a custom **Vintage Casefile** design system and **RevenueCat** one-time in-app purchases.

- **Package:** `com.solosoft.cluefiles`
- **Privacy Policy:** `https://alik472.github.io/clue-files-murder-sudoku/privacy.html`
- **Languages:** English (`en`), Spanish (`es`), German (`de`), French (`fr`)
- **Content:** 125 mathematically verified unique-solution cases across 5 themed packs (25 free in Ashford Manor + 4 premium packs) plus a deterministic Daily Mystery with streak tracking and spoiler-free sharing.
- **Monetization (RevenueCat one-time IAPs, zero ads, no subscriptions):**
  - `cluefiles_all_access` (\$7.99) → entitlement `all_access` (all 5 packs / 125 cases)
  - `cluefiles_pack_express` (\$2.99) → entitlement `pack_express`
  - `cluefiles_pack_harbor` (\$2.99) → entitlement `pack_harbor`
  - `cluefiles_pack_masquerade` (\$2.99) → entitlement `pack_masquerade`
  - `cluefiles_pack_lodge` (\$2.99) → entitlement `pack_lodge`
  - `cluefiles_hints_25` (\$1.99) → consumable (+25 hints)

## Build & Test

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew bundleRelease
```
