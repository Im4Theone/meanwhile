package dev.meanwhile.client;

import dev.meanwhile.core.Group;
import dev.meanwhile.core.Job;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.math.vector.Vector3d;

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
		final Vector3d point;
		final double distance;
		int x;
		int y;

		Spot(Job job, Vector3d point, double distance) {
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
		ActiveRenderInfo camera = client.gameRenderer.getMainCamera();
		Vector3d eye = camera.getPosition();
		String dimension = Game.id(client.level);
		List<Spot> spots = new ArrayList<>();
		for (Job job : MeanwhileClient.tracker.jobs()) {
			if (job.finished() && job.kind != Job.Kind.CROPS && job.dimension.equals(dimension)) {
				Vector3d point = new Vector3d(job.x + 0.5, job.y + 1.4, job.z + 0.5);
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
		Vector3d forward = new Vector3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
		Vector3d right = new Vector3d(-Math.cos(yaw), 0, -Math.sin(yaw));
		Vector3d up = right.cross(forward);
		double half = Math.tan(Math.toRadians(Peek.fov(client.gameRenderer, camera, delta)) / 2);

		List<Spot> drawn = new ArrayList<>();
		for (Spot spot : spots) {
			Vector3d offset = spot.point.subtract(eye);
			double depth = offset.dot(forward);
			if (depth <= 0.05) {
				continue; // behind the camera
			}
			double across = offset.dot(right) / (depth * half * width / height);
			double above = offset.dot(up) / (depth * half);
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

	private static float yaw(ActiveRenderInfo camera) {
		return camera.getYRot();
	}

	private static float pitch(ActiveRenderInfo camera) {
		return camera.getXRot();
	}

	private static void label(Draw draw, Spot spot) {
		// Being there already says it is ready, so only trouble needs words.
		Group group = new Group();
		group.jobs.add(spot.job);
		ITextComponent text = spot.job.needsHelp() ? Names.status(group) : Text.of("meanwhile.waypoint", Math.round(spot.distance));
		draw.centered(text, spot.x, spot.y + ICON / 2 + 4, spot.job.needsHelp() ? Names.AMBER : Names.WHITE);
	}
}
