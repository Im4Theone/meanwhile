package dev.meanwhile.client;

import java.lang.reflect.Method;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.inventory.container.AbstractFurnaceContainer;
import net.minecraft.util.IIntArray;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

/** Two things the game knows but does not offer. */
final class Peek {
	private Peek() {
	}

	/** Burning and cooking progress of an open furnace. */
	static IIntArray data(AbstractFurnaceContainer menu) {
		return ObfuscationReflectionHelper.getPrivateValue(AbstractFurnaceContainer.class, menu, "field_217064_e");
	}


	/** The field of view with sprinting, potions and spyglasses taken into account. */
	static double fov(GameRenderer renderer, ActiveRenderInfo camera, float delta) {
		try {
			return ((Number) FOV.invoke(renderer, camera, delta, true)).doubleValue();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static final Method FOV = ObfuscationReflectionHelper.findMethod(GameRenderer.class, "func_215311_a", ActiveRenderInfo.class, float.class, boolean.class);
}
