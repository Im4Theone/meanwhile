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

	public static final class State {
		final int input;
		final int fuel;
		final int burnPerFuel;
		final int litTime;
		final int progress;
		final int cookTime;
		final int outputRoom;

		/**
		 * @param input       items in the input slot
		 * @param fuel        items in the fuel slot
		 * @param burnPerFuel ticks one fuel item burns for
		 * @param litTime     ticks left on the fuel that is burning now
		 * @param progress    ticks already spent on the current item
		 * @param cookTime    ticks one item takes
		 * @param outputRoom  how many more items fit in the output slot
		 */
		public State(int input, int fuel, int burnPerFuel, int litTime, int progress, int cookTime, int outputRoom) {
			this.input = input;
			this.fuel = fuel;
			this.burnPerFuel = burnPerFuel;
			this.litTime = litTime;
			this.progress = progress;
			this.cookTime = cookTime;
			this.outputRoom = outputRoom;
		}
	}

	public static final class Outcome {
		private final int ticks;
		private final int cooked;
		private final Stop stop;

		Outcome(int ticks, int cooked, Stop stop) {
			this.ticks = ticks;
			this.cooked = cooked;
			this.stop = stop;
		}

		/** Ticks until the last item that can be cooked comes out. */
		public int ticks() {
			return this.ticks;
		}

		/** How many items that is. */
		public int cooked() {
			return this.cooked;
		}

		public Stop stop() {
			return this.stop;
		}

		@Override
		public boolean equals(Object other) {
			return other instanceof Outcome && ((Outcome) other).ticks == this.ticks && ((Outcome) other).cooked == this.cooked
				&& ((Outcome) other).stop == this.stop;
		}

		@Override
		public int hashCode() {
			return this.ticks * 31 + this.cooked;
		}

		@Override
		public String toString() {
			return this.cooked + " in " + this.ticks + " ticks, " + this.stop;
		}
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
