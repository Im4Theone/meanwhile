package dev.meanwhile.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRenderer.class)
public interface GameRendererInvoker {
	/** The field of view with sprinting, potions and spyglasses taken into account. */
	@Invoker("getFov")
	double meanwhile$getFov(Camera camera, float delta, boolean changing);
}
