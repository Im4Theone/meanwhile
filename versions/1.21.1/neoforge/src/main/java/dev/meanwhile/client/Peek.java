package dev.meanwhile.client;

import dev.meanwhile.mixin.AbstractFurnaceMenuAccessor;
import dev.meanwhile.mixin.GameRendererInvoker;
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


	/** The field of view with sprinting, potions and spyglasses taken into account. */
	static double fov(GameRenderer renderer, Camera camera, float delta) {
		return ((GameRendererInvoker) renderer).meanwhile$getFov(camera, delta, true);
	}

}
