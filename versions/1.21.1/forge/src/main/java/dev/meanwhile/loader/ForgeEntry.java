package dev.meanwhile.loader;

import dev.meanwhile.client.MeanwhileClient;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod("meanwhile")
public final class ForgeEntry {
	public ForgeEntry() {
		if (FMLEnvironment.dist.isClient()) {
			Client.start();
		}
	}

	/** Kept apart so a dedicated server never touches client code. */
	private static final class Client {
		static void start() {
			MeanwhileClient.start();
			IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
			IEventBus game = MinecraftForge.EVENT_BUS;
			modBus.addListener((RegisterKeyMappingsEvent event) -> {
				event.register(MeanwhileClient.OPEN);
				event.register(MeanwhileClient.TRACK);
			});
			game.addListener((GameShuttingDownEvent event) -> MeanwhileClient.stopping());
			game.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> MeanwhileClient.joined());
			game.addListener((PlayerInteractEvent.RightClickBlock event) -> MeanwhileClient.usedBlock(event.getLevel(), event.getHitVec()));
			modBus.addListener(Client::layers);
			game.addListener((TickEvent.ClientTickEvent event) -> {
				if (event.phase == TickEvent.Phase.END) {
					MeanwhileClient.tick();
				}
			});
		}

		private static void layers(AddGuiOverlayLayersEvent event) {
			event.getLayeredDraw().add(ResourceLocation.fromNamespaceAndPath("meanwhile", "waypoints"),
				(graphics, delta) -> MeanwhileClient.paint(graphics, delta.getGameTimeDeltaPartialTick(true)));
		}
	}
}
