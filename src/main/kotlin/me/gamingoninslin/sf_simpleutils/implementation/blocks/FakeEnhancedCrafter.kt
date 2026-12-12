package me.gamingoninslin.sf_simpleutils.implementation.blocks

import me.gamingoninslin.sf_simpleutils.SimpleUtils
import io.github.thebusybiscuit.slimefun4.implementation.SlimefunItems
import io.github.thebusybiscuit.slimefun4.implementation.items.multiblocks.EnhancedCraftingTable
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.ItemStackSnapshot
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.inventory.ItemStack

/**
 * Reads the real Enhanced Crafting Table's registered recipes so the Simple Workbench can
 * also craft Slimefun (not just vanilla) recipes.
 *
 * Deviation from upstream: upstream's `FakeEnhancedCrafter` itself extends
 * `EnhancedCraftingTable` (constructed with the Workbench's own item, but never registered) -
 * seemingly only to reuse the (package-visible in upstream) recipe list. In Legacy,
 * `MultiBlockMachine.getRecipes()` is public, so there is no need to construct a second,
 * unregistered `SlimefunItem` sharing the Workbench's id purely to call it; this class is a
 * plain helper that just reads `SlimefunItems.ENHANCED_CRAFTING_TABLE`'s recipes directly.
 *
 * `ItemStackSnapshot.equals()` throws `UnsupportedOperationException` in this Legacy version
 * (it is explicitly documented as not for real use), so recipe matching is done with a small
 * type+meta comparison instead of relying on it.
 */
class FakeEnhancedCrafter {

    private val inputs = mutableListOf<Array<ItemStackSnapshot?>>()
    private val outputs = mutableListOf<ItemStack>()

    init {
        // The real Enhanced Crafting Table may not be registered yet at plugin-enable time,
        // so defer the lookup by a tick, same as upstream.
        Bukkit.getScheduler().runTask(SimpleUtils.instance, Runnable { load() })
    }

    private fun load() {
        val real = SlimefunItems.ENHANCED_CRAFTING_TABLE.getItem(EnhancedCraftingTable::class.java) ?: return
        val recipes = real.recipes
        for (i in recipes.indices) {
            if (i % 2 == 0) {
                @Suppress("UNCHECKED_CAST")
                inputs.add(ItemStackSnapshot.wrapArray(recipes[i]))
            } else {
                outputs.add(recipes[i][0])
            }
        }
    }

    fun craft(input: Array<ItemStackSnapshot?>): ItemStack? {
        outer@ for (i in inputs.indices) {
            val recipe = inputs[i]
            for (j in recipe.indices) {
                if (!isSimilar(input.getOrNull(j), recipe[j])) continue@outer
            }
            return outputs[i]
        }
        return null
    }

    private fun isSimilar(a: ItemStackSnapshot?, b: ItemStackSnapshot?): Boolean {
        val aEmpty = a == null || a.type == Material.AIR
        val bEmpty = b == null || b.type == Material.AIR
        if (aEmpty || bEmpty) return aEmpty == bEmpty
        if (a.type != b.type) return false
        val aMeta = if (a.hasItemMeta()) a.itemMeta else null
        val bMeta = if (b.hasItemMeta()) b.itemMeta else null
        return aMeta == bMeta
    }
}
