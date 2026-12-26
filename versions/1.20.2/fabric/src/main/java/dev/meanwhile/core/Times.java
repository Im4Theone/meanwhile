package dev.meanwhile.core;

public final class Times {
	private Times() {
	}

	/** 75 ticks becomes "0:04"; rounds up so a job never reads 0:00 while it is still running. */
	public static String clock(int ticks) {
		int seconds = Math.max(0, (ticks + 19) / 20);
		int hours = seconds / 3600;
		int minutes = seconds / 60 % 60;
		int rest = seconds % 60;
		return hours > 0 ? String.format("%d:%02d:%02d", hours, minutes, rest) : String.format("%d:%02d", minutes, rest);
	}

	static float clamp(float value) {
		return Math.max(0, Math.min(1, value));
	}

	/** Index into N, NE, E, SE, S, SW, W, NW for an offset in blocks (Minecraft: -Z is north, +X is east). */
	public static int direction(double dx, double dz) {
		double angle = Math.toDegrees(Math.atan2(dx, -dz));
		return Math.floorMod((int) Math.round(angle / 45.0), 8);
	}
}
