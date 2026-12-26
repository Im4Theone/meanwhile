//#if FABRIC
package dev.meanwhile.loader;

import dev.meanwhile.client.MeanwhileClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//#if MC>=260000
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
//#else
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//#endif
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
//#if MC>=12106
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
//#else
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
//#endif
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
//#if MC>=12109
import net.minecraft.client.KeyMapping;
//#endif
//#if MC>=12111
import net.minecraft.resources.Identifier;
//#elseif MC>=12106
import net.minecraft.resources.ResourceLocation;
//#endif
import net.minecraft.world.InteractionResult;

public final class FabricEntry implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MeanwhileClient.start();
		//#if MC>=12109
		KeyMapping.Category.register(MeanwhileClient.CATEGORY.id());
		//#endif
		//#if MC>=260000
		KeyMappingHelper.registerKeyMapping(MeanwhileClient.OPEN);
		KeyMappingHelper.registerKeyMapping(MeanwhileClient.TRACK);
		//#else
		KeyBindingHelper.registerKeyBinding(MeanwhileClient.OPEN);
		KeyBindingHelper.registerKeyBinding(MeanwhileClient.TRACK);
		//#endif

		//#if MC>=260400
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath("meanwhile", "waypoints"),
			graphics -> MeanwhileClient.paint(graphics, 0));
		//#elseif MC>=12111
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath("meanwhile", "waypoints"),
			(graphics, delta) -> MeanwhileClient.paint(graphics, delta.getGameTimeDeltaPartialTick(true)));
		//#elseif MC>=12106
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, ResourceLocation.fromNamespaceAndPath("meanwhile", "waypoints"),
			(graphics, delta) -> MeanwhileClient.paint(graphics, delta.getGameTimeDeltaPartialTick(true)));
		//#elseif MC>=12100
		HudRenderCallback.EVENT.register((graphics, delta) -> MeanwhileClient.paint(graphics, delta.getGameTimeDeltaPartialTick(true)));
		//#else
		HudRenderCallback.EVENT.register(MeanwhileClient::paint);
		//#endif

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			MeanwhileClient.usedBlock(level, hit);
			return InteractionResult.PASS;
		});
		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> MeanwhileClient.joined());
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> MeanwhileClient.stopping());
		ClientTickEvents.END_CLIENT_TICK.register(client -> MeanwhileClient.tick());
	}
}
//#endif
