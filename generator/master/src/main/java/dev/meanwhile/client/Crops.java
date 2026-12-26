package dev.meanwhile.client;

import dev.meanwhile.core.Job;
import dev.meanwhile.core.Job.Status;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
//#if MC>=11904
import net.minecraft.world.level.block.TorchflowerCropBlock;
//#endif
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Growth is random, so there is no honest countdown for crops. Fields show how far they have grown instead, read from
 * the plants themselves whenever they are loaded.
 */
public final class Crops {
	private static final int SCAN_EVERY = 20;
	/** How long a plant may take to show up when the game lags. */
	private static final int PLANT_WAIT = 40;
	private static final int REACH = 4;
	private static final int MAX_PLANTS = 2000;
	private static final int MIN_PLANTS = 3;
	/** The last few plants can take ages, so a field counts as ready slightly before all of it is. */
	private static final float READY = 0.9F;

	private static final class Planted {
		final BlockPos pos;
		final int tick;

		Planted(BlockPos pos, int tick) {
			this.pos = pos;
			this.tick = tick;
		}
	}

	private final Tracker tracker;
	private final ArrayDeque<Planted> planted = new ArrayDeque<>();
	private int now;

	Crops(Tracker tracker) {
		this.tracker = tracker;
	}

	void clear() {
		this.planted.clear();
	}

	public static boolean isCrop(BlockState state) {
		Block block = state.getBlock();
		//#if MC>=11904
		if (block instanceof TorchflowerCropBlock) {
			return false;
		}
		//#endif
		return (block instanceof CropBlock || block instanceof NetherWartBlock || block instanceof CocoaBlock
			|| block instanceof SweetBerryBushBlock) && age(state) != null;
	}

	private static IntegerProperty age(BlockState state) {
		for (Property<?> property : state.getProperties()) {
			if (property instanceof IntegerProperty && property.getName().equals("age")) {
				return (IntegerProperty) property;
			}
		}
		return null;
	}

	private static int maxAge(IntegerProperty age) {
		return age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(1);
	}

	/** Remembers spots that might be about to get a plant; whether they did is checked over the next moments. */
	void onUse(Level level, BlockHitResult hit) {
		for (BlockPos pos : Arrays.asList(hit.getBlockPos(), hit.getBlockPos().relative(hit.getDirection()))) {
			if (!isCrop(level.getBlockState(pos))) {
				this.planted.add(new Planted(pos.immutable(), this.now));
			}
		}
	}

	void tick(Level level, int ticks) {
		this.now = ticks;
		for (Iterator<Planted> it = this.planted.iterator(); it.hasNext();) {
			Planted spot = it.next();
			BlockState state = level.getBlockState(spot.pos);
			if (ticks - spot.tick >= 2 && isCrop(state)) {
				it.remove();
				this.addPlant(level, spot.pos, state);
			} else if (ticks - spot.tick > PLANT_WAIT) {
				it.remove();
			}
		}
		if (ticks % SCAN_EVERY == 0) {
			String dimension = Tracker.dimension(level);
			List<Job> gone = new ArrayList<>();
			for (Job job : this.tracker.jobs()) {
				if (job.kind == Job.Kind.CROPS && job.dimension.equals(dimension) && !this.scan(level, job)) {
					gone.add(job);
				}
			}
			this.tracker.remove(gone);
		}
	}

	private static String blockId(BlockState state) {
		return Game.id(state.getBlock());
	}

	private Job fieldNear(Level level, BlockPos pos, String block) {
		String dimension = Tracker.dimension(level);
		for (Job job : this.tracker.jobs()) {
			if (job.kind == Job.Kind.CROPS && job.block.equals(block) && job.dimension.equals(dimension) && job.plants.size() < MAX_PLANTS) {
				for (int[] p : job.plants) {
					if (Math.abs(p[0] - pos.getX()) <= REACH && Math.abs(p[1] - pos.getY()) <= REACH && Math.abs(p[2] - pos.getZ()) <= REACH) {
						return job;
					}
				}
			}
		}
		return null;
	}

