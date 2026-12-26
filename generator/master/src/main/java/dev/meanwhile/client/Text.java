package dev.meanwhile.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
//#if MC<11900
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
//#endif

/** Making text, which older versions of the game do in another way. */
final class Text {
	private Text() {
	}

	static MutableComponent of(String key, Object... args) {
		//#if MC>=11900
		return Component.translatable(key, args);
		//#else
		return new TranslatableComponent(key, args);
		//#endif
	}

	static MutableComponent plain(String text) {
		//#if MC>=11900
		return Component.literal(text);
		//#else
		return new TextComponent(text);
		//#endif
	}

	static MutableComponent colored(Component text, int color) {
		return text.copy().withStyle(style -> style.withColor(TextColor.fromRgb(color & 0xFFFFFF)));
	}
}
