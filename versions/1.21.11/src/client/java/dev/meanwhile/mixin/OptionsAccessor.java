package dev.meanwhile.mixin;

import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Options.class)
public interface OptionsAccessor {
	/** The view distance the server last told us about. */
	@Accessor("serverRenderDistance")
	int meanwhile$serverViewDistance();
}
