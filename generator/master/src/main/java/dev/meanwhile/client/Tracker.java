package dev.meanwhile.client;

import dev.meanwhile.core.Job;
import dev.meanwhile.core.Job.Kind;
import dev.meanwhile.core.Job.Status;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;

/** Keeps the list of jobs up to date and in step with the world. */
public final class Tracker {
	/** How long the server may take to open a menu after the click that asked for it. */
	private static final int MENU_WAIT = 100;
	private static final int SERVER_REPLY = 10;
	private static final int SAVE_EVERY = 600;
	private static final int ASK_EVERY = 5;
	private static final int IDLE_LIMIT = 60;

	private final List<Job> jobs = new ArrayList<>();
	private final Crops crops = new Crops(this);
	private final Alerts alerts = new Alerts();
	private Path file;
	private long lastTime = -1;
	private int ticks;
	private boolean dirty;
	private volatile Answer answer = new Answer(0, 0);
	/** How many times the game has been asked. */
	private int asked;
	private String lastDimension = "";

	private BlockPos usedPos;
	private String usedDimension;
	private int usedTick = -MENU_WAIT;
	private int boundMenu = -1;
	private int boundTick;
	private BlockPos menuPos;
	private int menuContents;
	private int menuChanged;

	/** What gets written to disk, wrapped so the format can grow later. */
	private static final class Saved {
		int version = 1;
		List<Job> jobs = new ArrayList<>();
	}

	public List<Job> jobs() {
		return Collections.unmodifiableList(this.jobs);
	}

	public Crops crops() {
		return this.crops;
	}

	void add(Job job) {
		this.jobs.add(job);
		this.dirty = true;
	}

	void changed() {
		this.dirty = true;
	}

	public void remove(List<Job> gone) {
		this.dirty |= this.jobs.removeAll(gone);
	}

	public void clearFinished() {
		this.dirty |= this.jobs.removeIf(Job::finished);
	}

	static String dimension(Level level) {
		return Game.id(level);
	}

	void join(Minecraft client) {
		this.leave();
		if (client.getSingleplayerServer() == null) {
			return; // the mod is made for singleplayer and stays off on servers
		}
		this.file = Config.DIR.resolve("worlds").resolve(worldKey(client) + ".json");
		Saved saved = Config.read(this.file, Saved.class);
		if (saved != null && saved.jobs != null) {
			for (Job job : saved.jobs) {
				if (job != null && job.kind != null && job.status != null && job.stop != null && job.plants != null) {
					job.born = this.asked;
					this.jobs.add(job);
				}
			}
		}
	}

	void leave() {
		if (this.file == null) {
			return;
		}
		this.save();
		this.jobs.clear();
		this.alerts.clear();
		this.crops.clear();
		this.file = null;
		this.lastTime = -1;
		this.answer = new Answer(this.asked, 0);
		this.boundMenu = -1;
		this.usedTick = this.ticks - MENU_WAIT;
	}

	private void save() {
		if (this.file == null || !this.dirty) {
			return;
		}
		Saved saved = new Saved();
		saved.jobs = this.jobs;
		Config.write(this.file, saved);
		this.dirty = false;
	}

	private static String worldKey(Minecraft client) {
		Path root = client.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
		String name = "world_" + root.getFileName();
		// The hash keeps names apart that would look the same once special characters are gone.
		return name.replaceAll("[^A-Za-z0-9._-]", "_") + "_" + Integer.toHexString(name.hashCode());
	}

	/** False outside singleplayer. */
	public boolean active() {
		return this.file != null;
	}

	void onUseBlock(Level level, BlockHitResult hit) {
		if (!this.active()) {
			return;
		}
		this.usedPos = hit.getBlockPos().immutable();
		this.usedDimension = dimension(level);
		this.usedTick = this.ticks;
		if (MeanwhileClient.config.crops) {
			this.crops.onUse(level, hit);
		}
	}

	public void trackLookedAt(Minecraft client) {
		if (this.active() && client.level != null && client.hitResult instanceof BlockHitResult) {
			this.crops.trackField(client.level, ((BlockHitResult) client.hitResult).getBlockPos());
		}
	}

	void tick(Minecraft client) {
		if (this.file == null) {
			return;
		}
		this.ticks++;
		ClientLevel level = client.level;
		if (client.getSingleplayerServer() == null) {
			return; // on the way out of the world
		}
		// The world's own clock. It stands still when the furnaces do: while paused, frozen with /tick, or lagging.
		// The player's copy of it keeps running then and is only put right later.
		long now = client.getSingleplayerServer().overworld().getGameTime();
		int passed = this.lastTime < 0 ? 0 : (int) Math.max(0, Math.min(1200, now - this.lastTime));
		this.lastTime = now;

		this.crops.tick(level, this.ticks);
		this.advance(client, level, passed);
		this.watchMenu(client, level);
		this.alerts.tick(client);
		if (this.ticks % SAVE_EVERY == 0) {
			this.save();
		}
	}

