package me.gamingoninslin.sf_simpleutils.implementation.recipes

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class IngredientAllocationTest {
    @Test fun repeatedIngredientsDoNotCountTheSameItemsTwice() {
        assertArrayEquals(intArrayOf(3, 1), allocateIngredients(
            intArrayOf(3, 3), intArrayOf(4), arrayOf(booleanArrayOf(true), booleanArrayOf(true))
        ))
    }

    @Test fun alternativesDoNotStarveAnExactIngredient() {
        // First ingredient accepts oak or birch; second requires oak.
        assertArrayEquals(intArrayOf(1, 1), allocateIngredients(
            intArrayOf(1, 1), intArrayOf(1, 1), arrayOf(booleanArrayOf(true, true), booleanArrayOf(true, false))
        ))
    }

    @Test fun unrelatedItemsAndEmptyInventoriesDoNotSatisfyRecipes() {
        assertArrayEquals(intArrayOf(0), allocateIngredients(intArrayOf(2), intArrayOf(64), arrayOf(booleanArrayOf(false))))
        assertArrayEquals(intArrayOf(0), allocateIngredients(intArrayOf(2), intArrayOf(), arrayOf(booleanArrayOf())))
    }
}
