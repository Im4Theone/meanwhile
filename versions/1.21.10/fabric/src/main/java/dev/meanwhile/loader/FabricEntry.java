package dev.meanwhile.loader;

import dev.meanwhile.client.MeanwhileClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;

public final class FabricEntry implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MeanwhileClient.start();
		KeyMapping.Category.register(MeanwhileClient.CATEGORY.id());
		KeyBindingHelper.registerKeyBinding(MeanwhileClient.OPEN);
		KeyBindingHelper.registerKeyBinding(MeanwhileClient.TRACK);

		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, ResourceLocation.fromNamespaceAndPath("meanwhile", "waypoints"),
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
