package me.gamingoninslin.sf_simpleutils

import me.gamingoninslin.sf_simpleutils.implementation.Items
import me.gamingoninslin.sf_simpleutils.implementation.listeners.PlayerHeadWearListener
import me.gamingoninslin.sf_simpleutils.implementation.recipes.RecipeTracker
import me.gamingoninslin.sf_simpleutils.implementation.recipes.RecipePlaceholders
import io.github.thebusybiscuit.slimefun4.api.SlimefunAddon
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.plugin.java.JavaPlugin

/**
 * Kotlin/Slimefun-Legacy port of SimpleUtils.
 *
 * Upstream extends infinitylib's `AbstractAddon`, which does not exist on Legacy;
 * this class instead follows this repo's own scaffold pattern (a small [SlimefunAddon]
 * delegate, since Kotlin refuses to implement SlimefunAddon directly on a JavaPlugin
 * subclass due to getName()/getLogger() being final on JavaPlugin).
 */
class SimpleUtils : JavaPlugin() {

    val addon: SlimefunAddon = object : SlimefunAddon {
        override fun getJavaPlugin(): JavaPlugin = this@SimpleUtils

        override fun getBugTrackerURL(): String = "https://github.com/GamingOnInsulin/SF_SimpleUtils/issues"
    }

    // Legacy exposes no public "current Slimefun tick" counter, so Elevator's throttle
    // is driven by a counter we own, incremented every tick by our own repeating task.
    private var tickCount: Long = 0L
    lateinit var recipeTracker: RecipeTracker
        private set
    private var unregisterPlaceholders: (() -> Unit)? = null

    override fun onEnable() {
        instance = this
        saveDefaultConfig()

        recipeTracker = RecipeTracker(this)
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            val expansion = RecipePlaceholders(this, recipeTracker)
            if (expansion.register()) {
                unregisterPlaceholders = { expansion.unregister() }
                logger.info("Recipe placeholders registered with PlaceholderAPI.")
            } else logger.warning("Could not register the simpleutils PlaceholderAPI expansion.")
        }
        Items.setup(this)
        val headWearListener = PlayerHeadWearListener(this)
        Bukkit.getPluginManager().registerEvents(headWearListener, this)
        Bukkit.getOnlinePlayers().forEach(headWearListener::prepareInventory)

        Bukkit.getScheduler().runTaskTimer(this, Runnable { tickCount++ }, 1L, 1L)

        logger.info("SF_SimpleUtils enabled (Slimefun Legacy).")
    }

    override fun onDisable() {
        unregisterPlaceholders?.invoke()
        if (::recipeTracker.isInitialized) recipeTracker.shutdown()
        logger.info("SF_SimpleUtils disabled.")
    }

    companion object {
        lateinit var instance: SimpleUtils
            private set

        fun createKey(name: String): NamespacedKey = NamespacedKey(instance, name)

        fun config(): FileConfiguration = instance.config

        fun slimefunTickCount(): Long = instance.tickCount
    }
}
