package dev.meanwhile.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MeanwhileClient implements ClientModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("Meanwhile");
	public static Config config;
	public static Tracker tracker;

	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(id("keys"));
	public static final KeyMapping OPEN = new KeyMapping("key.meanwhile.open", InputConstants.KEY_K, CATEGORY);
	public static final KeyMapping TRACK = new KeyMapping("key.meanwhile.track", InputConstants.UNKNOWN.getValue(), CATEGORY);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("meanwhile", path);
	}

	@Override
	public void onInitializeClient() {
		config = Config.load();
		tracker = new Tracker();
		KeyMappingHelper.registerKeyMapping(OPEN);
		KeyMappingHelper.registerKeyMapping(TRACK);

		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, id("waypoints"), new Waypoints());

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide()) {
				tracker.onUseBlock(level, hit);
			}
			return InteractionResult.PASS;
		});
		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> tracker.join(client));
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> tracker.leave());
		ClientTickEvents.END_CLIENT_TICK.register(MeanwhileClient::tick);
	}

	private static void tick(Minecraft client) {
		if (client.level == null || client.player == null) {
			tracker.leave();
			return;
		}
		tracker.tick(client);
		while (OPEN.consumeClick()) {
			client.gui.setScreen(new ListScreen(null));
		}
		while (TRACK.consumeClick()) {
			tracker.trackLookedAt(client);
		}
	}
}
