package dev.meanwhile.client;

//#if MC<11904
import com.mojang.blaze3d.systems.RenderSystem;
//#endif
//#if MC<12000
import com.mojang.blaze3d.vertex.PoseStack;
//#endif
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//#if MC>=260000
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#elseif MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiComponent;
//#endif
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Drawing on the screen. The game has replaced the way to do this several times, so all of it is kept in here. */
final class Draw {
	private static final Font FONT = Minecraft.getInstance().font;
	//#if MC>=260000
	final GuiGraphicsExtractor to;

	Draw(GuiGraphicsExtractor to) {
		this.to = to;
	}
	//#elseif MC>=12000
	final GuiGraphics to;

	Draw(GuiGraphics to) {
		this.to = to;
	}
	//#else
	final PoseStack to;

	Draw(PoseStack to) {
		this.to = to;
	}
	//#endif

	static int width(Component text) {
		return FONT.width(text);
	}

	void fill(int x0, int y0, int x1, int y1, int color) {
		//#if MC>=12000
		this.to.fill(x0, y0, x1, y1, color);
		//#else
		GuiComponent.fill(this.to, x0, y0, x1, y1, color);
		//#endif
	}

	void text(Component text, int x, int y, int color) {
		//#if MC>=260000
		this.to.text(FONT, text, x, y, color);
		//#elseif MC>=12000
		this.to.drawString(FONT, text, x, y, color);
		//#else
		FONT.drawShadow(this.to, text, x, y, color);
		//#endif
	}

	void centered(Component text, int x, int y, int color) {
		this.text(text, x - width(text) / 2, y, color);
	}

	/** An item with its corner at x, y, drawn the given number of pixels wide. */
	void item(ItemStack stack, int x, int y, int size) {
		float scale = size / 16F;
		//#if MC>=12106
		this.to.pose().pushMatrix();
		this.to.pose().translate(x, y);
		this.to.pose().scale(scale, scale);
		//#if MC>=260000
		this.to.fakeItem(stack, 0, 0);
		//#else
		this.to.renderFakeItem(stack, 0, 0);
		//#endif
		this.to.pose().popMatrix();
		//#elseif MC>=12000
		this.to.pose().pushPose();
		this.to.pose().translate(x, y, 0);
		this.to.pose().scale(scale, scale, 1);
		this.to.renderFakeItem(stack, 0, 0);
		this.to.pose().popPose();
		//#elseif MC>=11904
		this.to.pushPose();
		this.to.translate(x, y, 0);
		this.to.scale(scale, scale, 1);
		Minecraft.getInstance().getItemRenderer().renderAndDecorateFakeItem(this.to, stack, 0, 0);
		this.to.popPose();
		//#elseif MC>=11700
		PoseStack view = RenderSystem.getModelViewStack();
		view.pushPose();
		view.translate(x, y, 0);
		view.scale(scale, scale, 1);
		RenderSystem.applyModelViewMatrix();
		Minecraft.getInstance().getItemRenderer().renderAndDecorateFakeItem(stack, 0, 0);
		view.popPose();
		RenderSystem.applyModelViewMatrix();
		//#else
		RenderSystem.pushMatrix();
		RenderSystem.translatef(x, y, 0);
		RenderSystem.scalef(scale, scale, 1);
		Minecraft.getInstance().getItemRenderer().renderAndDecorateFakeItem(stack, 0, 0);
		RenderSystem.popMatrix();
		//#endif
	}

	void button(Button button, int mouseX, int mouseY, float delta) {
		//#if MC>=260400
		button.extractRenderState(this.to);
		//#elseif MC>=260000
		button.extractRenderState(this.to, mouseX, mouseY, delta);
		//#else
		button.render(this.to, mouseX, mouseY, delta);
		//#endif
	}

	void tooltip(Screen screen, List<Component> lines, int x, int y) {
		//#if MC>=12106
		this.to.setComponentTooltipForNextFrame(FONT, lines, x, y);
		//#elseif MC>=12000
		this.to.renderComponentTooltip(FONT, lines, x, y);
		//#else
		screen.renderComponentTooltip(this.to, lines, x, y);
		//#endif
	}
}
