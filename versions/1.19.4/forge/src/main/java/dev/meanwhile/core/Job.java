package dev.meanwhile.core;

import java.util.ArrayList;
import java.util.List;

/** One thing the player left running. Plain data so it can be saved as JSON as it is. */
public final class Job {
	public enum Kind {
		FURNACE, BREWING, CROPS
	}

	public enum Status {
		/** Making progress right now. */
		RUNNING,
		/** The player is too far away, so the game is not ticking it. */
		PAUSED,
		/** Everything is ready to collect. */
		DONE,
		/** Stopped with input left over: fuel ran out. */
		NO_FUEL,
		/** Stopped with input left over: output slot is full. */
		OUTPUT_FULL,
		/** Seen idle earlier than expected, so somebody or something changed it. */
		STOPPED
	}

	public Kind kind = Kind.FURNACE;
	public String dimension = "";
	public int x;
	public int y;
	public int z;
	/** Block id of the station, or of the crop. */
	public String block = "";
	/** Item id used for the icon and the name. */
	public String item = "";
	/** Items (or bottles, or plants) this job will have ready when it ends. */
	public int count;
	/** Items that will be left uncooked. */
	public int left;
	public int total = 1;
	public int remaining;
	public FurnaceSim.Stop stop = FurnaceSim.Stop.FINISHED;
	public Status status = Status.RUNNING;
	/** Crops only: every plant in the field, as x, y, z triples. */
	public List<int[]> plants = new ArrayList<>();
	public int ripe;

	/** When the game first said the furnace is not burning although it should be, or -1. Not worth saving. */
	public transient long idleSince = -1;
	/** How many times the game had been asked about its world when this job came up. */
	public transient int born;
	/** When the game first said it is gone, or -1. */
	public transient long goneSince = -1;

	public boolean finished() {
		return this.status != Status.RUNNING && this.status != Status.PAUSED;
	}

	/** True when the player probably wants to go there. */
	public boolean needsHelp() {
		return this.status == Status.NO_FUEL || this.status == Status.OUTPUT_FULL || this.status == Status.STOPPED;
	}

	public float progress() {
		if (this.kind == Kind.CROPS) {
			return this.total <= 0 ? 0 : Times.clamp((float) (this.total - this.remaining) / this.total);
		}
		return this.total <= 0 ? 1 : Times.clamp(1 - (float) this.remaining / this.total);
	}

	/**
	 * Moves the job forward by some game time.
	 *
	 * @return true if the job ended during this call
	 */
	public boolean advance(int ticks, boolean ticking) {
		if (this.finished()) {
			return false;
		}
		if (!ticking) {
			this.status = Status.PAUSED;
			return false;
		}
		this.status = Status.RUNNING;
		if (this.kind == Kind.CROPS) {
			return false;
		}
		this.remaining = Math.max(0, this.remaining - ticks);
		if (this.remaining > 0) {
			return false;
		}
		this.status = this.stop == FurnaceSim.Stop.NO_FUEL ? Status.NO_FUEL
			: this.stop == FurnaceSim.Stop.OUTPUT_FULL ? Status.OUTPUT_FULL : Status.DONE;
		return true;
	}

	public boolean at(String dimension, int x, int y, int z) {
		return this.x == x && this.y == y && this.z == z && this.dimension.equals(dimension);
	}
}
