# Implementation Notes

## 2026-09-18

- Continued the Kotlin port of `SimpleUtils` for Slimefun Legacy under `me.gamingoninslin.sf_simpleutils`.
- Set the Gradle project identity to `SF_SimpleUtils`, kept plugin author metadata as `GamingOnInsulin`, and moved Java/Kotlin toolchains to Java 21.
- Ported or verified the main plugin class, item registration, Simple Wrench, Simple Sieve, Simple Elevator, Simple Workbench, and the helper Enhanced Crafting Table recipe matcher.
- The workbench uses Slimefun Legacy's `InventoryBlock`/`BlockMenuPreset` wiring instead of upstream's unavailable `MenuBlock` abstraction.
- The fake enhanced crafter reads recipes from the real Legacy Enhanced Crafting Table instead of subclassing it just to access recipe data.
- Metrics and auto-update behavior from upstream are not registered here to avoid misattributing stats and because the InfinityLib updater is not present in this Legacy port.
- Verification: `gradlew.bat build` passed with `JAVA_HOME` set to the installed Java 21 JDK.

## 2026-09-18 Workbench Follow-Up

- Removed the backpack-upgrade block from `Workbench.kt` so the Simple Workbench can craft Slimefun Enhanced Crafting Table recipes and vanilla recipes through the same custom table behavior.

## 2026-09-18 Elevator Follow-Up

- Fixed repeated elevator use by replacing conflicting cached lower/upper location pairs with `BiMap.forcePut`.
- Cloned cached teleport destinations before offsetting them so repeated teleporting does not mutate the cache.

## 2026-09-18 Player Head Equip Guard

- Added `PlayerHeadWearListener` and registered it from `SimpleUtils` to prevent player heads from being equipped through right-click-in-air auto-equip, armor-slot clicks, shift-clicks, number-key swaps, or inventory drags.
- Right-clicking a block with a player head is still allowed so heads can be placed decoratively.

## 2026-09-18 Head Inventory Movement Correction

- Updated `PlayerHeadWearListener.kt`: personal-inventory shift-clicks now merge/move heads into storage slots 0..35, retaining any remainder when full instead of cancelling every transfer. Armor and offhand are excluded from automatic destinations.
- Normal container transfers, manual offhand placement, and the offhand swap key remain available. Armor-slot checks inspect incoming items, allowing existing heads to be removed while preventing cursor, number-key, offhand-to-armor, creative, and drag insertion.
- Resynchronize the inventory after intercepted clicks/drags; deny right-click-in-air item use even when the interaction arrives pre-cancelled. Decorative placement remains available.
- The old listener contained no item-deletion operation, so the reported disappearance could not be reproduced or attributed conclusively from source alone.
- Verification: `.\gradlew.bat build --offline` passed with the command's `JAVA_HOME` set to the installed Java 21 JDK root; `git diff --check` passed. Gradle reports no test sources, so live inventory behavior has not been verified here.
- Follow-up: verify full/partially full inventory transfers, item counts, armor removal, offhand swaps, creative inventory, and Slimefun menus on the deployed server. Other plugins directly changing equipment can bypass these inventory events.

## 2026-09-18 Creative and Survival Head Storage

- `PlayerHeadWearListener.kt` now removes the Paper `EQUIPPABLE` component from player heads, including the material default. This informs the creative client that shift-click should use storage rather than predict an armor move; cancelling the destination alone can otherwise conflict with separate source-slot updates.
- Normalize existing heads on join/enable and newly received heads after inventory slot changes. Creative slot updates retain their proposed item and only remove the equippable component. Counts, textures, names, and custom tags are retained; ordinary storage placement, decorative placement, manual offhand placement, and offhand swaps remain available.
- `SimpleUtils.kt` supplies the plugin to the listener and prepares inventories of already-online players. Survival shift-click routing remains restricted to storage slots 0..35, preserving leftovers when full.
- Risk/follow-up: this uses Paper's version-specific component API and changes the saved head component. Test creative and survival shift-click, full inventories, Slimefun recipe matching, and offhand swaps on the deployed server. Legacy unmodified heads in containers may not stack with normalized heads until received and normalized. Other plugins can still directly set equipment.
- Verification: `.\gradlew.bat build --offline` passed using Java 21 after correcting the slot-change accessor to `newItemStack`; `git diff --check` passed. No automated test sources or live server verification are available in this workspace.

## 2026-09-18 Survival Split Stack Movement

