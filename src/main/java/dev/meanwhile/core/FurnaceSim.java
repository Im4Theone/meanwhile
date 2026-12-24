package dev.meanwhile.core;

/**
 * Plays a furnace forward tick by tick, following the same order of operations as the game's own furnace tick,
 * to find out when it will stop and why. Has no Minecraft dependencies so it can be unit tested.
 */
public final class FurnaceSim {
	public enum Stop {
		/** Everything in the input slot gets cooked. */
		FINISHED,
		/** Fuel runs out with input left over. */
		NO_FUEL,
		/** The output slot fills up with input left over. */
		OUTPUT_FULL
	}

	/**
	 * @param input       items in the input slot
	 * @param fuel        items in the fuel slot
	 * @param burnPerFuel ticks one fuel item burns for
	 * @param litTime     ticks left on the fuel that is burning now
	 * @param progress    ticks already spent on the current item
	 * @param cookTime    ticks one item takes
	 * @param outputRoom  how many more items fit in the output slot
	 */
	public record State(int input, int fuel, int burnPerFuel, int litTime, int progress, int cookTime, int outputRoom) {
	}

	/** @param ticks ticks until the last item that can be cooked comes out; @param cooked how many items that is */
	public record Outcome(int ticks, int cooked, Stop stop) {
	}

	private static final int LIMIT = 20 * 60 * 60 * 4;

	private FurnaceSim() {
	}

	public static Outcome run(State s) {
		int input = s.input;
		int fuel = s.fuel;
		int lit = s.litTime;
		int progress = s.progress;
		int room = s.outputRoom;
		int cook = Math.max(1, s.cookTime);
		int cooked = 0;
		int lastDone = 0;

		for (int tick = 1; tick <= LIMIT; tick++) {
			if (input <= 0) {
				return new Outcome(lastDone, cooked, Stop.FINISHED);
			}
			if (room <= 0) {
				return new Outcome(lastDone, cooked, Stop.OUTPUT_FULL);
			}
			if (lit > 0) {
				lit--;
			}
			if (lit == 0) {
				if (fuel <= 0 || s.burnPerFuel <= 0) {
					return new Outcome(lastDone, cooked, Stop.NO_FUEL);
				}
				fuel--;
				lit = s.burnPerFuel;
			}
			if (++progress >= cook) {
				progress = 0;
				input--;
				room--;
				cooked++;
				lastDone = tick;
			}
		}
		return new Outcome(lastDone, cooked, Stop.NO_FUEL);
	}
}
