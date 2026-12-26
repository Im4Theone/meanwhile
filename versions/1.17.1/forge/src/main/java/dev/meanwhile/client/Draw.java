package dev.meanwhile.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Drawing on the screen. The game has replaced the way to do this several times, so all of it is kept in here. */
final class Draw {
	private static final Font FONT = Minecraft.getInstance().font;
	final PoseStack to;

	Draw(PoseStack to) {
		this.to = to;
	}

	static int width(Component text) {
		return FONT.width(text);
	}

	void fill(int x0, int y0, int x1, int y1, int color) {
		GuiComponent.fill(this.to, x0, y0, x1, y1, color);
	}

	void text(Component text, int x, int y, int color) {
		FONT.drawShadow(this.to, text, x, y, color);
	}

	void centered(Component text, int x, int y, int color) {
		this.text(text, x - width(text) / 2, y, color);
	}

	/** An item with its corner at x, y, drawn the given number of pixels wide. */
	void item(ItemStack stack, int x, int y, int size) {
		float scale = size / 16F;
		PoseStack view = RenderSystem.getModelViewStack();
		view.pushPose();
		view.translate(x, y, 0);
		view.scale(scale, scale, 1);
		RenderSystem.applyModelViewMatrix();
		Minecraft.getInstance().getItemRenderer().renderAndDecorateFakeItem(stack, 0, 0);
		view.popPose();
		RenderSystem.applyModelViewMatrix();
	}

	void button(Button button, int mouseX, int mouseY, float delta) {
		button.render(this.to, mouseX, mouseY, delta);
	}

	void tooltip(Screen screen, List<Component> lines, int x, int y) {
		screen.renderComponentTooltip(this.to, lines, x, y);
	}
}
