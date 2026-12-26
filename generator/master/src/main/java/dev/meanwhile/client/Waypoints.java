package dev.meanwhile.client;

import dev.meanwhile.core.Group;
import dev.meanwhile.core.Job;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Floats the item above furnaces and brewing stands that have ended, visible from anywhere in the same dimension. */
public final class Waypoints {
	/** A little smaller than a normal item, so it reads as a marker. */
	private static final int ICON = 12;
	/** Icons closer together than this on screen are drawn as one, the nearest. */
	private static final int APART = 15;
	/** How close to the crosshair an icon has to be to show its distance. */
	private static final int AIM = 14;

	private static final class Spot {
		final Job job;
		final Vec3 point;
		final double distance;
		int x;
		int y;

		Spot(Job job, Vec3 point, double distance) {
			this.job = job;
			this.point = point;
			this.distance = distance;
		}
	}

	private Waypoints() {
	}

	static void paint(Draw draw, float delta) {
		Minecraft client = Minecraft.getInstance();
		if (!MeanwhileClient.config.waypoints || client.level == null || Game.hudHidden() || Game.screen() != null) {
			return;
		}
		//#if MC>=260200
		Camera camera = client.gameRenderer.mainCamera();
		//#else
		Camera camera = client.gameRenderer.getMainCamera();
		//#endif
		//#if MC>=12109
		Vec3 eye = camera.position();
		//#else
		Vec3 eye = camera.getPosition();
		//#endif
		String dimension = Game.id(client.level);
		List<Spot> spots = new ArrayList<>();
		for (Job job : MeanwhileClient.tracker.jobs()) {
			if (job.finished() && job.kind != Job.Kind.CROPS && job.dimension.equals(dimension)) {
				Vec3 point = new Vec3(job.x + 0.5, job.y + 1.4, job.z + 0.5);
				spots.add(new Spot(job, point, point.distanceTo(eye)));
			}
		}
		if (spots.isEmpty()) {
			return;
		}
		spots.sort(Comparator.comparingDouble(spot -> spot.distance));

		int width = client.getWindow().getGuiScaledWidth();
		int height = client.getWindow().getGuiScaledHeight();
		// Which way the camera looks, and which way is right and up on the screen.
		double yaw = Math.toRadians(yaw(camera));
		double pitch = Math.toRadians(pitch(camera));
		Vec3 forward = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
		//#if MC<12109
		Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
		Vec3 up = right.cross(forward);
		double half = Math.tan(Math.toRadians(Peek.fov(client.gameRenderer, camera, delta)) / 2);
		//#endif

		List<Spot> drawn = new ArrayList<>();
		for (Spot spot : spots) {
			Vec3 offset = spot.point.subtract(eye);
			double depth = offset.dot(forward);
			if (depth <= 0.05) {
				continue; // behind the camera
			}
			//#if MC>=12109
			Vec3 screen = client.gameRenderer.projectPointToScreen(spot.point);
			double across = screen.x;
			double above = screen.y;
			//#else
			double across = offset.dot(right) / (depth * half * width / height);
			double above = offset.dot(up) / (depth * half);
			//#endif
			if (Math.abs(across) > 1 || Math.abs(above) > 1) {
				continue;
			}
			spot.x = (int) Math.round((across + 1) / 2 * width);
			spot.y = (int) Math.round((1 - above) / 2 * height);
			if (drawn.stream().noneMatch(other -> Math.abs(other.x - spot.x) < APART && Math.abs(other.y - spot.y) < APART)) {
				drawn.add(spot);
			}
		}

		Spot aimed = null;
		double best = AIM;
		for (Spot spot : drawn) {
			double away = Math.hypot(spot.x - width / 2.0, spot.y - height / 2.0);
			if (away < best) {
				best = away;
				aimed = spot;
			}
		}
		for (int i = drawn.size() - 1; i >= 0; i--) {
			Spot spot = drawn.get(i);
			draw.item(Names.stack(spot.job.item), spot.x - ICON / 2, spot.y - ICON / 2, ICON);
		}
		if (aimed != null) {
			label(draw, aimed);
		}
	}

	private static float yaw(Camera camera) {
		//#if MC>=12111
		return camera.yRot();
		//#else
		return camera.getYRot();
		//#endif
	}

	private static float pitch(Camera camera) {
		//#if MC>=12111
		return camera.xRot();
		//#else
		return camera.getXRot();
		//#endif
	}

	private static void label(Draw draw, Spot spot) {
		// Being there already says it is ready, so only trouble needs words.
		Group group = new Group();
		group.jobs.add(spot.job);
		Component text = spot.job.needsHelp() ? Names.status(group) : Text.of("meanwhile.waypoint", Math.round(spot.distance));
		draw.centered(text, spot.x, spot.y + ICON / 2 + 4, spot.job.needsHelp() ? Names.AMBER : Names.WHITE);
	}
}
