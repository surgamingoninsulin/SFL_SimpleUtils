# Recipe book and tracker

Open the tracker menu with `/sfrecipe`. The Simple Workbench has no recipe-book button.

- **Slimefun Guide** opens the survival guide, including its normal research and permission checks. On a recipe page, shift-right-click the output to track that recipe. The integration recognizes Slimefun Legacy's standard nine-slot recipe layout; custom addon guide layouts may require `/sfrecipe track <SLIMEFUN_ITEM_ID>` instead.
- **Vanilla Recipes** opens a paginated list of registered Minecraft recipes. Select a recipe, then **Track this recipe**. Alternatives such as different wood types are shown together. This includes crafting, cooking, stonecutting and fixed smithing transformations; dynamic recipes without a fixed result are omitted.
- `/sfrecipe stop` clears tracking and restores the previous scoreboard if SimpleUtils still owns the current one.

Tracking shows the output, required machine/workstation, and ingredient counts. It updates once per second, counts regular inventory plus offhand, combines repeated ingredients, and allocates each available item only once across alternative requirements. "Ingredients ready" means the ingredients are present, not that the machine, fuel, research, or other crafting conditions have been satisfied. Tracking does not move items, auto-fill recipes, or craft anything. The workbench's existing supported crafting types are unchanged.

The built-in right-side sidebar is disabled by default (`recipe-tracker.sidebar: false`), so an existing scoreboard plugin stays in control and can display the placeholders below. If explicitly enabled, the built-in sidebar only starts when the player is using the main scoreboard with no sidebar. It never replaces another plugin's custom scoreboard. Tracking is per-session and clears when a player disconnects.

## Optional PlaceholderAPI integration

PlaceholderAPI is optional and must be enabled when SimpleUtils starts. No eCloud expansion download is needed: SimpleUtils registers its own expansion and keeps it across `/papi reload`. Without PlaceholderAPI, the recipe book and built-in tracker still work. To use placeholders in another sidebar, that scoreboard plugin must support PlaceholderAPI and refresh its lines.

| Placeholder | Value |
| --- | --- |
| `%simpleutils_recipe_active%` | `true` while tracking |
| `%simpleutils_recipe_id%` | Slimefun ID or Minecraft recipe key |
| `%simpleutils_recipe_name%` | Output item name |
| `%simpleutils_recipe_source%` | `Slimefun` or `Vanilla` |
| `%simpleutils_recipe_machine%` | Required machine/workstation |
| `%simpleutils_recipe_output_amount%` | Output count for one craft |
| `%simpleutils_recipe_ready%` | Whether all ingredient amounts are present |
| `%simpleutils_recipe_ingredient_count%` | Number of ingredient groups |
| `%simpleutils_recipe_ingredient_1%` | First ingredient, formatted `Name: owned/required` |
| `%simpleutils_recipe_ingredient_1_name%` | Ingredient name or alternatives |
| `%simpleutils_recipe_ingredient_1_required%` | Required amount |
| `%simpleutils_recipe_ingredient_1_owned%` | Amount allocated from inventory, capped at required |
| `%simpleutils_recipe_ingredient_1_missing%` | Missing amount |

Replace `1` with any one-based ingredient index. Missing ingredients/absent tracking return empty text; `active` and `ready` return `false` without a tracked recipe. Unsupported placeholder names return null to PlaceholderAPI. Values are cached on the server thread so asynchronous scoreboard requests do not read live inventories.

Example lines for an existing scoreboard plugin (adapt its YAML syntax):

```yaml
- '%simpleutils_recipe_name%'
- 'Machine: %simpleutils_recipe_machine%'
- '%simpleutils_recipe_ingredient_1%'
- '%simpleutils_recipe_ingredient_2%'
- '%simpleutils_recipe_ingredient_3%'
```

## Server verification

Test with and without PlaceholderAPI: open `/sfrecipe`, select a recipe, collect/remove ingredients, stop tracking, and reconnect. Check a repeated-ingredient recipe and one with alternative materials. Check guide tracking with the server's enabled guide layout. If another scoreboard plugin is installed, confirm its sidebar remains in control and configure the placeholders there. Viewing recipes is read-only and must not change inventory counts.

## SimpleScore 4.3.1

Keep `recipe-tracker.sidebar: false`. Merge the supplied `docs/simplescore/conditions.yml` and `docs/simplescore/scoreboards.yml` entries into SimpleScore's corresponding files, preserving your existing entries. In SimpleScore's `config.yml`, insert `sfRecipe` **before** existing scoreboard names in each applicable `worlds` list. For example, an existing `[ 'default' ]` becomes `[ 'sfRecipe', 'default' ]`. SimpleScore selects `sfRecipe` only while tracking; otherwise your normal scoreboard remains the fallback. Do not replace your world patterns or existing fallback list with this example.

Restart after installing the new SimpleUtils JAR and PlaceholderAPI; use `/sb reload` for subsequent SimpleScore configuration changes. After tracking a recipe, `/papi parse me %simpleutils_recipe_name%` should show its name. The integration snippets are prepared here; this workspace does not contain the server's SimpleScore configuration, so they have not been deployed.

Schema references: [SimpleScore 4.3.1 scoreboard definitions](https://github.com/RuiPereiraDev/SimpleScore/blob/v4.3.1/bukkit/src/main/resources/configs/scoreboards.yml), [condition definitions](https://github.com/RuiPereiraDev/SimpleScore/blob/main/bukkit/src/main/resources/configs/conditions.yml), and [world routing](https://github.com/RuiPereiraDev/SimpleScore/blob/main/bukkit/src/main/resources/configs/main.yml).