	private void advance(Minecraft client, ClientLevel level, int passed) {
		if (this.jobs.isEmpty()) {
			return;
		}
		String dimension = dimension(level);
		if (!dimension.equals(this.lastDimension)) {
			this.lastDimension = dimension;
			this.answer = new Answer(this.asked, 0);
		}
		if (this.ticks % ASK_EVERY == 0) {
			this.askTheGame(client, dimension);
		}
		List<Job> gone = null;
		for (Job job : this.jobs) {
			boolean here = job.dimension.equals(dimension);
			if (passed > 0 && job.kind != Kind.CROPS && !job.finished()) {
				this.dirty = true;
			}
			if (job.advance(passed, here && this.isTicking(job))) {
				this.alerts.add(job);
			}
			if (here && passed > 0 && job.kind != Kind.CROPS && this.vanished(job)) {
				gone = gone == null ? new ArrayList<>() : gone;
				gone.add(job);
			}
		}
		if (gone != null) {
			this.remove(gone);
		}
	}

	private static long chunk(int x, int z) {
		return (x >> 4) & 0xFFFFFFFFL | ((z >> 4) & 0xFFFFFFFFL) << 32;
	}

	/** What the game itself last said about the places with a job. */
	private static final class Answer {
		/** Which question this belongs to. Answers can be late when the game is busy. */
		final int number;
		/** The game's own clock at that moment. It stands still while the game lags, the player's does not. */
		final long time;
		/** Chunks that are not running. */
		final Set<Long> stopped = new HashSet<>();
		/** Furnaces that are not burning. */
		final Set<Long> unlit = new HashSet<>();
		/** Places where the furnace or stand is gone, or the stand has no bottles left. */
		final Set<Long> gone = new HashSet<>();

		Answer(int number, long time) {
			this.number = number;
			this.time = time;
		}
	}

	/** True until the game says otherwise, because a job starts with the player standing in front of it. */
	private boolean isTicking(Job job) {
		Answer answer = this.answer;
		return answer.number <= job.born || !answer.stopped.contains(chunk(job.x, job.z));
	}

	/**
	 * Which places keep running depends on distance, settings, the world spawn and on other mods, and the player's copy
	 * of the world can be out of date far away. So the game itself gets asked, and answers from the server's thread a
	 * moment later.
	 */
	private void askTheGame(Minecraft client, String dimension) {
		Map<BlockPos, String> places = new HashMap<>();
		for (Job job : this.jobs) {
			if (job.dimension.equals(dimension) && !(job.kind == Kind.CROPS && job.finished())) {
				places.put(new BlockPos(job.x, job.y, job.z), job.kind == Kind.CROPS ? "" : job.block);
			}
		}
		MinecraftServer server = client.getSingleplayerServer();
		if (places.isEmpty() || server == null) {
			return;
		}
		int number = ++this.asked;
		server.execute(() -> {
			Answer found = new Answer(number, server.overworld().getGameTime());
			for (ServerLevel level : server.getAllLevels()) {
				if (Game.id(level).equals(dimension)) {
					places.forEach((pos, block) -> look(level, pos, block, found));
				}
			}
			this.answer = found;
		});
	}

	private static void look(ServerLevel level, BlockPos pos, String block, Answer answer) {
		long chunk = chunk(pos.getX(), pos.getZ());
		if (!runs(level, pos, chunk)) {
			answer.stopped.add(chunk);
			return;
		}
		if (block.isEmpty()) {
			return; // fields are read from the plants
		}
		BlockState state = level.getBlockState(pos);
		if (!Game.id(state.getBlock()).equals(block)) {
			answer.gone.add(pos.asLong());
		} else if (state.getBlock() instanceof BrewingStandBlock) {
			boolean bottles = false;
			for (BooleanProperty bottle : BrewingStandBlock.HAS_BOTTLE) {
				bottles |= state.getValue(bottle);
			}
			if (!bottles) {
				answer.gone.add(pos.asLong());
			}
		} else if (state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) {
			answer.unlit.add(pos.asLong());
		}
	}

