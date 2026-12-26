package dev.meanwhile.loader;

import dev.meanwhile.client.MeanwhileClient;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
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
			RegisterKeyMappingsEvent.getBus(FMLJavaModLoadingContext.get().getModBusGroup()).addListener(event -> {
				event.register(MeanwhileClient.OPEN);
				event.register(MeanwhileClient.TRACK);
			});
			AddGuiOverlayLayersEvent.getBus(FMLJavaModLoadingContext.get().getModBusGroup()).addListener(Client::layers);
			PlayerInteractEvent.RightClickBlock.BUS.addListener(event -> {
				MeanwhileClient.usedBlock(event.getLevel(), event.getHitVec());
			});
			ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(event -> MeanwhileClient.joined());
			GameShuttingDownEvent.BUS.addListener(event -> MeanwhileClient.stopping());
			TickEvent.ClientTickEvent.Post.BUS.addListener(event -> MeanwhileClient.tick());
		}

		private static void layers(AddGuiOverlayLayersEvent event) {
			event.getLayeredDraw().add(ResourceLocation.fromNamespaceAndPath("meanwhile", "waypoints"),
				(graphics, delta) -> MeanwhileClient.paint(graphics, delta.getGameTimeDeltaPartialTick(true)));
		}
	}
}
