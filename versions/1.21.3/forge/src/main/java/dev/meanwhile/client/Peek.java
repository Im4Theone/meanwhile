package dev.meanwhile.client;

import java.lang.reflect.Method;
import java.lang.reflect.Field;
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
		try {
			return (ContainerData) DATA.get(menu);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static final Field DATA = field();

	private static Field field() {
		try {
			Field field = AbstractFurnaceMenu.class.getDeclaredField("data");
			field.setAccessible(true);
			return field;
		} catch (NoSuchFieldException e) {
			throw new IllegalStateException(e);
		}
	}

	/** The field of view with sprinting, potions and spyglasses taken into account. */
	static double fov(GameRenderer renderer, Camera camera, float delta) {
		try {
			return ((Number) FOV.invoke(renderer, camera, delta, true)).doubleValue();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static final Method FOV = method();

	private static Method method() {
		try {
			Method method = GameRenderer.class.getDeclaredMethod("getFov", Camera.class, float.class, boolean.class);
			method.setAccessible(true);
			return method;
		} catch (NoSuchMethodException e) {
			throw new IllegalStateException(e);
		}
	}
}
