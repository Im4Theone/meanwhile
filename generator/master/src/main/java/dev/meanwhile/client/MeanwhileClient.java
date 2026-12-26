package dev.meanwhile.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
//#if MC>=12111
import net.minecraft.resources.Identifier;
//#elseif MC>=12109
import net.minecraft.resources.ResourceLocation;
//#endif
//#if MC>=11800
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//#else
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
//#endif

/** The heart of the mod. The classes in the loader package call in here. */
public final class MeanwhileClient {
	//#if MC>=11800
	public static final Logger LOG = LoggerFactory.getLogger("Meanwhile");
	//#else
	public static final Logger LOG = LogManager.getLogger("Meanwhile");
	//#endif
	public static Config config;
	public static Tracker tracker;

	//#if MC>=12111
	public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Identifier.fromNamespaceAndPath("meanwhile", "keys"));
	//#elseif MC>=12109
	public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(ResourceLocation.fromNamespaceAndPath("meanwhile", "keys"));
	//#else
	private static final String CATEGORY = "key.category.meanwhile.keys";
	//#endif
	//#if MC>=11700
	private static final int K = InputConstants.KEY_K;
	//#else
	private static final int K = 75;
	//#endif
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

	//#if MC>=260000
	public static void paint(net.minecraft.client.gui.GuiGraphicsExtractor graphics, float delta) {
	//#elseif MC>=12000
	public static void paint(net.minecraft.client.gui.GuiGraphics graphics, float delta) {
	//#else
	public static void paint(com.mojang.blaze3d.vertex.PoseStack graphics, float delta) {
	//#endif
		Waypoints.paint(new Draw(graphics), delta);
	}
}