	private void addPlant(Level level, BlockPos pos, BlockState state) {
		Job job = this.fieldNear(level, pos, blockId(state));
		if (job == null) {
			job = newField(level, pos, state);
			this.tracker.add(job);
		}
		for (int[] p : job.plants) {
			if (p[0] == pos.getX() && p[1] == pos.getY() && p[2] == pos.getZ()) {
				return;
			}
		}
		job.plants.add(new int[]{pos.getX(), pos.getY(), pos.getZ()});
		this.scan(level, job);
		this.tracker.changed();
	}

	private static Job newField(Level level, BlockPos pos, BlockState state) {
		Job job = new Job();
		job.kind = Job.Kind.CROPS;
		job.dimension = Tracker.dimension(level);
		job.x = pos.getX();
		job.y = pos.getY();
		job.z = pos.getZ();
		job.block = blockId(state);
		Block block = state.getBlock();
		job.item = block == Blocks.WHEAT ? "minecraft:wheat" : block == Blocks.BEETROOTS ? "minecraft:beetroot"
			: Game.id(block.asItem());
		return job;
	}

	/** Starts tracking the whole field around a plant that is already growing. */
	void trackField(Level level, BlockPos start) {
		BlockState first = level.getBlockState(start);
		if (!isCrop(first)) {
			Game.message(Text.of("meanwhile.track.none"));
			return;
		}
		Job old = this.fieldNear(level, start, blockId(first));
		Job job = newField(level, start, first);
		Set<BlockPos> seen = new HashSet<>();
		ArrayDeque<BlockPos> open = new ArrayDeque<>();
		open.add(start.immutable());
		seen.add(start.immutable());
		while (!open.isEmpty() && job.plants.size() < MAX_PLANTS) {
			BlockPos pos = open.poll();
			job.plants.add(new int[]{pos.getX(), pos.getY(), pos.getZ()});
			// Two blocks of reach steps over water channels and paths.
			for (BlockPos next : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
				if (!seen.contains(next) && level.getBlockState(next).is(first.getBlock())) {
					BlockPos copy = next.immutable();
					seen.add(copy);
					open.add(copy);
				}
			}
		}
		if (old != null) {
			this.tracker.remove(Collections.singletonList(old));
		}
		this.tracker.add(job);
		this.scan(level, job);
		Game.message(Text.of("meanwhile.track.done", job.plants.size(), Names.item(job.item)));
	}

	/** Reads the field from the world. False if every plant is gone. */
	private boolean scan(Level level, Job job) {
		for (int[] p : job.plants) {
			if (!Tracker.loaded(level, p[0], p[2])) {
				return true; // cannot see all of it, so keep the last known state
			}
		}
		int grown = 0;
		int total = 0;
		int ripe = 0;
		int before = job.plants.size();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (Iterator<int[]> it = job.plants.iterator(); it.hasNext();) {
			int[] p = it.next();
			BlockState state = level.getBlockState(pos.set(p[0], p[1], p[2]));
			IntegerProperty age = blockId(state).equals(job.block) ? age(state) : null;
			if (age == null) {
				it.remove();
				continue;
			}
			int max = maxAge(age);
			int value = state.getValue(age);
			total += max;
			grown += value;
			ripe += value >= max ? 1 : 0;
		}
		if (job.plants.isEmpty()) {
			return false;
		}
		if (before != job.plants.size() || job.total - job.remaining != grown || job.total != total) {
			this.tracker.changed();
		}
		job.total = total;
		job.remaining = total - grown;
		job.ripe = ripe;
		job.count = job.plants.size();
		boolean ready = ripe >= Math.ceil(job.count * READY);
		if (ready && job.status != Status.DONE) {
			job.status = Status.DONE;
			if (visible(job)) {
				this.tracker.alerts().add(job);
			}
		} else if (job.status == Status.DONE && !ready && before == job.plants.size()) {
			job.status = Status.RUNNING; // replanted without breaking the plants
		}
		return true;
	}

	/** A plant or two is decoration, not a farm. */
	public static boolean visible(Job job) {
		return job.kind != Job.Kind.CROPS || job.plants.size() >= MIN_PLANTS;
	}
}
