package dev.meanwhile.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.item.ItemStack;

/** How long one piece of fuel burns, in ticks. */
final class Fuel {

	private Fuel() {
	}

	static int burnTime(ItemStack fuel, AbstractFurnaceMenu menu, int litTotal) {
		boolean fast = menu instanceof BlastFurnaceMenu || menu instanceof SmokerMenu;
		int ticks = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.fuelValues().burnDuration(fuel);
		return fast ? ticks / 2 : ticks;
	}

}
