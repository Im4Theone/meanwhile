package dev.meanwhile.client;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.widget.AbstractSlider;
import net.minecraft.client.gui.widget.Widget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.gui.DialogTexts;
import net.minecraft.util.text.ITextComponent;

public final class SettingsScreen extends BaseScreen {
	private final Map<Widget, ITextComponent> tips = new LinkedHashMap<>();

	public SettingsScreen(Screen parent) {
		super(Text.of("meanwhile.settings.title"), parent);
	}

	@Override
	protected void init() {
		Config config = MeanwhileClient.config;
		this.tips.clear();
		int left = this.width / 2 - 155;
		int right = this.width / 2 + 5;
		int y = HEADER + 6;
		this.toggle(left, y, "message", () -> config.message, value -> config.message = value);
		this.put(new Volume(right, y, config));
		this.toggle(left, y + 25, "furnaces", () -> config.furnaces, value -> config.furnaces = value);
		this.toggle(right, y + 25, "brewing", () -> config.brewing, value -> config.brewing = value);
		this.toggle(left, y + 50, "crops", () -> config.crops, value -> config.crops = value);
		this.toggle(right, y + 50, "waypoints", () -> config.waypoints, value -> config.waypoints = value);
		this.put(button(this.width / 2 - 100, this.height - FOOTER + 6, 200, 20, DialogTexts.GUI_DONE, b -> this.onClose()));
	}

	private void toggle(int x, int y, String name, Supplier<Boolean> get, Consumer<Boolean> set) {
		ITextComponent label = Text.of("meanwhile.settings." + name);
		Widget button = this.put(button(x, y, 150, 20, DialogTexts.optionStatus(label, get.get()), b -> {
			set.accept(!get.get());
			b.setMessage(DialogTexts.optionStatus(label, get.get()));
		}));
		ITextComponent tip = Text.of("meanwhile.settings." + name + ".tip");
		this.tips.put(button, tip);
	}

	@Override
	void paint(Draw draw, int mouseX, int mouseY) {
		for (Map.Entry<Widget, ITextComponent> tip : this.tips.entrySet()) {
			if (tip.getKey().isMouseOver(mouseX, mouseY)) {
				this.renderTooltip(draw.to, this.font.split(tip.getValue(), 170), mouseX, mouseY);
			}
		}
	}

	@Override
	public void removed() {
		MeanwhileClient.config.save();
		super.removed();
	}

	private static final class Volume extends AbstractSlider {
		private final Config config;

		Volume(int x, int y, Config config) {
			super(x, y, 150, 20, label(config.volume), config.volume / 100.0);
			this.config = config;
		}

		private static ITextComponent label(int volume) {
			return volume == 0 ? Text.of("meanwhile.settings.volume.off") : Text.of("meanwhile.settings.volume", volume);
		}

		private int number() {
			return (int) Math.round(this.value * 100);
		}

		@Override
		protected void updateMessage() {
			this.setMessage(label(this.number()));
		}

		@Override
		protected void applyValue() {
			this.config.volume = this.number();
		}

		@Override
		public void playDownSound(SoundHandler sounds) {
			if (this.number() > 0) {
				sounds.play(Game.chime(1.2F, this.number() / 100F));
			}
		}
	}
}
