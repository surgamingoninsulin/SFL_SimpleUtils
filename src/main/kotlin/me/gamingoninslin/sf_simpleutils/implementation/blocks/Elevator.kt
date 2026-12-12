package me.gamingoninslin.sf_simpleutils.implementation.blocks

import me.gamingoninslin.sf_simpleutils.SimpleUtils
import com.google.common.collect.BiMap
import com.google.common.collect.HashBiMap
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler
import io.github.thebusybiscuit.slimefun4.utils.tags.SlimefunTag
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker
import me.mrCookieSlime.Slimefun.api.BlockStorage
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.Sound
import org.bukkit.block.Block
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.player.PlayerEvent
import org.bukkit.event.player.PlayerMoveEvent
import org.bukkit.event.player.PlayerToggleSneakEvent
import org.bukkit.inventory.ItemStack

class Elevator(
    category: ItemGroup,
    item: SlimefunItemStack,
    recipeType: RecipeType,
    recipe: Array<ItemStack?>
) : SlimefunItem(category, item, recipeType, recipe), Listener {

    private val locations: BiMap<Location, Location> = HashBiMap.create()

    init {
        Bukkit.getPluginManager().registerEvents(this, SimpleUtils.instance)

        addItemHandler(object : BlockBreakHandler(false, false) {
            override fun onPlayerBreak(e: BlockBreakEvent, item: ItemStack, drops: MutableList<ItemStack>) {
                val l = e.block.location
                locations.remove(l)
                locations.inverse().remove(l)
            }
        })

        addItemHandler(object : BlockTicker() {
            override fun isSynchronized(): Boolean = true

            override fun tick(block: Block, slimefunItem: SlimefunItem, config: Config) {
                if (SimpleUtils.slimefunTickCount() % 16 == 0L && block.y > block.world.minHeight) {
                    val type = block.getRelative(0, -1, 0).type
                    if (type.isOccluding && !SlimefunTag.UNBREAKABLE_MATERIALS.isTagged(type)) {
                        block.type = type
                    } else {
                        block.type = getItem().type
                    }
                }
            }
        })
    }

    @EventHandler
    private fun onJump(e: PlayerMoveEvent) {
        val to = e.to
        if (to.y > e.from.y && e.from.y - e.from.blockY < 0.05) {
            val check = elevatorUnder(e.from)
            if (BlockStorage.check(check, id)) {
                teleport(e, locations[check] ?: findElevatorAbove(check, id)?.also { cacheElevatorPair(check, it) })
            }
        }
    }

    @EventHandler
    private fun onCrouch(e: PlayerToggleSneakEvent) {
        if (e.isSneaking) {
            val check = elevatorUnder(e.player.location)
            if (BlockStorage.check(check, id)) {
                teleport(e, locations.inverse()[check] ?: findElevatorBelow(check, id)?.also { cacheElevatorPair(it, check) })
            }
        }
    }

    private fun cacheElevatorPair(lower: Location, upper: Location) {
        locations.forcePut(lower.clone(), upper.clone())
    }

    companion object {
        private fun elevatorUnder(l: Location): Location = l.subtract(0.0, 1.0, 0.0).block.location

        private fun findElevatorAbove(start: Location, id: String): Location? {
            val check = start.clone().add(0.0, 2.0, 0.0)
            val max = check.world.maxHeight
            while (check.add(0.0, 1.0, 0.0).y < max) {
                if (BlockStorage.check(check, id)) return check
            }
            return null
        }

        private fun findElevatorBelow(start: Location, id: String): Location? {
            val check = start.clone().subtract(0.0, 2.0, 0.0)
            val min = check.world.minHeight
            while (check.subtract(0.0, 1.0, 0.0).y >= min) {
                if (BlockStorage.check(check, id)) return check
            }
            return null
        }

        private fun teleport(e: PlayerEvent, to: Location?) {
            if (to != null) {
                val target = to.clone().add(.5, 1.0, .5)
                target.pitch = e.player.location.pitch
                target.yaw = e.player.location.yaw
                e.player.teleport(target)
                e.player.playSound(target, Sound.BLOCK_PISTON_CONTRACT, 1.0f, 1.8f)
            }
        }
    }
}
