package dev.meanwhile.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** What both of the mod's screens share: a title, a way back, and tooltips that end up on top of everything. */
abstract class BaseScreen extends Screen {
	static final int HEADER = 33;
	static final int FOOTER = 33;
	private final Screen parent;
	private List<Component> tooltip = Collections.emptyList();

	BaseScreen(Component title, Screen parent) {
		super(title);
		this.parent = parent;
	}

	/** Things to draw below the buttons. */
	void paintBelow(Draw draw, int mouseX, int mouseY, float delta) {
	}

	/** Things to draw above the buttons. */
	void paint(Draw draw, int mouseX, int mouseY) {
	}

	void showTooltip(List<Component> lines) {
		this.tooltip = lines;
	}

	private void paintAbove(Draw draw, int mouseX, int mouseY) {
		draw.centered(this.title, this.width / 2, 12, Names.WHITE);
		this.paint(draw, mouseX, mouseY);
		if (!this.tooltip.isEmpty()) {
			draw.tooltip(this, this.tooltip, mouseX, mouseY);
		}
	}

	@Override
	public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
		this.tooltip = Collections.emptyList();
		this.renderBackground(pose);
		this.paintBelow(new Draw(pose), mouseX, mouseY, delta);
		super.render(pose, mouseX, mouseY, delta);
		this.paintAbove(new Draw(pose), mouseX, mouseY);
	}

	<T extends AbstractWidget> T put(T widget) {
		return this.addRenderableWidget(widget);
	}

	static Button button(int x, int y, int width, int height, Component text, Button.OnPress press) {
		return new Button(x, y, width, height, text, press);
	}

	static void move(AbstractWidget widget, int x, int y) {
		widget.x = x;
		widget.y = y;
	}

	void rebuild() {
		this.init(this.minecraft, this.width, this.height);
	}

	@Override
	public void onClose() {
		Game.open(this.parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false; // timers would freeze in front of the player otherwise
	}
}
