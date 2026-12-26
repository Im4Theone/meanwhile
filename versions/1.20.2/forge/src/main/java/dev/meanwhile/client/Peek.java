package dev.meanwhile.client;

import java.lang.reflect.Method;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/** Two things the game knows but does not offer. */
final class Peek {
	private Peek() {
	}

	/** Burning and cooking progress of an open furnace. */
	static ContainerData data(AbstractFurnaceMenu menu) {
		return ObfuscationReflectionHelper.getPrivateValue(AbstractFurnaceMenu.class, menu, "f_38956_");
	}


	/** The field of view with sprinting, potions and spyglasses taken into account. */
	static double fov(GameRenderer renderer, Camera camera, float delta) {
		try {
			return ((Number) FOV.invoke(renderer, camera, delta, true)).doubleValue();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static final Method FOV = ObfuscationReflectionHelper.findMethod(GameRenderer.class, "m_109141_", Camera.class, float.class, boolean.class);
}
