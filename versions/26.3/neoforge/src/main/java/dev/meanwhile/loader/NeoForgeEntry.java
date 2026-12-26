package dev.meanwhile.loader;

import dev.meanwhile.client.MeanwhileClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@Mod("meanwhile")
public final class NeoForgeEntry {
	public NeoForgeEntry(IEventBus modBus, Dist side) {
		if (side == Dist.CLIENT) {
			Client.start(modBus);
		}
	}

	/** Kept apart so a dedicated server never touches client code. */
	private static final class Client {
		static void start(IEventBus modBus) {
			MeanwhileClient.start();
			modBus.addListener((RegisterKeyMappingsEvent event) -> {
				event.registerCategory(MeanwhileClient.CATEGORY);
				event.register(MeanwhileClient.OPEN);
				event.register(MeanwhileClient.TRACK);
			});

			IEventBus game = NeoForge.EVENT_BUS;
			game.addListener((RenderGuiEvent.Post event) -> MeanwhileClient.paint(event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(true)));
			game.addListener((PlayerInteractEvent.RightClickBlock event) -> MeanwhileClient.usedBlock(event.getLevel(), event.getHitVec()));
			game.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> MeanwhileClient.joined());
			game.addListener((GameShuttingDownEvent event) -> MeanwhileClient.stopping());
			game.addListener((ClientTickEvent.Post event) -> MeanwhileClient.tick());
		}
	}
}
