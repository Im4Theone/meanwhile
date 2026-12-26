package dev.meanwhile.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.matrix.MatrixStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.ItemStack;

/** Drawing on the screen. The game has replaced the way to do this several times, so all of it is kept in here. */
final class Draw {
	private static final FontRenderer FONT = Minecraft.getInstance().font;
	final MatrixStack to;

	Draw(MatrixStack to) {
		this.to = to;
	}

	static int width(ITextComponent text) {
		return FONT.width(text);
	}

	void fill(int x0, int y0, int x1, int y1, int color) {
		AbstractGui.fill(this.to, x0, y0, x1, y1, color);
	}

	void text(ITextComponent text, int x, int y, int color) {
		FONT.drawShadow(this.to, text, x, y, color);
	}

	void centered(ITextComponent text, int x, int y, int color) {
		this.text(text, x - width(text) / 2, y, color);
	}

	/** An item with its corner at x, y, drawn the given number of pixels wide. */
	void item(ItemStack stack, int x, int y, int size) {
		float scale = size / 16F;
		RenderSystem.pushMatrix();
		RenderSystem.translatef(x, y, 0);
		RenderSystem.scalef(scale, scale, 1);
		Minecraft.getInstance().getItemRenderer().renderAndDecorateFakeItem(stack, 0, 0);
		RenderSystem.popMatrix();
	}

	void button(Button button, int mouseX, int mouseY, float delta) {
		button.render(this.to, mouseX, mouseY, delta);
	}

	void tooltip(Screen screen, List<ITextComponent> lines, int x, int y) {
		screen.renderComponentTooltip(this.to, lines, x, y);
	}
}
