package dev.meanwhile.client;

//#if MC<12000
import com.mojang.blaze3d.vertex.PoseStack;
//#endif
import java.util.Collections;
import java.util.List;
//#if MC>=260000
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#elseif MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#endif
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

	//#if MC>=260400
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		this.tooltip = Collections.emptyList();
		super.extractRenderState(graphics);
		this.paintAbove(new Draw(graphics), graphics.mouseX(), graphics.mouseY());
	}
	//#elseif MC>=260000
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		this.tooltip = Collections.emptyList();
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		this.paintAbove(new Draw(graphics), mouseX, mouseY);
	}
	//#elseif MC>=12002
	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		this.tooltip = Collections.emptyList();
		super.render(graphics, mouseX, mouseY, delta);
		this.paintAbove(new Draw(graphics), mouseX, mouseY);
	}
	//#elseif MC>=12000
	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		this.tooltip = Collections.emptyList();
		this.renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, delta);
		this.paintAbove(new Draw(graphics), mouseX, mouseY);
	}
	//#else
	@Override
	public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
		this.tooltip = Collections.emptyList();
		this.renderBackground(pose);
		this.paintBelow(new Draw(pose), mouseX, mouseY, delta);
		super.render(pose, mouseX, mouseY, delta);
		this.paintAbove(new Draw(pose), mouseX, mouseY);
	}
	//#endif

	<T extends AbstractWidget> T put(T widget) {
		//#if MC>=11700
		return this.addRenderableWidget(widget);
		//#else
		return this.addButton(widget);
		//#endif
	}

	static Button button(int x, int y, int width, int height, Component text, Button.OnPress press) {
		//#if MC>=11903
		return Button.builder(text, press).bounds(x, y, width, height).build();
		//#else
		return new Button(x, y, width, height, text, press);
		//#endif
	}

	static void move(AbstractWidget widget, int x, int y) {
		//#if MC>=11903
		widget.setX(x);
		widget.setY(y);
		//#else
		widget.x = x;
		widget.y = y;
		//#endif
	}

	void rebuild() {
		//#if MC>=11903
		this.rebuildWidgets();
		//#else
		this.init(this.minecraft, this.width, this.height);
		//#endif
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
