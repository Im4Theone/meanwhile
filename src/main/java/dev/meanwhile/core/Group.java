package dev.meanwhile.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Jobs that belong on one line: the same item, in the same state, at the same place (a row of eight furnaces, say). */
public final class Group {
	private static final int REACH = 12;

	public final List<Job> jobs = new ArrayList<>();

	public Job first() {
		return this.jobs.getFirst();
	}

	/** The job that ends last, because the line is only ready when all of it is. */
	public Job slowest() {
		return this.jobs.stream().max(Comparator.comparingInt(j -> j.remaining)).orElseThrow();
	}

	public int count() {
		return this.jobs.stream().mapToInt(j -> j.count).sum();
	}

	public int left() {
		return this.jobs.stream().mapToInt(j -> j.left).sum();
	}

	private boolean accepts(Job job) {
		Job other = this.first();
		return other.kind == job.kind && job.kind != Job.Kind.CROPS && other.status == job.status && other.stop == job.stop
			&& other.item.equals(job.item) && other.dimension.equals(job.dimension)
			&& Math.abs(other.x - job.x) <= REACH && Math.abs(other.y - job.y) <= REACH && Math.abs(other.z - job.z) <= REACH;
	}

	/** Finished first, then trouble, then whatever ends soonest, then crops. Paused jobs go last. */
	public static List<Group> of(List<Job> jobs) {
		List<Group> groups = new ArrayList<>();
		for (Job job : jobs) {
			Group home = null;
			for (Group group : groups) {
				if (group.accepts(job)) {
					home = group;
					break;
				}
			}
			if (home == null) {
				home = new Group();
				groups.add(home);
			}
			home.jobs.add(job);
		}
		groups.sort(Comparator.comparingInt((Group g) -> rank(g.first())).thenComparingInt(g -> g.slowest().remaining));
		return groups;
	}

	private static int rank(Job job) {
		if (job.status == Job.Status.DONE) {
			return 0;
		}
		if (job.needsHelp()) {
			return 1;
		}
		if (job.status == Job.Status.PAUSED) {
			return 4;
		}
		return job.kind == Job.Kind.CROPS ? 3 : 2;
	}
}
