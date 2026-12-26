//#if NEOFORGE
package dev.meanwhile.loader;

import dev.meanwhile.client.MeanwhileClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
//#if MC>=12005
import net.neoforged.neoforge.client.event.ClientTickEvent;
//#endif
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
//#if MC>=260400
import net.neoforged.neoforge.client.event.RenderHudEvent;
//#else
import net.neoforged.neoforge.client.event.RenderGuiEvent;
//#endif
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
//#if MC<12005
import net.neoforged.neoforge.event.TickEvent;
//#endif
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
				//#if MC>=12109
				event.registerCategory(MeanwhileClient.CATEGORY);
				//#endif
				event.register(MeanwhileClient.OPEN);
				event.register(MeanwhileClient.TRACK);
			});

			IEventBus game = NeoForge.EVENT_BUS;
			//#if MC>=260400
			game.addListener((RenderHudEvent.Post event) -> MeanwhileClient.paint(event.getGuiGraphics(), 0));
			//#elseif MC>=12100
			game.addListener((RenderGuiEvent.Post event) -> MeanwhileClient.paint(event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(true)));
			//#else
			game.addListener((RenderGuiEvent.Post event) -> MeanwhileClient.paint(event.getGuiGraphics(), event.getPartialTick()));
			//#endif
			game.addListener((PlayerInteractEvent.RightClickBlock event) -> MeanwhileClient.usedBlock(event.getLevel(), event.getHitVec()));
			game.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> MeanwhileClient.joined());
			game.addListener((GameShuttingDownEvent event) -> MeanwhileClient.stopping());
			//#if MC>=12005
			game.addListener((ClientTickEvent.Post event) -> MeanwhileClient.tick());
			//#else
			game.addListener((TickEvent.ClientTickEvent event) -> {
				if (event.phase == TickEvent.Phase.END) {
					MeanwhileClient.tick();
				}
			});
			//#endif
		}
	}
}
//#endif
