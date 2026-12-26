package dev.meanwhile.loader;

import dev.meanwhile.client.MeanwhileClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;

public final class FabricEntry implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MeanwhileClient.start();
		KeyMapping.Category.register(MeanwhileClient.CATEGORY.id());
		KeyMappingHelper.registerKeyMapping(MeanwhileClient.OPEN);
		KeyMappingHelper.registerKeyMapping(MeanwhileClient.TRACK);

		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath("meanwhile", "waypoints"),
			(graphics, delta) -> MeanwhileClient.paint(graphics, delta.getGameTimeDeltaPartialTick(true)));

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			MeanwhileClient.usedBlock(level, hit);
			return InteractionResult.PASS;
		});
		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> MeanwhileClient.joined());
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> MeanwhileClient.stopping());
		ClientTickEvents.END_CLIENT_TICK.register(client -> MeanwhileClient.tick());
	}
}
