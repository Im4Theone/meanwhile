package dev.meanwhile.client;

import dev.meanwhile.core.Group;
import dev.meanwhile.core.Job;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Floats the item above furnaces and brewing stands that have ended, visible from anywhere in the same dimension. */
final class Waypoints implements HudElement {
	/** A little smaller than a normal item, so it reads as a marker. */
	private static final int ICON = 12;
	/** Icons closer together than this on screen are drawn as one, the nearest. */
	private static final int APART = 15;
	/** How close to the crosshair an icon has to be to show its time. */
	private static final int AIM = 14;

	private record Spot(Job job, Vec3 point, double distance) {
	}

	private record Drawn(Job job, int x, int y, double distance) {
	}

	@Override
	public void render(GuiGraphics graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		if (!MeanwhileClient.config.waypoints || client.level == null || client.options.hideGui || client.screen != null) {
			return;
		}
		Camera camera = client.gameRenderer.getMainCamera();
		String dimension = Tracker.dimension(client.level);
		List<Spot> spots = new ArrayList<>();
		for (Job job : MeanwhileClient.tracker.jobs()) {
			if (job.finished() && job.kind != Job.Kind.CROPS && job.dimension.equals(dimension)) {
				Vec3 point = new Vec3(job.x + 0.5, job.y + 1.4, job.z + 0.5);
				spots.add(new Spot(job, point, point.distanceTo(camera.position())));
			}
		}
		spots.sort(Comparator.comparingDouble(Spot::distance));

		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		List<Drawn> drawn = new ArrayList<>();
		for (Spot spot : spots) {
			// Points behind the camera project onto the screen as well, upside down, so leave them out first.
			Vec3 offset = spot.point.subtract(camera.position());
			var forward = camera.forwardVector();
			if (offset.x * forward.x() + offset.y * forward.y() + offset.z * forward.z() <= 0.05) {
				continue;
			}
			Vec3 screen = client.gameRenderer.projectPointToScreen(spot.point);
			if (Math.abs(screen.x) > 1 || Math.abs(screen.y) > 1) {
				continue;
			}
			int x = (int) Math.round((screen.x + 1) / 2 * width);
			int y = (int) Math.round((1 - screen.y) / 2 * height);
			if (drawn.stream().noneMatch(d -> Math.abs(d.x - x) < APART && Math.abs(d.y - y) < APART)) {
				drawn.add(new Drawn(spot.job, x, y, spot.distance));
			}
		}

		Drawn aimed = null;
		double best = AIM;
		for (Drawn spot : drawn) {
			double away = Math.hypot(spot.x - width / 2.0, spot.y - height / 2.0);
			if (away < best) {
				best = away;
				aimed = spot;
			}
		}
		for (Drawn spot : drawn.reversed()) {
			icon(graphics, spot);
		}
		if (aimed != null) {
			label(graphics, client.font, aimed);
		}
	}

	private static void icon(GuiGraphics graphics, Drawn spot) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(spot.x - ICON / 2F, spot.y - ICON / 2F);
		graphics.pose().scale(ICON / 16F, ICON / 16F);
		graphics.renderFakeItem(Names.stack(spot.job.item), 0, 0);
		graphics.pose().popMatrix();
	}

	private static void label(GuiGraphics graphics, Font font, Drawn spot) {
		// Being there already says it is ready, so only trouble needs words.
		Group group = new Group();
		group.jobs.add(spot.job);
		Component text = spot.job.needsHelp() ? Names.status(group) : Component.translatable("meanwhile.waypoint", Math.round(spot.distance));
		int color = spot.job.needsHelp() ? Names.AMBER : Names.WHITE;
		graphics.drawCenteredString(font, text, spot.x, spot.y + ICON / 2 + 4, color);
	}
}