	private static boolean runs(ServerLevel level, BlockPos pos, long chunk) {
		//#if MC>=11800
		return level.shouldTickBlocksAt(chunk) && level.getChunkSource().isPositionTicking(chunk) && level.areEntitiesLoaded(chunk);
		//#elseif MC>=11700
		return level.isPositionTickingWithEntitiesLoaded(pos);
		//#else
		return level.getChunkSource().isTickingChunk(pos);
		//#endif
	}

	static boolean loaded(Level level, int x, int z) {
		return level.getChunkSource().hasChunk(x >> 4, z >> 4);
	}

	/** Compares a job with what the game said about its place. True if there is nothing left to track. */
	private boolean vanished(Job job) {
		Answer answer = this.answer;
		if (answer.number <= job.born) {
			return false; // from before this job
		}
		long place = new BlockPos(job.x, job.y, job.z).asLong();
		// One look can fall in the moment between filling a station and the station noticing, so time has to pass as well.
		if (answer.gone.contains(place)) {
			if (job.goneSince < 0) {
				job.goneSince = answer.time;
			}
			return answer.time > job.goneSince + 1;
		}
		job.goneSince = -1;
		if (job.kind == Kind.FURNACE && job.status == Status.RUNNING && job.remaining > IDLE_LIMIT && answer.unlit.contains(place)) {
			if (job.idleSince < 0) {
				job.idleSince = answer.time;
			}
			if (answer.time - job.idleSince > IDLE_LIMIT) {
				job.status = Status.STOPPED;
				this.alerts.add(job);
			}
		} else {
			job.idleSince = -1;
		}
		return false;
	}

	private void watchMenu(Minecraft client, ClientLevel level) {
		AbstractContainerMenu menu = client.player.containerMenu;
		if (menu == client.player.inventoryMenu) {
			this.boundMenu = -1;
			return;
		}
		boolean furnace = menu instanceof AbstractFurnaceMenu && MeanwhileClient.config.furnaces;
		boolean stand = menu instanceof BrewingStandMenu && MeanwhileClient.config.brewing;
		if (!furnace && !stand) {
			return;
		}
		if (this.boundMenu != menu.containerId) {
			// Menus do not say which block they belong to, so pair them with the block that was just clicked.
			if (this.ticks - this.usedTick >= MENU_WAIT || !dimension(level).equals(this.usedDimension)
				|| !Game.hasBlockEntity(level.getBlockState(this.usedPos))) {
				return;
			}
			this.boundMenu = menu.containerId;
			this.boundTick = this.ticks;
			this.menuPos = this.usedPos;
			this.usedTick = this.ticks - MENU_WAIT;
		}
		if (!this.arrived(menu)) {
			return;
		}
		Job fresh = furnace ? Stations.furnace((AbstractFurnaceMenu) menu) : Stations.brewing((BrewingStandMenu) menu, this.settled(menu));
		this.replace(level, fresh);
	}

	/** Menus open empty and are filled a moment later. An empty one must not count as emptied before that. */
	private boolean arrived(AbstractContainerMenu menu) {
		//#if MC>=11800
		return menu.getStateId() != 0;
		//#else
		for (int slot = 0; slot < 5 && slot < menu.slots.size(); slot++) {
			if (menu.getSlot(slot).hasItem()) {
				return true;
			}
		}
		return this.ticks - this.boundTick > 2;
		//#endif
	}

	private boolean settled(AbstractContainerMenu menu) {
		int contents = menu.containerId;
		for (int slot = 0; slot < 5; slot++) {
			contents = contents * 31 + Game.hash(menu.getSlot(slot).getItem());
		}
		if (contents != this.menuContents) {
			this.menuContents = contents;
			this.menuChanged = this.ticks;
		}
		return this.ticks - this.menuChanged > SERVER_REPLY;
	}

	private void replace(ClientLevel level, Job fresh) {
		String dimension = dimension(level);
		BlockPos pos = this.menuPos;
		Job old = null;
		for (Job job : this.jobs) {
			if (job.kind != Kind.CROPS && job.at(dimension, pos.getX(), pos.getY(), pos.getZ())) {
				old = job;
				break;
			}
		}
		if (old != null) {
			this.jobs.remove(old);
			this.dirty = true;
		}
		if (fresh == null) {
			return;
		}
		fresh.born = this.asked;
		fresh.dimension = dimension;
		fresh.x = pos.getX();
		fresh.y = pos.getY();
		fresh.z = pos.getZ();
		fresh.block = Game.id(level.getBlockState(pos).getBlock());
		if (old != null && old.item.equals(fresh.item) && old.total > fresh.remaining && !old.finished()) {
			fresh.total = old.total; // keep the bar where it was when just peeking inside
		}
		this.add(fresh);
	}

	Alerts alerts() {
		return this.alerts;
	}
}
