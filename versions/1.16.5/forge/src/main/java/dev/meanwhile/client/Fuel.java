package dev.meanwhile.client;

import net.minecraft.inventory.container.AbstractFurnaceContainer;
import net.minecraft.inventory.container.BlastFurnaceContainer;
import net.minecraft.inventory.container.SmokerContainer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipeType;
import net.minecraftforge.common.ForgeHooks;

/** How long one piece of fuel burns, in ticks. */
final class Fuel {

	private Fuel() {
	}

	static int burnTime(ItemStack fuel, AbstractFurnaceContainer menu, int litTotal) {
		boolean fast = menu instanceof BlastFurnaceContainer || menu instanceof SmokerContainer;
		int ticks = fuel.isEmpty() ? 0 : ForgeHooks.getBurnTime(fuel, type(menu));
		return fast ? ticks / 2 : ticks;
	}

	private static IRecipeType<?> type(AbstractFurnaceContainer menu) {
		return menu instanceof BlastFurnaceContainer ? IRecipeType.BLASTING : menu instanceof SmokerContainer ? IRecipeType.SMOKING : IRecipeType.SMELTING;
	}
}
