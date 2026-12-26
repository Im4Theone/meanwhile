package dev.meanwhile.client;

import net.minecraft.client.util.InputMappings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockRayTraceResult;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** The heart of the mod. The classes in the loader package call in here. */
public final class MeanwhileClient {
	public static final Logger LOG = LogManager.getLogger("Meanwhile");
	public static Config config;
	public static Tracker tracker;

	private static final String CATEGORY = "key.category.meanwhile.keys";
	private static final int K = 75;
	public static final KeyBinding OPEN = new KeyBinding("key.meanwhile.open", K, CATEGORY);
	public static final KeyBinding TRACK = new KeyBinding("key.meanwhile.track", InputMappings.UNKNOWN.getValue(), CATEGORY);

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

	public static void usedBlock(World level, BlockRayTraceResult hit) {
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

	public static void paint(com.mojang.blaze3d.matrix.MatrixStack graphics, float delta) {
		Waypoints.paint(new Draw(graphics), delta);
	}
}
