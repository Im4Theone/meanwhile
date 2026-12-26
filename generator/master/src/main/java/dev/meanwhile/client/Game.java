package dev.meanwhile.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
//#if MC>=11903
import net.minecraft.core.registries.BuiltInRegistries;
//#else
import net.minecraft.core.Registry;
//#endif
import net.minecraft.network.chat.Component;
//#if MC>=12111
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.resources.ResourceLocation;
//#endif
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
		//#if MC>=11903
		return BuiltInRegistries.ITEM.getKey(item).toString();
		//#else
		return Registry.ITEM.getKey(item).toString();
		//#endif
	}

	static String id(Block block) {
		//#if MC>=11903
		return BuiltInRegistries.BLOCK.getKey(block).toString();
		//#else
		return Registry.BLOCK.getKey(block).toString();
		//#endif
	}

	static String id(Level level) {
		//#if MC>=12111
		return level.dimension().identifier().toString();
		//#else
		return level.dimension().location().toString();
		//#endif
	}

	public static Item item(String id) {
		//#if MC>=12111
		Identifier key = Identifier.tryParse(id);
		//#else
		ResourceLocation key = ResourceLocation.tryParse(id);
		//#endif
		//#if MC>=12102
		return key == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(key);
		//#elseif MC>=11903
		return key == null ? Items.AIR : BuiltInRegistries.ITEM.get(key);
		//#else
		return key == null ? Items.AIR : Registry.ITEM.get(key);
		//#endif
	}

	static Block block(String id) {
		//#if MC>=12111
		Identifier key = Identifier.tryParse(id);
		//#else
		ResourceLocation key = ResourceLocation.tryParse(id);
		//#endif
		//#if MC>=12102
		return key == null ? Blocks.AIR : BuiltInRegistries.BLOCK.getValue(key);
		//#elseif MC>=11903
		return key == null ? Blocks.AIR : BuiltInRegistries.BLOCK.get(key);
		//#else
		return key == null ? Blocks.AIR : Registry.BLOCK.get(key);
		//#endif
	}

	static boolean hasBlockEntity(BlockState state) {
		//#if MC>=11700
		return state.hasBlockEntity();
		//#else
		return state.getBlock().isEntityBlock();
		//#endif
	}

	/** A number that changes when the item, its amount or its data does. */
	static int hash(ItemStack stack) {
		//#if MC>=12005
		return ItemStack.hashItemAndComponents(stack) * 31 + stack.getCount();
		//#else
		return (System.identityHashCode(stack.getItem()) * 31 + (stack.getTag() == null ? 0 : stack.getTag().hashCode())) * 31 + stack.getCount();
		//#endif
	}

	static SimpleSoundInstance chime(float pitch, float volume) {
		//#if MC>=260400
		return SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME, pitch, volume);
		//#elseif MC>=11903
		return SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), pitch, volume);
		//#else
		return SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME, pitch, volume);
		//#endif
	}

	/** The short line above the hotbar. */
	static void message(Component text) {
		//#if MC>=260200
		Minecraft.getInstance().gui.hud.setOverlayMessage(text, false);
		//#else
		Minecraft.getInstance().gui.setOverlayMessage(text, false);
		//#endif
	}

	public static void open(Screen screen) {
		//#if MC>=260200
		Minecraft.getInstance().gui.setScreen(screen);
		//#else
		Minecraft.getInstance().setScreen(screen);
		//#endif
	}

	public static Screen screen() {
		//#if MC>=260200
		return Minecraft.getInstance().gui.screen();
		//#else
		return Minecraft.getInstance().screen;
		//#endif
	}

	static boolean hudHidden() {
		//#if MC>=260200
		return Minecraft.getInstance().gui.hud.isHidden();
		//#else
		return Minecraft.getInstance().options.hideGui;
		//#endif
	}
}
