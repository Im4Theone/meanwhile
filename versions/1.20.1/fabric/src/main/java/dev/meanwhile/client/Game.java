package dev.meanwhile.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Everyday questions to the game whose wording changed between versions. */
public final class Game {
	private Game() {
	}

	static String id(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}

	static String id(Block block) {
		return BuiltInRegistries.BLOCK.getKey(block).toString();
	}

	static String id(Level level) {
		return level.dimension().location().toString();
	}

	public static Item item(String id) {
		ResourceLocation key = ResourceLocation.tryParse(id);
		return key == null ? Items.AIR : BuiltInRegistries.ITEM.get(key);
	}

	static Block block(String id) {
		ResourceLocation key = ResourceLocation.tryParse(id);
		return key == null ? Blocks.AIR : BuiltInRegistries.BLOCK.get(key);
	}

	static boolean hasBlockEntity(BlockState state) {
		return state.hasBlockEntity();
	}

	/** A number that changes when the item, its amount or its data does. */
	static int hash(ItemStack stack) {
		return (System.identityHashCode(stack.getItem()) * 31 + (stack.getTag() == null ? 0 : stack.getTag().hashCode())) * 31 + stack.getCount();
	}

	static SimpleSoundInstance chime(float pitch, float volume) {
		return SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), pitch, volume);
	}

	/** The short line above the hotbar. */
	static void message(Component text) {
		Minecraft.getInstance().gui.setOverlayMessage(text, false);
	}

	public static void open(Screen screen) {
		Minecraft.getInstance().setScreen(screen);
	}

	public static Screen screen() {
		return Minecraft.getInstance().screen;
	}

	static boolean hudHidden() {
		return Minecraft.getInstance().options.hideGui;
	}
}
