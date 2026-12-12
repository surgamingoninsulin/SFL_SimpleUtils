package me.gamingoninslin.sf_simpleutils.implementation.recipes

import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.bukkit.Keyed
import org.bukkit.inventory.*

internal data class RecipeIngredient(val examples: List<ItemStack>, val amount: Int, val accepts: (ItemStack) -> Boolean) {
    val label: String get() = examples.joinToString(" / ") { itemName(it) }
}

internal data class TrackedRecipe(
    val id: String,
    val output: ItemStack,
    val machine: String,
    val source: String,
    val grid: List<RecipeIngredient?>
) {
    val ingredients: List<RecipeIngredient> = grid.filterNotNull().fold(mutableListOf()) { grouped, ingredient ->
        val index = grouped.indexOfFirst { existing ->
            existing.examples.size == ingredient.examples.size &&
                existing.examples.zip(ingredient.examples).all { (a, b) -> a.isSimilar(b) }
        }
        if (index < 0) grouped.add(ingredient)
        else grouped[index] = grouped[index].copy(amount = grouped[index].amount + ingredient.amount)
        grouped
    }

    companion object {
        fun slimefun(item: SlimefunItem): TrackedRecipe = TrackedRecipe(
            item.id, item.recipeOutput.clone(), item.recipeType.toItem()?.let(::itemName)
                ?: item.recipeType.key.key.replace('_', ' '), "Slimefun",
            item.recipe.map { stack ->
                stack?.takeUnless { it.type.isAir }?.let {
                    val example = it.clone()
                    RecipeIngredient(listOf(example), example.amount) { candidate -> matchesIngredient(example, candidate) }
                }
            }
        )

        fun vanilla(recipe: Recipe): TrackedRecipe? {
            val key = (recipe as? Keyed)?.key ?: return null
            if (key.namespace != "minecraft") return null
            val choices: List<RecipeChoice?>
            val machine: String
            when (recipe) {
                is ShapedRecipe -> {
                    choices = (0..8).map { index ->
                        recipe.shape.getOrNull(index / 3)?.getOrNull(index % 3)?.let { recipe.choiceMap[it] }
                    }
                    machine = "Crafting Table"
                }
                is ShapelessRecipe -> { choices = recipe.choiceList; machine = "Crafting Table (shapeless)" }
                is CookingRecipe<*> -> {
                    choices = listOf(recipe.inputChoice)
                    machine = when (recipe) {
                        is BlastingRecipe -> "Blast Furnace"
                        is SmokingRecipe -> "Smoker"
                        is CampfireRecipe -> "Campfire"
                        else -> "Furnace"
                    }
                }
                is StonecuttingRecipe -> { choices = listOf(recipe.inputChoice); machine = "Stonecutter" }
                is SmithingTransformRecipe -> {
                    choices = listOf(recipe.template, recipe.base, recipe.addition); machine = "Smithing Table"
                }
                else -> return null // Dynamic recipes have no single fixed result to track.
            }
            return TrackedRecipe(key.toString(), recipe.result.clone(), machine, "Vanilla", choices.map { choice ->
                when (choice) {
                    is RecipeChoice.MaterialChoice -> RecipeIngredient(choice.choices.map(::ItemStack), 1) {
                        SlimefunItem.getByItem(it) == null && choice.test(it)
                    }
                    is RecipeChoice.ExactChoice -> RecipeIngredient(choice.choices.map { it.clone() }, 1) { choice.test(it) }
                    else -> null
                }
            })
        }
    }
}

internal fun itemName(item: ItemStack): String {
    val display = item.itemMeta?.displayName()
    return display?.let { PlainTextComponentSerializer.plainText().serialize(it) }
        ?: item.type.name.lowercase().split('_').joinToString(" ") { it.replaceFirstChar(Char::uppercaseChar) }
}

internal fun matchesIngredient(expected: ItemStack, actual: ItemStack): Boolean {
    val expectedId = SlimefunItem.getByItem(expected)?.id
    val actualId = SlimefunItem.getByItem(actual)?.id
    return if (expectedId != null) expectedId == actualId
    else actualId == null && expected.type == actual.type && (!expected.hasItemMeta() || expected.isSimilar(actual))
}
