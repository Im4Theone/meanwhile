package dev.meanwhile.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

/** Making text, which older versions of the game do in another way. */
final class Text {
	private Text() {
	}

	static MutableComponent of(String key, Object... args) {
		return new TranslatableComponent(key, args);
	}

	static MutableComponent plain(String text) {
		return new TextComponent(text);
	}

	static MutableComponent colored(Component text, int color) {
		return text.copy().withStyle(style -> style.withColor(TextColor.fromRgb(color & 0xFFFFFF)));
	}
}
