package me.gamingoninslin.sf_simpleutils.implementation

import me.gamingoninslin.sf_simpleutils.SimpleUtils
import me.gamingoninslin.sf_simpleutils.implementation.blocks.Elevator
import me.gamingoninslin.sf_simpleutils.implementation.blocks.Sieve
import me.gamingoninslin.sf_simpleutils.implementation.blocks.Workbench
import me.gamingoninslin.sf_simpleutils.implementation.tools.Wrench
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType
import io.github.thebusybiscuit.slimefun4.implementation.SlimefunItems
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack
import org.bukkit.Material
import org.bukkit.block.BlockFace
import org.bukkit.inventory.ItemStack

object Items {

    val WRENCH: SlimefunItemStack = SlimefunItemStack(
        "SIMPLE_WRENCH", Material.IRON_HOE, "&6Simple Wrench",
        "&eRight-Click to quickly dismantle cargo, capacitors, and machines"
    )
    val SIEVE: SlimefunItemStack = SlimefunItemStack(
        "SIMPLE_SIEVE", Material.COMPOSTER, "&6Simple Sieve",
        "&7Sifts gravel into dusts and materials"
    )
    val ELEVATOR: SlimefunItemStack = SlimefunItemStack(
        "SIMPLE_ELEVATOR", Material.QUARTZ_BLOCK, "&fSimple Elevator",
        "&7Crouch to go down, Jump to go up"
    )
    val WORKBENCH: SlimefunItemStack = SlimefunItemStack(
        "SIMPLE_WORKBENCH", Material.CRAFTING_TABLE, "&6Simple Workbench",
        "&7Can craft both vanilla and slimefun recipes"
    )

    fun setup(plugin: SimpleUtils) {
        val category = ItemGroup(
            SimpleUtils.createKey("main"),
            CustomItemStack(Material.COMPOSTER, "&6Simple Utils"),
            0
        )

        Workbench(
            category, WORKBENCH, RecipeType.ENHANCED_CRAFTING_TABLE,
            arrayOf<ItemStack?>(ItemStack(Material.CRAFTING_TABLE), null, null, null, null, null, null, null, null)
        ).register(plugin.addon)

        Sieve(
            category, SIEVE,
            arrayOf(
                null, null, null,
                null, ItemStack(Material.OAK_TRAPDOOR), null,
                null, ItemStack(Material.COMPOSTER), null
            ),
            BlockFace.SELF
        ).register(plugin.addon)

        Elevator(
            category, ELEVATOR, RecipeType.ENHANCED_CRAFTING_TABLE,
            arrayOf(
                ItemStack(Material.QUARTZ_BLOCK), ItemStack(Material.QUARTZ_BLOCK), ItemStack(Material.QUARTZ_BLOCK),
                ItemStack(Material.QUARTZ_BLOCK), ItemStack(Material.ENDER_PEARL), ItemStack(Material.QUARTZ_BLOCK),
                ItemStack(Material.QUARTZ_BLOCK), ItemStack(Material.QUARTZ_BLOCK), ItemStack(Material.QUARTZ_BLOCK)
            )
        ).register(plugin.addon)

        Wrench(
            category, WRENCH, RecipeType.ENHANCED_CRAFTING_TABLE,
            arrayOf(
                SlimefunItems.ALUMINUM_INGOT, null, SlimefunItems.ALUMINUM_INGOT,
                null, SlimefunItems.SILVER_INGOT, null,
                null, SlimefunItems.ALUMINUM_INGOT, null
            )
        ).register(plugin.addon)
    }
}
