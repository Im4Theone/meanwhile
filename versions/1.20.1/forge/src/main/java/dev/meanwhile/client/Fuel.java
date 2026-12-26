package dev.meanwhile.client;

import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;

/** How long one piece of fuel burns, in ticks. */
final class Fuel {

	private Fuel() {
	}

	static int burnTime(ItemStack fuel, AbstractFurnaceMenu menu, int litTotal) {
		boolean fast = menu instanceof BlastFurnaceMenu || menu instanceof SmokerMenu;
		int ticks = fuel.isEmpty() ? 0 : ForgeHooks.getBurnTime(fuel, type(menu));
		return fast ? ticks / 2 : ticks;
	}

	private static RecipeType<?> type(AbstractFurnaceMenu menu) {
		return menu instanceof BlastFurnaceMenu ? RecipeType.BLASTING : menu instanceof SmokerMenu ? RecipeType.SMOKING : RecipeType.SMELTING;
	}
}
