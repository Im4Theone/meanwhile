package dev.meanwhile.client;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public final class SettingsScreen extends OptionsSubScreen {
	public SettingsScreen(Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.translatable("meanwhile.settings.title"));
	}

	@Override
	protected void addOptions() {
		Config config = MeanwhileClient.config;
		this.list.addSmall(
			toggle("message", config.message, value -> config.message = value),
			new Slider(0, 100, config.volume, value -> value == 0 ? Component.translatable("meanwhile.settings.volume.off")
				: Component.translatable("meanwhile.settings.volume", value), value -> config.volume = value));
		this.list.addSmall(
			toggle("furnaces", config.furnaces, value -> config.furnaces = value),
			toggle("brewing", config.brewing, value -> config.brewing = value));
		this.list.addSmall(
			toggle("crops", config.crops, value -> config.crops = value),
			toggle("waypoints", config.waypoints, value -> config.waypoints = value));
	}

	private static AbstractWidget toggle(String name, boolean value, Consumer<Boolean> set) {
		return CycleButton.onOffBuilder(value).withTooltip(v -> Tooltip.create(Component.translatable("meanwhile.settings." + name + ".tip")))
			.create(Component.translatable("meanwhile.settings." + name), (button, next) -> set.accept(next));
	}

	@Override
	public void removed() {
		MeanwhileClient.config.save();
		super.removed();
	}

	private static final class Slider extends AbstractSliderButton {
		private final int min;
		private final int max;
		private final IntFunction<Component> label;
		private final IntConsumer set;

		Slider(int min, int max, int value, IntFunction<Component> label, IntConsumer set) {
			super(0, 0, 150, 20, label.apply(value), (double) (value - min) / (max - min));
			this.min = min;
			this.max = max;
			this.label = label;
			this.set = set;
		}

		private int number() {
			return this.min + (int) Math.round(this.value * (this.max - this.min));
		}

		@Override
		protected void updateMessage() {
			this.setMessage(this.label.apply(this.number()));
		}

		@Override
		protected void applyValue() {
			this.set.accept(this.number());
		}

		@Override
		public void playDownSound(SoundManager sounds) {
			if (this.number() > 0) {
				sounds.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2F, this.number() / 100F));
			}
		}
	}
}
