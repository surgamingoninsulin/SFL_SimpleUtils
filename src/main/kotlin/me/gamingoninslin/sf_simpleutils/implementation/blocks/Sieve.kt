package me.gamingoninslin.sf_simpleutils.implementation.blocks

import me.gamingoninslin.sf_simpleutils.SimpleUtils
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack
import io.github.thebusybiscuit.slimefun4.core.multiblocks.MultiBlockMachine
import io.github.thebusybiscuit.slimefun4.implementation.SlimefunItems
import io.github.thebusybiscuit.slimefun4.implementation.items.blocks.OutputChest
import io.github.thebusybiscuit.slimefun4.libraries.dough.collections.RandomizedSet
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.ItemUtils
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.GameMode
import org.bukkit.Material
import org.bukkit.Sound
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

class Sieve(
    category: ItemGroup,
    item: SlimefunItemStack,
    recipe: Array<ItemStack?>,
    face: BlockFace
) : MultiBlockMachine(category, item, recipe, face) {

    private val itemChance = SimpleUtils.config().getDouble("sieve-item-chance", 20.0).toFloat()
    private val weightedRecipes = RandomizedSet<ItemStack>()

    init {
        weightedRecipes.add(ItemStack(Material.AIR), 25 * (100 - itemChance))
        addRecipe(SlimefunItems.ALUMINUM_DUST, 2f)
        addRecipe(SlimefunItems.COPPER_DUST, 3f)
        addRecipe(SlimefunItems.IRON_DUST, 2f)
        addRecipe(SlimefunItems.LEAD_DUST, 1f)
        addRecipe(SlimefunItems.GOLD_DUST, 2f)
        addRecipe(SlimefunItems.ZINC_DUST, 2f)
        addRecipe(SlimefunItems.MAGNESIUM_DUST, 1f)
        addRecipe(SlimefunItems.SILVER_DUST, 1f)
        addRecipe(SlimefunItems.TIN_DUST, 1f)
        addRecipe(ItemStack(Material.CLAY_BALL), 4f)
        addRecipe(ItemStack(Material.FLINT), 3f)
        addRecipe(ItemStack(Material.IRON_NUGGET), 3f)
    }

    // Upstream populates `displayRecipes` (the field MultiBlockMachine actually renders via
    // its own getDisplayRecipes()) but then overrides getDisplayRecipes() to return a separate,
    // always-empty `display` list - an upstream bug. We simply don't override it here, so the
    // inherited MultiBlockMachine.getDisplayRecipes() (backed by the populated `displayRecipes`
    // field) is used, which is the sane behavior.
    private fun addRecipe(item: ItemStack, chance: Float) {
        val finalChance = chance * itemChance
        weightedRecipes.add(item, finalChance)
        displayRecipes.add(ItemStack(Material.GRAVEL))
        displayRecipes.add(CustomItemStack(item) { meta -> meta.lore = listOf("", "&6Chance: $finalChance") })
    }

    override fun onInteract(p: Player, b: Block) {
        val input = p.inventory.itemInMainHand
        if (SlimefunItem.getByItem(input) != null || input.type != Material.GRAVEL) {
            p.sendMessage(ChatColor.RED.toString() + "Invalid Recipe!")
            return
        }

        val item = weightedRecipes.random
        if (p.gameMode != GameMode.CREATIVE) {
            ItemUtils.consumeItem(input, 1, false)
        }
        if (item.type == Material.AIR) return

        p.playSound(b.location, Sound.BLOCK_SAND_BREAK, 1f, 1f)
        val output = item.clone()

        Bukkit.getScheduler().runTaskLater(SimpleUtils.instance, Runnable {
            val outputChest = OutputChest.findOutputChestFor(b.getRelative(BlockFace.DOWN), output)
            if (outputChest.isPresent) {
                outputChest.get().addItem(output)
            } else {
                b.world.dropItemNaturally(b.location.add(0.0, .5, 0.0), output)
            }
            p.playSound(b.location, Sound.ENTITY_ARROW_HIT_PLAYER, 1f, 1f)
        }, 40L)
    }
}
