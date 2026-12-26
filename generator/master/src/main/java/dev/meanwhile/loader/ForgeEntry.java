//#if FORGE
package dev.meanwhile.loader;

import dev.meanwhile.client.MeanwhileClient;
//#if MC>=12005
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
//#endif
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
//#if MC>=11900
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
//#endif
//#if MC<11900
import net.minecraftforge.client.event.RenderGameOverlayEvent;
//#elseif MC<12005
import net.minecraftforge.client.event.RenderGuiEvent;
//#endif
//#if MC>=12111
import net.minecraft.resources.Identifier;
//#elseif MC>=12005
import net.minecraft.resources.ResourceLocation;
//#endif
//#if MC<12106
import net.minecraftforge.common.MinecraftForge;
//#endif
//#if MC>=11900
import net.minecraftforge.event.GameShuttingDownEvent;
//#endif
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
//#if MC<12106
import net.minecraftforge.eventbus.api.IEventBus;
//#endif
import net.minecraftforge.fml.common.Mod;
//#if MC<11700
import net.minecraftforge.fml.client.registry.ClientRegistry;
//#elseif MC<11800
import net.minecraftforge.fmlclient.registry.ClientRegistry;
//#elseif MC<11900
import net.minecraftforge.client.ClientRegistry;
//#endif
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
		//#if MC>=12106
		static void start() {
			MeanwhileClient.start();
			//#if MC>=12109
			RegisterKeyMappingsEvent.BUS.addListener(event -> {
				event.register(MeanwhileClient.OPEN);
				event.register(MeanwhileClient.TRACK);
			});
			AddGuiOverlayLayersEvent.BUS.addListener(Client::layers);
			//#else
			RegisterKeyMappingsEvent.getBus(FMLJavaModLoadingContext.get().getModBusGroup()).addListener(event -> {
				event.register(MeanwhileClient.OPEN);
				event.register(MeanwhileClient.TRACK);
			});
			AddGuiOverlayLayersEvent.getBus(FMLJavaModLoadingContext.get().getModBusGroup()).addListener(Client::layers);
			//#endif
			PlayerInteractEvent.RightClickBlock.BUS.addListener(event -> {
				MeanwhileClient.usedBlock(event.getLevel(), event.getHitVec());
			});
			ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(event -> MeanwhileClient.joined());
			GameShuttingDownEvent.BUS.addListener(event -> MeanwhileClient.stopping());
			TickEvent.ClientTickEvent.Post.BUS.addListener(event -> MeanwhileClient.tick());
		}
		//#else
		static void start() {
			MeanwhileClient.start();
			IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
			IEventBus game = MinecraftForge.EVENT_BUS;
			//#if MC>=11900
			modBus.addListener((RegisterKeyMappingsEvent event) -> {
				event.register(MeanwhileClient.OPEN);
				event.register(MeanwhileClient.TRACK);
			});
			game.addListener((GameShuttingDownEvent event) -> MeanwhileClient.stopping());
			game.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> MeanwhileClient.joined());
			game.addListener((PlayerInteractEvent.RightClickBlock event) -> MeanwhileClient.usedBlock(event.getLevel(), event.getHitVec()));
			//#else
			ClientRegistry.registerKeyBinding(MeanwhileClient.OPEN);
			ClientRegistry.registerKeyBinding(MeanwhileClient.TRACK);
			game.addListener((ClientPlayerNetworkEvent.LoggedInEvent event) -> MeanwhileClient.joined());
			game.addListener((PlayerInteractEvent.RightClickBlock event) -> MeanwhileClient.usedBlock(event.getWorld(), event.getHitVec()));
			//#endif
			//#if MC>=12005
			modBus.addListener(Client::layers);
			//#elseif MC>=12000
			game.addListener((RenderGuiEvent.Post event) -> MeanwhileClient.paint(event.getGuiGraphics(), event.getPartialTick()));
			//#elseif MC>=11900
			game.addListener((RenderGuiEvent.Post event) -> MeanwhileClient.paint(event.getPoseStack(), event.getPartialTick()));
			//#else
			game.addListener((RenderGameOverlayEvent.Post event) -> {
				if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
					MeanwhileClient.paint(event.getMatrixStack(), event.getPartialTicks());
				}
			});
			//#endif
			game.addListener((TickEvent.ClientTickEvent event) -> {
				if (event.phase == TickEvent.Phase.END) {
					MeanwhileClient.tick();
				}
			});
		}
		//#endif

		//#if MC>=12005
		private static void layers(AddGuiOverlayLayersEvent event) {
			//#if MC>=12111
			event.getLayeredDraw().add(Identifier.fromNamespaceAndPath("meanwhile", "waypoints"),
				(graphics, delta) -> MeanwhileClient.paint(graphics, delta.getGameTimeDeltaPartialTick(true)));
			//#elseif MC>=12100
			event.getLayeredDraw().add(ResourceLocation.fromNamespaceAndPath("meanwhile", "waypoints"),
				(graphics, delta) -> MeanwhileClient.paint(graphics, delta.getGameTimeDeltaPartialTick(true)));
			//#else
			event.getLayeredDraw().add(new ResourceLocation("meanwhile", "waypoints"), MeanwhileClient::paint);
			//#endif
		}
		//#endif
	}
}
//#endif
