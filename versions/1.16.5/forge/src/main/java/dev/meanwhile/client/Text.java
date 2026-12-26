package dev.meanwhile.client;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.Color;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;

/** Making text, which older versions of the game do in another way. */
final class Text {
	private Text() {
	}

	static IFormattableTextComponent of(String key, Object... args) {
		return new TranslationTextComponent(key, args);
	}

	static IFormattableTextComponent plain(String text) {
		return new StringTextComponent(text);
	}

	static IFormattableTextComponent colored(ITextComponent text, int color) {
		return text.copy().withStyle(style -> style.withColor(Color.fromRgb(color & 0xFFFFFF)));
	}
}
