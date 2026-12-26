package dev.meanwhile.client;

//#if FORGE
import java.lang.reflect.Method;
//#endif
//#if FORGE && MC>=12005
import java.lang.reflect.Field;
//#endif
//#if FABRIC || NEOFORGE
import dev.meanwhile.mixin.AbstractFurnaceMenuAccessor;
//#endif
//#if FABRIC && MC<12109 || NEOFORGE && MC<12109
import dev.meanwhile.mixin.GameRendererInvoker;
//#endif
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
//#if FORGE && MC<11700
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
//#elseif FORGE && MC<12005
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
//#endif

/** Two things the game knows but does not offer. */
final class Peek {
	private Peek() {
	}

	/** Burning and cooking progress of an open furnace. */
	static ContainerData data(AbstractFurnaceMenu menu) {
		//#if FABRIC || NEOFORGE
		return ((AbstractFurnaceMenuAccessor) menu).meanwhile$data();
		//#elseif MC<11700
		return ObfuscationReflectionHelper.getPrivateValue(AbstractFurnaceMenu.class, menu, "field_217064_e");
		//#elseif MC<12005
		return ObfuscationReflectionHelper.getPrivateValue(AbstractFurnaceMenu.class, menu, "f_38956_");
		//#else
		try {
			return (ContainerData) DATA.get(menu);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
		//#endif
	}

	//#if FORGE && MC>=12005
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
	//#endif

	//#if MC<12109
	/** The field of view with sprinting, potions and spyglasses taken into account. */
	static double fov(GameRenderer renderer, Camera camera, float delta) {
		//#if FABRIC || NEOFORGE
		return ((GameRendererInvoker) renderer).meanwhile$getFov(camera, delta, true);
		//#else
		try {
			return ((Number) FOV.invoke(renderer, camera, delta, true)).doubleValue();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
		//#endif
	}
	//#endif

	//#if FORGE && MC<11700
	private static final Method FOV = ObfuscationReflectionHelper.findMethod(GameRenderer.class, "func_215311_a", Camera.class, float.class, boolean.class);
	//#elseif FORGE && MC<12005
	private static final Method FOV = ObfuscationReflectionHelper.findMethod(GameRenderer.class, "m_109141_", Camera.class, float.class, boolean.class);
	//#elseif FORGE && MC<12109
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
	//#endif
}
