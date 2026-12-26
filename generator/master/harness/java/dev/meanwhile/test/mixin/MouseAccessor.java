//#if FABRIC || NEOFORGE
package dev.meanwhile.test.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MouseHandler.class)
public interface MouseAccessor {
	@Accessor("xpos")
	void test$x(double x);

	@Accessor("ypos")
	void test$y(double y);
}
//#endif
