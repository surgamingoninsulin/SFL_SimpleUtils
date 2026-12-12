package me.gamingoninslin.sf_simpleutils.implementation.tools

import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType
import io.github.thebusybiscuit.slimefun4.core.attributes.EnergyNetComponent
import io.github.thebusybiscuit.slimefun4.core.attributes.NotPlaceable
import io.github.thebusybiscuit.slimefun4.core.handlers.ItemUseHandler
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun
import io.github.thebusybiscuit.slimefun4.implementation.items.SimpleSlimefunItem
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.event.Event
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.inventory.ItemStack
import java.util.UUID

/** 50 ticks (2.5s) worth of cooldown, tracked in wall-clock millis. */
private class CoolDowns(cooldownTicks: Long) {
    private val cooldownMillis = cooldownTicks * 50L
    private val lastUse = HashMap<UUID, Long>()

    fun check(uuid: UUID): Boolean =
        System.currentTimeMillis() - (lastUse[uuid] ?: 0L) >= cooldownMillis

    fun reset(uuid: UUID) {
        lastUse[uuid] = System.currentTimeMillis()
    }
}

class Wrench(
    category: ItemGroup,
    item: SlimefunItemStack,
    type: RecipeType,
    recipe: Array<ItemStack?>
) : SimpleSlimefunItem<ItemUseHandler>(category, item, type, recipe), NotPlaceable {

    private val coolDowns = CoolDowns(50)

    override fun getItemHandler(): ItemUseHandler = ItemUseHandler { e ->
        e.setUseItem(Event.Result.DENY)
        e.setUseBlock(Event.Result.DENY)

        val block = e.clickedBlock.orElse(null)
        val sfItem = e.slimefunBlock.orElse(null)

        if (coolDowns.check(e.player.uniqueId) && block != null && sfItem != null) {
            if (Slimefun.getProtectionManager().hasPermission(e.player, block, Interaction.BREAK_BLOCK) &&
                !sfItem.useVanillaBlockBreaking() &&
                (block.type == Material.PLAYER_HEAD || block.type == Material.PLAYER_WALL_HEAD || sfItem is EnergyNetComponent)
            ) {
                coolDowns.reset(e.player.uniqueId)
                val event = BlockBreakEvent(block, e.player)
                Bukkit.getPluginManager().callEvent(event)
                if (!event.isCancelled) {
                    block.type = Material.AIR
                }
            }
        }
    }
}
