package dev.meanwhile.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The heart of the mod. The classes in the loader package call in here. */
public final class MeanwhileClient {
	public static final Logger LOG = LoggerFactory.getLogger("Meanwhile");
	public static Config config;
	public static Tracker tracker;

	public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(ResourceLocation.fromNamespaceAndPath("meanwhile", "keys"));
	private static final int K = InputConstants.KEY_K;
	public static final KeyMapping OPEN = new KeyMapping("key.meanwhile.open", K, CATEGORY);
	public static final KeyMapping TRACK = new KeyMapping("key.meanwhile.track", InputConstants.UNKNOWN.getValue(), CATEGORY);

	private MeanwhileClient() {
	}

	public static void start() {
		config = Config.load();
		tracker = new Tracker();
	}

	public static void joined() {
		tracker.join(Minecraft.getInstance());
	}

	public static void stopping() {
		tracker.leave();
	}

	public static void usedBlock(Level level, BlockHitResult hit) {
		if (level.isClientSide()) {
			tracker.onUseBlock(level, hit);
		}
	}

	public static void tick() {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			tracker.leave();
			return;
		}
		tracker.tick(client);
		while (OPEN.consumeClick()) {
			Game.open(new ListScreen(null));
		}
		while (TRACK.consumeClick()) {
			tracker.trackLookedAt(client);
		}
	}

	public static void paint(net.minecraft.client.gui.GuiGraphics graphics, float delta) {
		Waypoints.paint(new Draw(graphics), delta);
	}
}