- Changed `PlayerHeadWearListener.kt` personal-inventory shift-click routing to use empty destination slots only. Hotbar heads move to main storage starting at the top left; main-storage heads move to the first empty hotbar slot. Existing partial stacks are not merged.
- Removed fallback to the source section, which could merge a head back into another hotbar stack instead of moving it into main storage. When the destination section is full, the source stack stays put. Armor/offhand exclusions and creative handling are unchanged.
- Follow-up: verify multiple partial stacks and full destination sections in survival on the server. Minecraft client prediction may still briefly display vanilla merging before server correction; the authoritative destination is now the first empty slot.
- Verification: `.\gradlew.bat build --offline` (Java 21) and `git diff --check` passed. No automated test sources; live survival behavior remains to be checked.

## 2026-09-18 Recipe Book, Tracking, and PlaceholderAPI

- Added the workbench recipe-book button in `Workbench.kt`, with `RecipeMenus.kt` for Slimefun guide access, vanilla recipe browsing/details, and tracking selection. `TrackedRecipe.kt` reads registered recipe data and groups ingredients without modifying recipes or crafting inputs.
- Added `RecipeTracker.kt` for guide-output shift-right-click tracking, `/sfrecipe`, ingredient snapshots, and an optional sidebar that does not replace another plugin's scoreboard. `IngredientAllocation.kt` prevents double-counting shared supplies and handles overlapping alternatives; regression cases are in `IngredientAllocationTest.kt`.
- Added `RecipePlaceholders.kt`, registered conditionally by `SimpleUtils.kt`, and a PlaceholderAPI soft dependency. `build.gradle.kts` pins the optional compile-only PlaceholderAPI API to 2.11.6 and test-only JUnit to 4.13.2. No runtime dependency downloads or new network calls were added to plugin code.
- Added the sidebar setting in `config.yml` and user/setup/verification instructions in `docs/recipe-tracker.md`. The referenced `docs/step-0-bootstrap-and-pins.md` is absent from this checkout; existing toolchain versions and workspace layout were retained.
- User selected SimpleScore 4.3.1: the built-in sidebar defaults to disabled, including when an older config lacks the setting. Added mergeable configuration in `docs/simplescore/conditions.yml` and `docs/simplescore/scoreboards.yml`, with routing instructions in `docs/recipe-tracker.md`. Server configuration is not in this checkout and has not been deployed.
- Risks/follow-up: verify on the deployed Slimefun Legacy guide variant and Paper version, with/without PlaceholderAPI and an existing scoreboard plugin. Custom addon recipe layouts and dynamic vanilla recipes are not inferred; guide tracking validates Legacy's standard layout, with an explicit Slimefun-ID command fallback. Tracking is read-only, per-session, and does not expand the workbench's crafting capabilities.

## 2026-09-18 JustEnoughPaper Workbench Button

- User redirected the workbench book to JustEnoughPaper. `Workbench.kt` now runs `/jep` as the player on the next tick, after closing the workbench. It checks plugin availability and permission without granting privileges.
- Moved the book from slot 49 to slot 42, directly below output slot 24 with background slot 33 as the one-slot gap. Added optional `JustEnoughPaper` load ordering in `build.gradle.kts`; no JEP API dependency or download was added.
- Updated `docs/recipe-tracker.md`. The separate `/sfrecipe` tracker and optional PlaceholderAPI integration remain available. JEP's catalog does not automatically gain Slimefun machine recipes from this command bridge.
- Follow-up: test on the server with JustEnoughPaper installed, without the plugin, and with permission denied; verify existing crafting inputs survive opening the recipe book.
- Verification: `.\gradlew.bat build` and the final `.\gradlew.bat build --offline` passed using Java 21, with all 3 ingredient-allocation tests passing; `git diff --check` passed. Generated `plugin.yml` includes the `/sfrecipe` command and optional PlaceholderAPI/JustEnoughPaper dependencies. Live JEP dialogs, guide clicks, and SimpleScore rendering have not been tested here.

## 2026-09-18 Remove JustEnoughPaper Integration

- Removed the recipe-book item, click handler, and slot constant from `Workbench.kt`; the former book slot uses the normal background again.
- Removed the JustEnoughPaper soft dependency from `build.gradle.kts` and updated current usage instructions in `docs/recipe-tracker.md`. The separate `/sfrecipe` tracker and PlaceholderAPI integration remain available.
- Follow-up: replace the server's SimpleUtils JAR and restart to load the change. No server-installed JustEnoughPaper JAR was accessed or removed; this change removes only SimpleUtils' integration.
- Verification: `.\gradlew.bat build --offline` (Java 21) and `git diff --check` passed. Generated plugin metadata has no JustEnoughPaper dependency, and no JEP references remain in production source/build configuration. Live menu verification remains a server-side follow-up.
