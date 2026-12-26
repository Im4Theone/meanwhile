package dev.meanwhile.loader;

import dev.meanwhile.client.MeanwhileClient;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.client.registry.ClientRegistry;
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
			ClientRegistry.registerKeyBinding(MeanwhileClient.OPEN);
			ClientRegistry.registerKeyBinding(MeanwhileClient.TRACK);
			game.addListener((ClientPlayerNetworkEvent.LoggedInEvent event) -> MeanwhileClient.joined());
			game.addListener((PlayerInteractEvent.RightClickBlock event) -> MeanwhileClient.usedBlock(event.getWorld(), event.getHitVec()));
			game.addListener((RenderGameOverlayEvent.Post event) -> {
				if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
					MeanwhileClient.paint(event.getMatrixStack(), event.getPartialTicks());
				}
			});
			game.addListener((TickEvent.ClientTickEvent event) -> {
				if (event.phase == TickEvent.Phase.END) {
					MeanwhileClient.tick();
				}
			});
		}

	}
}
