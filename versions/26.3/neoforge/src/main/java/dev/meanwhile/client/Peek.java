package dev.meanwhile.client;

import dev.meanwhile.mixin.AbstractFurnaceMenuAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;

/** Two things the game knows but does not offer. */
final class Peek {
	private Peek() {
	}

	/** Burning and cooking progress of an open furnace. */
	static ContainerData data(AbstractFurnaceMenu menu) {
		return ((AbstractFurnaceMenuAccessor) menu).meanwhile$data();
	}



}
