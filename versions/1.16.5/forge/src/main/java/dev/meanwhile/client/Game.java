package dev.meanwhile.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.audio.SimpleSound;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;

/** Everyday questions to the game whose wording changed between versions. */
public final class Game {
	private Game() {
	}

	static String id(Item item) {
		return Registry.ITEM.getKey(item).toString();
	}

	static String id(Block block) {
		return Registry.BLOCK.getKey(block).toString();
	}

	static String id(World level) {
		return level.dimension().location().toString();
	}

	public static Item item(String id) {
		ResourceLocation key = ResourceLocation.tryParse(id);
		return key == null ? Items.AIR : Registry.ITEM.get(key);
	}

	static Block block(String id) {
		ResourceLocation key = ResourceLocation.tryParse(id);
		return key == null ? Blocks.AIR : Registry.BLOCK.get(key);
	}

	static boolean hasBlockEntity(BlockState state) {
		return state.getBlock().isEntityBlock();
	}

	/** A number that changes when the item, its amount or its data does. */
	static int hash(ItemStack stack) {
		return (System.identityHashCode(stack.getItem()) * 31 + (stack.getTag() == null ? 0 : stack.getTag().hashCode())) * 31 + stack.getCount();
	}

	static SimpleSound chime(float pitch, float volume) {
		return SimpleSound.forUI(SoundEvents.NOTE_BLOCK_CHIME, pitch, volume);
	}

	/** The short line above the hotbar. */
	static void message(ITextComponent text) {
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
