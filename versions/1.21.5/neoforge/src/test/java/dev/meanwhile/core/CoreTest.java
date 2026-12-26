package dev.meanwhile.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.meanwhile.core.FurnaceSim.Outcome;
import dev.meanwhile.core.FurnaceSim.State;
import dev.meanwhile.core.FurnaceSim.Stop;
import java.util.List;
import org.junit.jupiter.api.Test;

class CoreTest {
	@Test
	void fullStackWithEnoughCoal() {
		assertEquals(new Outcome(64 * 200, 64, Stop.FINISHED), FurnaceSim.run(new State(64, 8, 1600, 0, 0, 200, 64)));
	}

	@Test
	void fuelRunsOutPartWay() {
		assertEquals(new Outcome(40 * 200, 40, Stop.NO_FUEL), FurnaceSim.run(new State(64, 5, 1600, 0, 0, 200, 64)));
	}

	@Test
	void fuelTooShortForEvenOneItem() {
		assertEquals(new Outcome(0, 0, Stop.NO_FUEL), FurnaceSim.run(new State(1, 1, 100, 0, 0, 200, 64)));
	}

	@Test
	void outputFillsUp() {
		assertEquals(new Outcome(4 * 200, 4, Stop.OUTPUT_FULL), FurnaceSim.run(new State(64, 8, 1600, 0, 0, 200, 4)));
	}

	@Test
	void countsProgressAndBurningFuel() {
		assertEquals(new Outcome(50 + 200, 2, Stop.FINISHED), FurnaceSim.run(new State(2, 0, 1600, 1000, 150, 200, 64)));
	}

	@Test
	void blastFurnaceSpeed() {
		assertEquals(new Outcome(64 * 100, 64, Stop.FINISHED), FurnaceSim.run(new State(64, 8, 800, 0, 0, 100, 64)));
	}

	@Test
	void jobPausesResumesAndEndsOnce() {
		Job job = new Job();
		job.total = job.remaining = 100;
		assertFalse(job.advance(60, true));
		assertFalse(job.advance(500, false));
		assertEquals(Job.Status.PAUSED, job.status);
		assertEquals(40, job.remaining);
		assertTrue(job.advance(40, true));
		assertEquals(Job.Status.DONE, job.status);
		assertFalse(job.advance(1, true));
	}

	@Test
	void furnaceRowBecomesOneLine() {
		Job a = job(0, 100), b = job(1, 300), far = job(200, 50);
		List<Group> groups = Group.of(java.util.Arrays.asList(a, b, far));
		assertEquals(2, groups.size());
		assertEquals(300, groups.get(1).slowest().remaining);
		assertEquals(128, groups.get(1).count());
	}

	private static Job job(int x, int remaining) {
		Job job = new Job();
		job.item = "minecraft:raw_iron";
		job.x = x;
		job.count = 64;
		job.total = job.remaining = remaining;
		return job;
	}

	@Test
	void clockAndCompass() {
		assertEquals("0:01", Times.clock(1));
		assertEquals("10:40", Times.clock(64 * 200));
		assertEquals("1:00:00", Times.clock(72000));
		assertEquals(0, Times.direction(0, -10));
		assertEquals(2, Times.direction(10, 0));
		assertEquals(5, Times.direction(-10, 10));
	}
}
