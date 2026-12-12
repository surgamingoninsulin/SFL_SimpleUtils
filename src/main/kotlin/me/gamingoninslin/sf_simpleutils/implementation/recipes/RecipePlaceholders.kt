package me.gamingoninslin.sf_simpleutils.implementation.recipes

import me.clip.placeholderapi.expansion.PlaceholderExpansion
import org.bukkit.OfflinePlayer
import org.bukkit.plugin.java.JavaPlugin

/** Loaded only when PlaceholderAPI is enabled; no hard runtime dependency. */
class RecipePlaceholders(private val plugin: JavaPlugin, private val tracker: RecipeTracker) : PlaceholderExpansion() {
    override fun getIdentifier(): String = "simpleutils"
    override fun getAuthor(): String = "GamingOnInsulin"
    override fun getVersion(): String = plugin.pluginMeta.version
    override fun persist(): Boolean = true
    override fun onRequest(player: OfflinePlayer?, params: String): String? = tracker.placeholder(player?.uniqueId, params)
}
