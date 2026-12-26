package dev.meanwhile.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Drawing on the screen. The game has replaced the way to do this several times, so all of it is kept in here. */
final class Draw {
	private static final Font FONT = Minecraft.getInstance().font;
	final GuiGraphicsExtractor to;

	Draw(GuiGraphicsExtractor to) {
		this.to = to;
	}

	static int width(Component text) {
		return FONT.width(text);
	}

	void fill(int x0, int y0, int x1, int y1, int color) {
		this.to.fill(x0, y0, x1, y1, color);
	}

	void text(Component text, int x, int y, int color) {
		this.to.text(FONT, text, x, y, color);
	}

	void centered(Component text, int x, int y, int color) {
		this.text(text, x - width(text) / 2, y, color);
	}

	/** An item with its corner at x, y, drawn the given number of pixels wide. */
	void item(ItemStack stack, int x, int y, int size) {
		float scale = size / 16F;
		this.to.pose().pushMatrix();
		this.to.pose().translate(x, y);
		this.to.pose().scale(scale, scale);
		this.to.fakeItem(stack, 0, 0);
		this.to.pose().popMatrix();
	}

	void button(Button button, int mouseX, int mouseY, float delta) {
		button.extractRenderState(this.to, mouseX, mouseY, delta);
	}

	void tooltip(Screen screen, List<Component> lines, int x, int y) {
		this.to.setComponentTooltipForNextFrame(FONT, lines, x, y);
	}
}
