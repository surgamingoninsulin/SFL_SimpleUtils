package me.gamingoninslin.sf_simpleutils.implementation.blocks

import me.gamingoninslin.sf_simpleutils.SimpleUtils
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.ItemStackSnapshot
import me.mrCookieSlime.Slimefun.Objects.SlimefunItem.interfaces.InventoryBlock
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType

/**
 * `MenuBlock` (upstream's shared abstraction over `BlockMenuPreset`/`BlockMenu`) does not exist
 * in Legacy, so this extends `SlimefunItem` directly and implements Legacy's own
 * `InventoryBlock` interface, which is the interface Legacy's own block-menu items
 * (e.g. `TrashCan`) use to get a `BlockMenuPreset` wired up automatically: calling
 * `createPreset(this, consumer)` both creates the preset (keyed by this item's id) and
 * registers it with the framework, which then transparently creates/opens the per-block
 * `BlockMenu` for players. Click handlers are registered once, at the *preset* level (they are
 * copied into every per-block `BlockMenu` instance), so - unlike upstream's per-instance
 * `onNewInstance` - there is no need to track open menus ourselves; the currently open menu for
 * a click is recovered from `player.openInventory.topInventory.holder`.
 *
 * Deviation from upstream: upstream falls back to a no-op vanilla-craft implementation on
 * Minecraft versions before 1.17. Slimefun-Legacy only targets 1.21+, so that branch is dropped
 * entirely; vanilla crafting always goes through `Bukkit.craftItem`.
 */
class Workbench(
    category: ItemGroup,
    itemStack: SlimefunItemStack,
    recipeType: RecipeType,
    recipe: Array<ItemStack?>
) : SlimefunItem(category, itemStack, recipeType, recipe), InventoryBlock, Listener {

    private val displayKey: NamespacedKey = SimpleUtils.createKey("display")
    private val fakeCrafter = FakeEnhancedCrafter()

    init {
        Bukkit.getPluginManager().registerEvents(this, SimpleUtils.instance)

        createPreset(this) { preset ->
            preset.setSize(54)
            preset.drawBackground(BACKGROUND_ITEM, BORDER_SLOTS)

            for (slot in INPUT_SLOTS) {
                preset.addMenuClickHandler(slot) { p, _, _, _ ->
                    refreshOutput(p)
                    true
                }
            }
            preset.addMenuClickHandler(OUTPUT_SLOT) { p, _, _, action ->
                craft(p, action.isShiftClicked)
                false
            }
            preset.addPlayerInventoryClickHandler { p, _, _, action ->
                if (action.isShiftClicked) refreshOutput(p)
                true
            }
        }
    }

    override fun getInputSlots(): IntArray = INPUT_SLOTS
    override fun getOutputSlots(): IntArray = IntArray(0)

    private fun openMenu(p: Player): BlockMenu? = p.openInventory.topInventory.holder as? BlockMenu

    private fun craft(p: Player, max: Boolean) {
        val menu = openMenu(p) ?: return
        val input = arrayOfNulls<ItemStack>(9)
        val amounts = IntArray(9)
        for (i in INPUT_SLOTS.indices) {
            val inItem = menu.getItemInSlot(INPUT_SLOTS[i])
            if (inItem != null) {
                input[i] = inItem
                amounts[i] = inItem.amount
            }
        }

        var output = fakeCrafter.craft(ItemStackSnapshot.wrapArray(input))
        if (output == null) {
            output = craftItem(input, p) ?: return
        } else {
            val sfItem = getByItem(output)
            if (sfItem != null) {
                if (!sfItem.canUse(p, true)) return
            }
        }

        var lowestAmount = 65
        for (amount in amounts) {
            if (amount in 1 until lowestAmount) lowestAmount = amount
        }
        if (lowestAmount == 65) return

        if (max) {
            val total = output.amount * lowestAmount
            val maxStack = output.maxStackSize
            var fullStacks = total / maxStack
            val partialStack = total % maxStack
            val stacks = if (partialStack == 0) {
                arrayOfNulls<ItemStack>(fullStacks)
            } else {
                arrayOfNulls<ItemStack>(fullStacks + 1).also { it[fullStacks] = CustomItemStack(output, partialStack) }
            }
            while (fullStacks-- != 0) {
                stacks[fullStacks] = CustomItemStack(output, maxStack)
            }
            val remaining = p.inventory.addItem(*stacks.filterNotNull().toTypedArray())
            remaining.values.forEach { p.world.dropItemNaturally(p.location, it) }
            refreshOutput(p)
        } else {
            val remaining = p.inventory.addItem(output.clone())
            remaining.values.forEach { p.world.dropItemNaturally(p.location, it) }
            if (lowestAmount == 1) refreshOutput(p)
            lowestAmount = 1
        }

        for (i in 0 until 9) {
            if (amounts[i] != 0) menu.consumeItem(INPUT_SLOTS[i], lowestAmount, true)
        }
    }

    private fun refreshOutput(p: Player) {
        Bukkit.getScheduler().runTask(SimpleUtils.instance, Runnable {
            val menu = openMenu(p) ?: return@Runnable
            val input = arrayOfNulls<ItemStack>(9)
            for (i in INPUT_SLOTS.indices) {
                input[i] = menu.getItemInSlot(INPUT_SLOTS[i])
            }

            var output = fakeCrafter.craft(ItemStackSnapshot.wrapArray(input))
            if (output == null) output = craftItem(input, p)

            if (output == null) {
                menu.replaceExistingItem(OUTPUT_SLOT, NO_OUTPUT)
            } else {
                val clone = output.clone()
                val meta = clone.itemMeta
                meta?.persistentDataContainer?.set(displayKey, PersistentDataType.BYTE, 0)
                clone.itemMeta = meta
                menu.replaceExistingItem(OUTPUT_SLOT, clone)
            }
        })
    }

    @EventHandler
    fun onDrag(e: InventoryDragEvent) {
        val holder = e.inventory.holder
        if (holder is BlockMenu && holder.preset.id == id) {
            refreshOutput(e.whoClicked as Player)
        }
    }

    companion object {
        private val INPUT_SLOTS = intArrayOf(10, 11, 12, 19, 20, 21, 28, 29, 30)
        private const val OUTPUT_SLOT = 24
        private val BORDER_SLOTS: IntArray = (0 until 54)
            .filterNot { it in INPUT_SLOTS.toSet() || it == OUTPUT_SLOT }
            .toIntArray()
        private val BACKGROUND_ITEM = CustomItemStack(Material.BLACK_STAINED_GLASS_PANE, " ")
        private val NO_OUTPUT = CustomItemStack(Material.BARRIER, " ")

        private fun craftItem(input: Array<ItemStack?>, p: Player): ItemStack? {
            val vanillaInput = Array(input.size) { input[it] ?: ItemStack(Material.AIR) }
            val output = Bukkit.craftItem(vanillaInput, p.world, p)
            return if (output.type.isAir) null else output
        }
    }
}
