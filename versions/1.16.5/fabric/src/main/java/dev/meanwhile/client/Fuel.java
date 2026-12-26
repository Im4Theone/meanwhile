package dev.meanwhile.client;

import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** How long one piece of fuel burns, in ticks. */
final class Fuel {

	private Fuel() {
	}

	static int burnTime(ItemStack fuel, AbstractFurnaceMenu menu, int litTotal) {
		boolean fast = menu instanceof BlastFurnaceMenu || menu instanceof SmokerMenu;
		Integer ticks = fuel.isEmpty() ? null : AbstractFurnaceBlockEntity.getFuel().get(fuel.getItem());
		return ticks == null ? 0 : fast ? ticks / 2 : ticks;
	}

}
