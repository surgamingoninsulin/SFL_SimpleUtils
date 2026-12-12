package me.gamingoninslin.sf_simpleutils.implementation.recipes

import io.github.thebusybiscuit.slimefun4.core.guide.SlimefunGuide
import io.github.thebusybiscuit.slimefun4.core.guide.SlimefunGuideMode
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack
import me.mrCookieSlime.CSCoreLibPlugin.general.Inventory.ChestMenu
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin

internal class RecipeMenus(private val plugin: JavaPlugin, private val tracker: RecipeTracker) {
    fun open(player: Player) {
        val menu = menu("Simple Workbench Recipes", 27)
        menu.addItem(11, CustomItemStack(Material.ENCHANTED_BOOK, "&aSlimefun Guide",
            "&7Browse Slimefun recipes.", "&7Shift-right-click a recipe's output to track it.")) { p, _, _, _ ->
            later(p) { SlimefunGuide.openGuide(p, SlimefunGuideMode.SURVIVAL_MODE) }; false
        }
        menu.addItem(15, CustomItemStack(Material.BOOK, "&aVanilla Recipes", "&7Browse recipes and track ingredients.")) { p, _, _, _ ->
            later(p) {
                val recipes = Bukkit.recipeIterator().asSequence().mapNotNull(TrackedRecipe::vanilla)
                    .sortedWith(compareBy({ itemName(it.output) }, { it.id })).toList()
                openVanilla(p, recipes, 0)
            }; false
        }
        menu.addItem(22, CustomItemStack(Material.BARRIER, "&cStop tracking")) { p, _, _, _ -> tracker.stop(p); false }
        menu.open(player)
    }

    private fun openVanilla(player: Player, recipes: List<TrackedRecipe>, page: Int) {
        val menu = menu("Vanilla Recipes - ${page + 1}", 54)
        recipes.drop(page * 45).take(45).forEachIndexed { index, recipe ->
            menu.addItem(index, CustomItemStack(recipe.output, "&f${itemName(recipe.output)}",
                "&7${recipe.machine}", "&8${recipe.id}", "&eClick to view ingredients")) { p, _, _, _ ->
                later(p) { detail(p, recipe) { openVanilla(p, recipes, page) } }; false
            }
        }
        if (page > 0) menu.addItem(45, CustomItemStack(Material.ARROW, "&aPrevious")) { p, _, _, _ ->
            later(p) { openVanilla(p, recipes, page - 1) }; false
        }
        menu.addItem(49, CustomItemStack(Material.BOOK, "&aRecipe books")) { p, _, _, _ -> later(p) { open(p) }; false }
        if ((page + 1) * 45 < recipes.size) menu.addItem(53, CustomItemStack(Material.ARROW, "&aNext")) { p, _, _, _ ->
            later(p) { openVanilla(p, recipes, page + 1) }; false
        }
        menu.open(player)
    }

    private fun detail(player: Player, recipe: TrackedRecipe, back: () -> Unit) {
        val menu = menu("Recipe: ${itemName(recipe.output).take(40)}", 54)
        val slots = intArrayOf(10, 11, 12, 19, 20, 21, 28, 29, 30)
        recipe.grid.take(9).forEachIndexed { index, ingredient ->
            if (ingredient != null) menu.addItem(slots[index], CustomItemStack(ingredient.examples.first(),
                "&f${ingredient.label}", "&7Required: ${ingredient.amount}", "&7Accepts: ${ingredient.label}"))
        }
        menu.addItem(24, recipe.output.clone())
        menu.addItem(33, CustomItemStack(Material.CRAFTING_TABLE, "&e${recipe.machine}",
            "&7Output: ${recipe.output.amount}", "&7Use the indicated workstation to craft."))
        menu.addItem(45, CustomItemStack(Material.ARROW, "&aBack")) { p, _, _, _ -> later(p, back); false }
        menu.addItem(49, CustomItemStack(Material.COMPASS, "&aTrack this recipe")) { p, _, _, _ ->
            later(p) { tracker.track(p, recipe); p.closeInventory() }; false
        }
        menu.open(player)
    }

    private fun menu(title: String, size: Int): ChestMenu {
        val menu = ChestMenu(title).setSize(size).setPlayerInventoryClickable(false).setEmptySlotsClickable(false)
        for (slot in 0 until size) menu.addItem(slot, CustomItemStack(Material.BLACK_STAINED_GLASS_PANE, " ")) { _, _, _, _ -> false }
        return menu
    }

    private fun later(player: Player, action: () -> Unit) {
        Bukkit.getScheduler().runTask(plugin, Runnable { if (player.isOnline) action() })
    }
}
