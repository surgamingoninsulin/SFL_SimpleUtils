package me.gamingoninslin.sf_simpleutils.implementation.listeners

import io.papermc.paper.datacomponent.DataComponentTypes
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.inventory.ClickType
import org.bukkit.event.inventory.InventoryAction
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCreativeEvent
import org.bukkit.event.inventory.InventoryDragEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.block.Action
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID

class PlayerHeadWearListener(private val plugin: JavaPlugin) : Listener {

    private val pendingUpdates: MutableSet<UUID> = mutableSetOf()

    @EventHandler
    fun onJoin(event: PlayerJoinEvent) {
        prepareInventory(event.player)
    }

    @EventHandler
    fun onSlotChange(event: PlayerInventorySlotChangeEvent) {
        if (event.newItemStack.isPlayerHead()) prepareInventory(event.player)
    }

    fun prepareInventory(player: Player) {
        if (!pendingUpdates.add(player.uniqueId)) return
        // Run after the current inventory transaction. Creative clients send
        // separate slot updates, so editing other slots mid-event can be lost.
        Bukkit.getScheduler().runTask(plugin, Runnable {
            pendingUpdates.remove(player.uniqueId)
            if (!player.isOnline) return@Runnable
            var changed = false
            for (slot in 0 until player.inventory.size) {
                val item = player.inventory.getItem(slot) ?: continue
                if (item.removeHeadEquipment()) {
                    player.inventory.setItem(slot, item)
                    changed = true
                }
            }
            val cursor = player.itemOnCursor
            if (cursor.removeHeadEquipment()) {
                player.setItemOnCursor(cursor)
                changed = true
            }
            if (changed) player.updateInventory()
        })
    }

    private fun ItemStack.removeHeadEquipment(): Boolean {
        if (!isPlayerHead() || !hasData(DataComponentTypes.EQUIPPABLE)) return false
        // Unset also removes the material's default, telling the creative
        // client not to shift-click this stack into equipment slots.
        unsetData(DataComponentTypes.EQUIPPABLE)
        return true
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    fun onPlayerInteract(event: PlayerInteractEvent) {
        if (event.action == Action.RIGHT_CLICK_AIR && event.item.isPlayerHead()) {
            event.setUseItemInHand(Event.Result.DENY)
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onInventoryClick(event: InventoryClickEvent) {
        val player = event.whoClicked as? Player ?: return

        if (event is InventoryCreativeEvent) {
            if (event.slotType == InventoryType.SlotType.ARMOR && event.cursor.isPlayerHead()) {
                event.isCancelled = true
                player.updateInventory()
            } else {
                // Creative's cursor is the proposed slot contents, not a
                // survival click cursor. Preserve placement in storage/offhand.
                val incoming = event.cursor.clone()
                if (incoming.removeHeadEquipment()) event.setCursor(incoming)
            }
            prepareInventory(player)
            return
        }

        if (event.currentItem.isPlayerHead() || event.cursor.isPlayerHead()) {
            prepareInventory(player)
        }

        // Only the personal inventory's shift-click can auto-equip. Container
        // transfers retain their normal behavior, including Slimefun menus.
        if (event.action == InventoryAction.MOVE_TO_OTHER_INVENTORY &&
            event.currentItem.isPlayerHead() && event.clickedInventory == player.inventory &&
            event.view.type in setOf(InventoryType.CRAFTING, InventoryType.CREATIVE)
        ) {
            event.isCancelled = true
            moveHeadToStorage(event, player)
            player.updateInventory()
            return
        }

        if (event.slotType != InventoryType.SlotType.ARMOR) return

        val incoming = when {
            event.click == ClickType.SWAP_OFFHAND -> player.inventory.itemInOffHand
            event.click == ClickType.NUMBER_KEY -> event.hotbarButtonItem()
            event.action in setOf(
                InventoryAction.PLACE_ALL, InventoryAction.PLACE_ONE,
                InventoryAction.PLACE_SOME, InventoryAction.SWAP_WITH_CURSOR
            ) -> event.cursor
            else -> null
        }

        // Inspect the incoming item so an already worn head can still be removed.
        if (incoming.isPlayerHead()) {
            event.isCancelled = true
            player.updateInventory()
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    fun onInventoryDrag(event: InventoryDragEvent) {
        if (event.whoClicked !is Player || !event.oldCursor.isPlayerHead()) return

        val draggedIntoArmorSlot = event.rawSlots.any { rawSlot -> event.view.getSlotType(rawSlot) == InventoryType.SlotType.ARMOR }

        if (draggedIntoArmorSlot) {
            event.isCancelled = true
            (event.whoClicked as Player).updateInventory()
        }
    }

    private fun moveHeadToStorage(event: InventoryClickEvent, player: Player) {
        val source = event.currentItem?.clone() ?: return
        val inventory = player.inventory
        // PlayerInventory slots 0..35 are storage; 36..39 are armor and 40 is
        // offhand. Never automatically route a head into equipment slots.
        val destinations = when (event.slot) {
            in 0..8 -> (9..35).toList()
            in 9..35 -> (0..8).toList()
            else -> (9..35).toList() + (0..8).toList()
        }
        var remaining = source.amount

        // Keep deliberately split stacks separate. Search the opposite section
        // left-to-right/top-to-bottom and leave the source alone when it is full.
        for (slot in destinations) {
            val existing = inventory.getItem(slot)
            if (existing != null && !existing.type.isAir) continue
            val moved = minOf(remaining, source.maxStackSize, inventory.maxStackSize)
            inventory.setItem(slot, source.clone().also { it.amount = moved })
            remaining -= moved
            if (remaining == 0) break
        }
        event.currentItem = if (remaining == 0) null else source.also { it.amount = remaining }
    }

    private fun InventoryClickEvent.hotbarButtonItem(): ItemStack? {
        val button = hotbarButton
        if (button < 0) return null
        return whoClicked.inventory.getItem(button)
    }

    private fun ItemStack?.isPlayerHead(): Boolean = this?.type == Material.PLAYER_HEAD
}
