package me.gamingoninslin.sf_simpleutils.implementation.recipes

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem
import me.mrCookieSlime.CSCoreLibPlugin.general.Inventory.ChestMenu
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabExecutor
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.scoreboard.Criteria
import org.bukkit.scoreboard.DisplaySlot
import org.bukkit.scoreboard.Scoreboard
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class RecipeTracker(private val plugin: JavaPlugin) : Listener, TabExecutor {
    private val tracked = mutableMapOf<UUID, TrackedRecipe>()
    private val snapshots = ConcurrentHashMap<UUID, Map<String, String>>()
    private data class Sidebar(val previous: Scoreboard, val board: Scoreboard)
    private val sidebars = mutableMapOf<UUID, Sidebar>()
    internal val menus = RecipeMenus(plugin, this)

    init {
        Bukkit.getPluginManager().registerEvents(this, plugin)
        plugin.getCommand("sfrecipe")?.also { it.setExecutor(this); it.tabCompleter = this }
        Bukkit.getScheduler().runTaskTimer(plugin, Runnable {
            tracked.toMap().forEach { (id, recipe) -> Bukkit.getPlayer(id)?.let { refresh(it, recipe) } }
        }, 20L, 20L)
    }

    fun openRecipes(player: Player) = menus.open(player)

    internal fun track(player: Player, recipe: TrackedRecipe) {
        if (recipe.ingredients.isEmpty()) {
            player.sendMessage("This recipe has no ingredient list to track.")
            return
        }
        tracked[player.uniqueId] = recipe
        if (plugin.config.getBoolean("recipe-tracker.sidebar", false) && !sidebars.containsKey(player.uniqueId)) {
            val manager = Bukkit.getScoreboardManager()
            // Do not replace another plugin's sidebar or custom teams/scoreboard.
            if (player.scoreboard === manager.mainScoreboard && player.scoreboard.getObjective(DisplaySlot.SIDEBAR) == null) {
                val board = manager.newScoreboard
                val objective = board.registerNewObjective("sf_recipe", Criteria.DUMMY, Component.text("Recipe Tracker"))
                objective.displaySlot = DisplaySlot.SIDEBAR
                sidebars[player.uniqueId] = Sidebar(player.scoreboard, board)
                player.scoreboard = board
            } else {
                player.sendMessage("Your scoreboard is managed elsewhere. Use %simpleutils_recipe_name% and the recipe placeholders there.")
            }
        }
        refresh(player, recipe)
        player.sendMessage("Tracking ${itemName(recipe.output)}. Use /sfrecipe stop to clear it.")
    }

    private fun refresh(player: Player, recipe: TrackedRecipe) {
        val items = (player.inventory.storageContents.toList() + player.inventory.itemInOffHand)
            .filterNotNull().filterNot { it.type.isAir }
        val ingredients = recipe.ingredients
        val owned = allocateIngredients(
            ingredients.map { it.amount }.toIntArray(), items.map { it.amount }.toIntArray(),
            ingredients.map { ingredient -> items.map { ingredient.accepts(it) }.toBooleanArray() }.toTypedArray()
        )
        val values = mutableMapOf(
            "active" to "true", "id" to recipe.id, "name" to itemName(recipe.output),
            "machine" to recipe.machine, "source" to recipe.source, "output_amount" to recipe.output.amount.toString(),
            "ingredient_count" to ingredients.size.toString(),
            "ready" to ingredients.indices.all { owned[it] >= ingredients[it].amount }.toString()
        )
        ingredients.forEachIndexed { index, ingredient ->
            val key = "ingredient_${index + 1}"
            values[key] = "${ingredient.label}: ${owned[index]}/${ingredient.amount}"
            values["${key}_name"] = ingredient.label
            values["${key}_required"] = ingredient.amount.toString()
            values["${key}_owned"] = owned[index].toString()
            values["${key}_missing"] = (ingredient.amount - owned[index]).coerceAtLeast(0).toString()
        }
        snapshots[player.uniqueId] = values.toMap()
        val sidebar = sidebars[player.uniqueId] ?: return
        if (player.scoreboard !== sidebar.board) return
        val lines = mutableListOf(itemName(recipe.output), "Machine: ${recipe.machine}", "Ingredients:")
        ingredients.take(9).forEachIndexed { index, _ -> lines += values.getValue("ingredient_${index + 1}") }
        if (ingredients.size > 9) lines += "+${ingredients.size - 9} more (see recipe)"
        lines += if (values["ready"] == "true") "Ingredients ready" else "Collect missing ingredients"
        val objective = sidebar.board.getObjective("sf_recipe") ?: return
        for (index in 0 until 15) {
            val entry = ChatColor.values()[index].toString()
            if (index < lines.size) {
                val team = sidebar.board.getTeam("line$index") ?: sidebar.board.registerNewTeam("line$index").also { it.addEntry(entry) }
                team.prefix(Component.text(lines[index].take(80)))
                objective.getScore(entry).score = 15 - index
            } else sidebar.board.resetScores(entry)
        }
    }

    /** Only reads immutable snapshots; PlaceholderAPI callers may be asynchronous. */
    fun placeholder(playerId: UUID?, parameter: String): String? {
        val key = parameter.removePrefix("recipe_")
        if (!parameter.startsWith("recipe_")) return null
        val known = key in setOf("active", "id", "name", "machine", "source", "output_amount", "ingredient_count", "ready") ||
            key.matches(Regex("ingredient_[1-9][0-9]*(_(name|required|owned|missing))?"))
        if (!known) return null
        return playerId?.let { snapshots[it]?.get(key) }
            ?: if (key == "active" || key == "ready") "false" else ""
    }

    fun stop(player: Player) {
        tracked.remove(player.uniqueId)
        snapshots.remove(player.uniqueId)
        sidebars.remove(player.uniqueId)?.let { if (player.scoreboard === it.board) player.scoreboard = it.previous }
    }

    fun shutdown() {
        Bukkit.getOnlinePlayers().forEach(::stop)
        tracked.clear()
        snapshots.clear()
        sidebars.clear()
    }

    @EventHandler fun onQuit(event: PlayerQuitEvent) = stop(event.player)

    @EventHandler(priority = EventPriority.MONITOR)
    fun onGuideRecipeClick(event: InventoryClickEvent) {
        if (event.click != ClickType.SHIFT_RIGHT || event.rawSlot != 16) return
        val player = event.whoClicked as? Player ?: return
        val menu = event.view.topInventory.holder as? ChestMenu ?: return
        if (menu is BlockMenu) return
        val item = SlimefunItem.getByItem(event.currentItem) ?: return
        if (item.isDisabledIn(player.world) || !item.canUse(player, false)) return
        // Legacy's guide recipe layout. Validate machine and all nine inputs,
        // rather than treating any chest GUI containing a Slimefun item as a guide.
        val machine = event.view.topInventory.getItem(10) ?: return
        val expectedMachine = item.recipeType.toItem() ?: return
        if (!sameGuideItem(expectedMachine, machine)) return
        val slots = intArrayOf(3, 4, 5, 12, 13, 14, 21, 22, 23)
        if (item.recipe.size > slots.size) return
        for (index in slots.indices) {
            val expected = item.recipe.getOrNull(index)
            val actual = event.view.topInventory.getItem(slots[index])
            if (expected == null || expected.type.isAir) {
                if (actual != null && !actual.type.isAir) return
            } else if (actual == null || !sameGuideItem(expected, actual)) return
        }
        val recipe = TrackedRecipe.slimefun(item)
        Bukkit.getScheduler().runTask(plugin, Runnable { if (player.isOnline) track(player, recipe) })
    }

    private fun sameGuideItem(expected: org.bukkit.inventory.ItemStack, actual: org.bukkit.inventory.ItemStack): Boolean {
        // Guide icons add localized lore and hints; those are not recipe identity.
        val expectedId = SlimefunItem.getByItem(expected)?.id
        val actualId = SlimefunItem.getByItem(actual)?.id
        return expected.type == actual.type && expectedId == actualId
    }

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        val player = sender as? Player ?: run { sender.sendMessage("Players only."); return true }
        when (args.firstOrNull()?.lowercase()) {
            null -> menus.open(player)
            "stop" -> { stop(player); player.sendMessage("Recipe tracking cleared.") }
            "track" -> {
                val item = args.getOrNull(1)?.let { SlimefunItem.getById(it.uppercase()) }
                if (item == null || item.isDisabledIn(player.world) || !item.canUse(player, false)) {
                    player.sendMessage("Use /sfrecipe track <available Slimefun item ID>.")
                } else track(player, TrackedRecipe.slimefun(item))
            }
            else -> return false
        }
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> =
        if (args.size == 1) listOf("stop", "track").filter { it.startsWith(args[0], true) } else emptyList()
}
