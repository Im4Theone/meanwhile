package dev.meanwhile.client;

import dev.meanwhile.core.Job;
import dev.meanwhile.core.Job.Kind;
import dev.meanwhile.core.Job.Status;
import dev.meanwhile.mixin.OptionsAccessor;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;

/** Keeps the list of jobs up to date and in step with the world. */
public final class Tracker {
	/** How long the server may take to open a menu after the click that asked for it. */
	private static final int MENU_WAIT = 100;
	private static final int SERVER_REPLY = 10;
	private static final int SAVE_EVERY = 600;
	private static final int IDLE_LIMIT = 60;

	private final List<Job> jobs = new ArrayList<>();
	private final Crops crops = new Crops(this);
	private final Alerts alerts = new Alerts();
	private Path file;
	private long lastTime = -1;
	private int ticks;
	private boolean dirty;

	private BlockPos usedPos;
	private String usedDimension;
	private int usedTick = -MENU_WAIT;
	private int boundMenu = -1;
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
		return level.dimension().identifier().toString();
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
		if (this.active() && client.level != null && client.hitResult instanceof BlockHitResult hit) {
			this.crops.trackField(client.level, hit.getBlockPos());
		}
	}

	void tick(Minecraft client) {
		if (this.file == null) {
			return;
		}
		this.ticks++;
		ClientLevel level = client.level;
		long now = level.getGameTime();
		// Game time is used instead of client ticks so that lag, /tick freeze and pausing are all accounted for.
		int passed = this.lastTime < 0 ? 0 : (int) Math.clamp(now - this.lastTime, 0, 1200);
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
		List<Job> gone = null;
		for (Job job : this.jobs) {
			boolean here = job.dimension.equals(dimension);
			if (passed > 0 && job.kind != Kind.CROPS && !job.finished()) {
				this.dirty = true;
			}
			if (job.advance(passed, here && isTicking(client, level, job))) {
				this.alerts.add(job);
			}
			if (here && passed > 0 && job.kind != Kind.CROPS && this.vanished(level, job, passed)) {
				gone = gone == null ? new ArrayList<>() : gone;
				gone.add(job);
			}
		}
		if (gone != null) {
			this.remove(gone);
		}
	}

	/** The game runs blocks up to one chunk past the view or simulation distance, whichever is smaller. */
	private static boolean isTicking(Minecraft client, ClientLevel level, Job job) {
		int dx = Math.abs(client.player.chunkPosition().x() - SectionPos.blockToSectionCoord(job.x));
		int dz = Math.abs(client.player.chunkPosition().z() - SectionPos.blockToSectionCoord(job.z));
		return Math.max(dx, dz) <= tickingRange(client, level);
	}

	public static int tickingRange(Minecraft client, ClientLevel level) {
		int view = ((OptionsAccessor) client.options).meanwhile$serverViewDistance();
		int simulation = level.getServerSimulationDistance();
		return (view > 0 ? Math.min(view, simulation) : simulation) + 1;
	}

	static boolean loaded(Level level, int x, int z) {
		return level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
	}

	/** Compares a job with the block in the world, when it can be seen. True if there is nothing left to track. */
	private boolean vanished(ClientLevel level, Job job, int passed) {
		if (!loaded(level, job.x, job.z)) {
			return false;
		}
		BlockState state = level.getBlockState(new BlockPos(job.x, job.y, job.z));
		if (!BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString().equals(job.block)) {
			return true;
		}
		if (job.kind == Kind.BREWING && state.getBlock() instanceof BrewingStandBlock) {
			for (var bottle : BrewingStandBlock.HAS_BOTTLE) {
				if (state.getValue(bottle)) {
					return false;
				}
			}
			return true;
		}
		if (job.kind == Kind.FURNACE && state.hasProperty(BlockStateProperties.LIT)) {
			boolean idle = job.status == Status.RUNNING && job.remaining > IDLE_LIMIT && !state.getValue(BlockStateProperties.LIT);
			job.idleSeen = idle ? job.idleSeen + passed : 0;
			if (job.idleSeen > IDLE_LIMIT) {
				job.status = Status.STOPPED;
				this.alerts.add(job);
			}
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
				|| !level.getBlockState(this.usedPos).hasBlockEntity()) {
				return;
			}
			this.boundMenu = menu.containerId;
			this.menuPos = this.usedPos;
			this.usedTick = this.ticks - MENU_WAIT;
		}
		if (menu.getStateId() == 0) {
			return; // contents have not arrived yet
		}
		Job fresh = furnace ? Stations.furnace((AbstractFurnaceMenu) menu) : Stations.brewing((BrewingStandMenu) menu, this.settled(menu));
		this.replace(level, fresh);
	}

	private boolean settled(AbstractContainerMenu menu) {
		int contents = menu.containerId;
		for (int slot = 0; slot < 5; slot++) {
			contents = contents * 31 + ItemStack.hashItemAndComponents(menu.getSlot(slot).getItem());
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
		fresh.dimension = dimension;
		fresh.x = pos.getX();
		fresh.y = pos.getY();
		fresh.z = pos.getZ();
		fresh.block = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
		if (old != null && old.item.equals(fresh.item) && old.total > fresh.remaining && !old.finished()) {
			fresh.total = old.total; // keep the bar where it was when just peeking inside
		}
		this.add(fresh);
	}

	Alerts alerts() {
		return this.alerts;
	}
}
