package dev.meanwhile.test;

import dev.meanwhile.client.ListScreen;
import dev.meanwhile.client.MeanwhileClient;
import dev.meanwhile.client.SettingsScreen;
import dev.meanwhile.core.Job;
import dev.meanwhile.core.Job.Status;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestClientWorldContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings("UnstableApiUsage")
public class MeanwhileGameTest implements FabricClientGameTest {
	private ClientGameTestContext ctx;
	private TestServerContext server;
	private TestClientWorldContext link;
	private int passed;
	private net.minecraft.server.level.ServerLevel overworld;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.ctx = context;
		TestSingleplayerContext world = context.worldBuilder().create();
		var save = world.getWorldSave();
		this.use(world.getServer(), world.getClientWorld());
		this.cmd("gamemode survival @a");
		this.cmd("effect give @a minecraft:resistance infinite 5 true");
		this.cmd("difficulty peaceful");
		this.cmd("tp @a 0.5 -60 0.5");
		this.link.waitForChunksRender();

		this.furnaceTiming();
		this.speedOfBlastFurnace();
		this.quickClose();
		this.brewing();
		this.edgeOfTheWorldThatRuns();
		this.stoppedEarly();
		this.row();
		this.cropsByHand();
		this.trackField();
		this.pictures();
		this.waypoints();

		// Leave with something running, come back, and it should still be there.
		this.reset();
		this.block(0, 2, "furnace");
		this.fill(0, 2, "raw_iron", 10, "coal", 2);
		this.open(0, 2);
		this.close();
		int before = this.job(0, 2).remaining;
		world.close();
		this.ctx.waitTicks(3);
		this.check("list is empty in the menu", MeanwhileClient.tracker.jobs().isEmpty());
		world = save.open();
		this.use(world.getServer(), world.getClientWorld());
		this.ctx.waitTicks(20);
		Job back = this.job(0, 2);
		this.check("job survives leaving the world (" + before + " -> " + (back == null ? "gone" : back.remaining) + ")",
			back != null && back.remaining < before && back.remaining > before - 100);
		// The world runs for a moment before the player is fully in it.
		this.endsWithTheRealThing("after rejoining", 0, 2, 10, 20);
		world.close();

		// The same on a separate server that does not have the mod's data anywhere.
		try (var dedicated = context.worldBuilder().createServer(); var connection = dedicated.connect()) {
			this.use(dedicated, connection.getClientWorld());
			this.cmd("gamemode survival @a");
			this.cmd("tp @a 0.5 -60 0.5");
			this.link.waitForChunksDownload();
			this.ctx.waitTicks(20);
			this.block(0, 2, "furnace");
			this.fill(0, 2, "raw_copper", 2, "coal", 1);
			this.open(0, 2);
			this.close();
			this.check("stays off on servers", MeanwhileClient.tracker.jobs().isEmpty() && !MeanwhileClient.tracker.active());
		}
		System.out.println("MEANWHILE TESTS PASSED: " + this.passed);
	}

	private void use(TestServerContext server, TestClientWorldContext link) {
		this.server = server;
		this.link = link;
		this.overworld = server.computeOnServer(s -> s.overworld());
		this.link.waitForChunksDownload();
	}

	// ---- situations

	private void furnaceTiming() {
		this.reset();
		this.block(0, 2, "furnace");
		this.fill(0, 2, "raw_iron", 3, "coal", 1);
		this.open(0, 2);
		this.ctx.takeScreenshot("furnace-open");
		this.close();
		Job job = this.job(0, 2);
		this.check("furnace job is noticed", job != null && job.count == 3 && job.item.equals("minecraft:iron_ingot"));
		this.endsWithTheRealThing("furnace", 0, 2, 3);
		this.ctx.waitTicks(25);
		this.ctx.takeScreenshot("alert");
		this.open(0, 2);
		this.check("opening a finished furnace clears it", this.job(0, 2) == null);
		this.close();
	}

	private void speedOfBlastFurnace() {
		this.reset();
		this.block(0, 2, "blast_furnace");
		this.fill(0, 2, "raw_gold", 4, "oak_planks", 2);
		this.open(0, 2);
		this.close();
		Job job = this.job(0, 2);
		this.check("fuel shortage is predicted (left " + (job == null ? "?" : job.left) + ")", job != null && job.left == 1);
		this.endsWithTheRealThing("blast furnace", 0, 2, 3);
		this.check("ends as out of fuel", this.job(0, 2).status == Status.NO_FUEL);
	}

	/** Shift-click ore and coal in, then close in the same instant. */
	private void quickClose() {
		this.reset();
		this.block(0, 2, "furnace");
		this.cmd("item replace entity @a hotbar.0 with minecraft:raw_iron 2");
		this.cmd("item replace entity @a hotbar.1 with minecraft:coal 1");
		this.open(0, 2);
		this.ctx.runOnClient(client -> {
			int id = client.player.containerMenu.containerId;
			client.gameMode.handleInventoryMouseClick(id, 30, 0, ClickType.QUICK_MOVE, client.player);
			client.gameMode.handleInventoryMouseClick(id, 31, 0, ClickType.QUICK_MOVE, client.player);
		});
		this.ctx.waitTick();
		this.ctx.runOnClient(client -> client.player.closeContainer());
		this.check("closing right away still counts", this.job(0, 2) != null);
		this.endsWithTheRealThing("quick close", 0, 2, 2);
	}

	private void brewing() {
		this.reset();
		this.block(0, 2, "brewing_stand");
		this.server.runOnServer(s -> {
			Container stand = this.container(0, 2);
			for (int i = 0; i < 3; i++) {
				stand.setItem(i, net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, net.minecraft.world.item.alchemy.Potions.WATER));
			}
			stand.setItem(3, stack("nether_wart", 1));
			stand.setItem(4, stack("blaze_powder", 1));
		});
		this.open(0, 2);
		this.close();
		Job job = this.job(0, 2);
		this.check("brewing job is noticed", job != null && job.count == 3 && job.kind == Job.Kind.BREWING);
		int real = 0;
		int mod = 0;
		for (int t = 1; t < 600 && (real == 0 || mod == 0); t++) {
			this.ctx.waitTick();
			if (real == 0 && this.server.computeOnServer(s -> this.container(0, 2).getItem(3).isEmpty())) {
				real = t;
			}
			if (mod == 0 && this.job(0, 2).status == Status.DONE) {
				mod = t;
			}
		}
		this.check("brewing: game " + real + ", mod " + mod, real > 0 && mod > 0 && Math.abs(real - mod) <= 3);
		this.cmd("setblock 0 -60 2 air");
		this.ctx.waitTicks(5);
		this.check("breaking the stand removes the job", this.job(0, 2) == null);
	}

	private void edgeOfTheWorldThatRuns() {
		int sim = this.ctx.computeOnClient(client -> dev.meanwhile.client.Tracker.tickingRange(client, client.level));
		for (int extra : new int[]{0, 1}) {
			this.reset();
			this.block(0, 2, "furnace");
			this.fill(0, 2, "raw_iron", 20, "coal", 3);
			this.open(0, 2);
			this.close();
			this.cmd("tp @a " + ((sim + extra) * 16 + 8) + " 100 0.5");
			this.cmd("effect give @a minecraft:levitation infinite 255 true");
			this.ctx.waitTicks(100);
			int realBefore = this.cooked(0, 2);
			int modBefore = this.job(0, 2).remaining;
			this.ctx.waitTicks(100);
			int realMoved = this.cooked(0, 2) - realBefore;
			int modMoved = modBefore - this.job(0, 2).remaining;
			this.check((sim + extra) + " chunks away: game moved " + realMoved + ", mod moved " + modMoved, Math.abs(realMoved - modMoved) <= 3);
			this.check("status there", (this.job(0, 2).status == Status.PAUSED) == (extra == 1));
		}
		this.ctx.takeScreenshot("paused");
		this.cmd("effect clear @a minecraft:levitation");
		this.cmd("tp @a 0.5 -60 0.5");
		this.link.waitForChunksDownload();
		this.ctx.waitTicks(40);
		Job job = this.job(0, 2);
		int real = 20 * 200 - this.cooked(0, 2);
		this.check("back in step after a trip: game " + real + ", mod " + job.remaining, Math.abs(real - job.remaining) <= 25);
	}

	private void stoppedEarly() {
		this.reset();
		this.block(0, 2, "furnace");
		this.fill(0, 2, "raw_iron", 20, "coal", 3);
		this.open(0, 2);
		this.close();
		this.server.runOnServer(s -> {
			this.container(0, 2).clearContent();
			((net.minecraft.world.level.block.entity.BlockEntity) this.container(0, 2)).setChanged();
		});
		this.cmd("setblock 0 -60 2 minecraft:furnace[lit=false]");
		this.ctx.waitTicks(200);
		Job job = this.job(0, 2);
		this.check("notices when someone empties the furnace (" + (job == null ? "gone" : job.status) + ")", job == null || job.status == Status.STOPPED);
	}

	private void row() {
		this.reset();
		for (int x = -2; x <= 2; x++) {
			this.block(x, 3, "furnace");
			this.fill(x, 3, "raw_iron", 64, "coal", 8);
		}
		for (int x = -2; x <= 2; x++) {
			this.cmd("tp @a " + (x + 0.5) + " -60 0.5");
			this.ctx.waitTicks(5);
			this.open(x, 3);
			this.close();
		}
		var groups = dev.meanwhile.core.Group.of(MeanwhileClient.tracker.jobs());
		this.check("five furnaces make one line", groups.size() == 1 && groups.getFirst().count() == 320);
		this.cmd("tp @a 0.5 -60 60");
		this.ctx.waitTicks(10);
		this.ctx.runOnClient(client -> client.setScreen(new ListScreen(null)));
		this.ctx.runOnClient(client -> hover(client, 0));
		this.ctx.getInput().setCursorPos(this.pointer[0], this.pointer[1]);
		this.ctx.waitTicks(3);
		this.ctx.takeScreenshot("row-hover");
		this.ctx.runOnClient(client -> client.setScreen(null));
	}

	private void cropsByHand() {
		this.reset();
		this.cmd("fill -1 -61 1 1 -61 2 farmland[moisture=7]");
		this.cmd("item replace entity @a hotbar.0 with minecraft:wheat_seeds 64");
		this.cmd("tp @a 0.5 -60 -0.5");
		this.ctx.waitTicks(10);
		for (int x = -1; x <= 1; x++) {
			for (int z = 1; z <= 2; z++) {
				this.look(x + 0.5, -61 + 0.9, z + 0.5);
				this.ctx.getInput().pressKey(o -> o.keyUse);
				this.ctx.waitTicks(5);
			}
		}
		Job field = this.field();
		this.check("planting makes a field of " + (field == null ? 0 : field.plants.size()), field != null && field.plants.size() == 6);
		this.cmd("fill -1 -60 1 1 -60 2 wheat[age=4]");
		this.ctx.waitTicks(25);
		this.check("growth is read from the plants", this.field().progress() > 0.5F && this.field().status == Status.RUNNING);
		this.cmd("fill -1 -60 1 1 -60 2 wheat[age=7]");
		this.ctx.waitTicks(25);
		this.check("ripe field is ready", this.field().status == Status.DONE);
		this.cmd("fill -1 -60 1 1 -60 2 air");
		this.ctx.waitTicks(25);
		this.check("harvested field goes away", this.field() == null);
	}

	private void trackField() {
		this.reset();
		this.cmd("fill -4 -61 2 4 -61 9 farmland[moisture=7]");
		this.cmd("fill -4 -60 2 4 -60 9 carrots[age=3]");
		this.cmd("fill 0 -60 2 0 -60 9 air");
		this.cmd("fill 0 -61 2 0 -61 9 water");
		this.ctx.waitTicks(10);
		this.look(1.5, -59.9, 2.5);
		this.ctx.waitTicks(3);
		this.ctx.runOnClient(client -> MeanwhileClient.tracker.trackLookedAt(client));
		this.check("existing field is found across water (" + (this.field() == null ? 0 : this.field().plants.size()) + ")",
			this.field() != null && this.field().plants.size() == 64);
	}

	private void waypoints() {
		this.reset();
		String[][] what = {{"-4", "4", "raw_iron", "64", "8"}, {"0", "5", "raw_gold", "1", "1"}, {"4", "4", "beef", "32", "1"}};
		for (String[] w : what) {
			int x = Integer.parseInt(w[0]);
			int z = Integer.parseInt(w[1]);
			this.cmd("tp @a " + (x + 0.5) + " -60 " + (z - 1.5));
			this.ctx.waitTicks(5);
			this.block(x, z, "furnace");
			this.fill(x, z, w[2], Integer.parseInt(w[3]), "coal", Integer.parseInt(w[4]));
			this.open(x, z);
			this.close();
		}
		this.cmd("fill -6 -60 2 6 -58 2 stone");
		this.cmd("tp @a 0.5 -60 -12");
		this.ctx.waitTicks(200);
		this.look(0.5, -58.6, 5.5);
		this.ctx.waitTicks(3);
		this.ctx.takeScreenshot("waypoints");
		this.look(0.5, -58.6, -40);
		this.ctx.waitTicks(3);
		this.ctx.takeScreenshot("waypoints-behind");
		this.cmd("fill -6 -60 2 6 -58 2 air");
		this.cmd("tp @a -1.5 -60 0.5");
		this.ctx.waitTicks(5);
		this.look(-3.5, -58.6, 4.5);
		this.ctx.waitTicks(3);
		this.ctx.takeScreenshot("waypoints-near");
	}

	/** A busy base, for looking at. */
	private void pictures() {
		this.cmd("setblock -2 -60 1 furnace");
		this.fill(-2, 1, "raw_iron", 64, "coal", 8);
		this.cmd("setblock 2 -60 1 smoker[facing=north]");
		this.fill(2, 1, "beef", 32, "coal", 1);
		this.cmd("setblock 3 -60 0 brewing_stand");
		this.server.runOnServer(s -> {
			for (int i = 0; i < 3; i++) {
				this.container(3, 0).setItem(i, net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, net.minecraft.world.item.alchemy.Potions.WATER));
			}
			this.container(3, 0).setItem(3, stack("nether_wart", 1));
			this.container(3, 0).setItem(4, stack("blaze_powder", 1));
		});
		this.cmd("setblock -2 -60 -1 blast_furnace");
		this.fill(-2, -1, "raw_gold", 3, "coal", 1);
		for (int[] at : new int[][]{{-2, -1}, {-2, 1}, {2, 1}, {3, 0}}) {
			this.open(at[0], at[1]);
			this.close();
		}
		this.look(0.5, -60, 8);
		this.ctx.waitTicks(290);
		this.look(0.5, -60, 8);
		this.ctx.waitTicks(3);
		this.ctx.takeScreenshot("busy");
		this.ctx.getInput().pressKey(MeanwhileClient.OPEN);
		this.ctx.waitForScreen(ListScreen.class);
		this.ctx.waitTicks(3);
		this.ctx.takeScreenshot("list");
		this.ctx.runOnClient(client -> hover(client, 2));
		this.ctx.getInput().setCursorPos(this.pointer[0], this.pointer[1]);
		this.ctx.waitTicks(3);
		this.ctx.takeScreenshot("hover");
		this.ctx.runOnClient(client -> hover(client, -1));
		this.ctx.getInput().setCursorPos(this.pointer[0], this.pointer[1]);
		this.ctx.runOnClient(client -> client.setScreen(new SettingsScreen(client.screen)));
		this.ctx.waitTicks(3);
		this.ctx.takeScreenshot("settings");
		for (String language : List.of("bg_bg", "ru_ru")) {
			this.language(language);
			this.ctx.runOnClient(client -> client.setScreen(new ListScreen(null)));
			this.ctx.waitTicks(3);
			this.ctx.takeScreenshot("list-" + language);
			this.ctx.runOnClient(client -> client.setScreen(new SettingsScreen(null)));
			this.ctx.waitTicks(3);
			this.ctx.takeScreenshot("settings-" + language);
			this.ctx.runOnClient(client -> client.setScreen(null));
			this.ctx.waitTicks(3);
			this.ctx.takeScreenshot("busy-" + language);
		}
		this.language("en_us");
		this.ctx.runOnClient(client -> client.setScreen(null));
		this.ctx.runOnClient(client -> MeanwhileClient.tracker.remove(List.copyOf(MeanwhileClient.tracker.jobs())));
		this.ctx.runOnClient(client -> client.setScreen(new ListScreen(null)));
		this.ctx.waitTicks(3);
		this.ctx.takeScreenshot("empty");
		this.ctx.runOnClient(client -> client.setScreen(null));
	}

	/** Puts the mouse over a line of the list, or in the corner. */
	private void hover(net.minecraft.client.Minecraft client, int line) {
		var window = client.getWindow();
		double scale = (double) window.getScreenWidth() / window.getGuiScaledWidth();
		this.pointer = line < 0 ? new double[]{1, 1} : new double[]{(window.getGuiScaledWidth() / 2.0 - 110) * scale, (33 + 4 + 22 * line + 11) * scale};
	}

	private double[] pointer = {1, 1};

	private void language(String code) {
		var reload = this.ctx.computeOnClient(client -> {
			client.getLanguageManager().setSelected(code);
			return client.reloadResourcePacks();
		});
		this.ctx.waitFor(client -> reload.isDone() && client.getOverlay() == null, 2400);
		this.ctx.waitTicks(5);
	}

	// ---- helpers

	/** Waits for the furnace to really finish and compares that moment with the mod's. */
	private void endsWithTheRealThing(String name, int x, int z, int items) {
		this.endsWithTheRealThing(name, x, z, items, 3);
	}

	private void endsWithTheRealThing(String name, int x, int z, int items, int slack) {
		int real = 0;
		int mod = 0;
		for (int t = 1; t < 4000 && (real == 0 || mod == 0); t++) {
			this.ctx.waitTick();
			if (real == 0 && this.server.computeOnServer(s -> this.container(x, z).getItem(2).getCount()) >= items) {
				real = t;
			}
			if (mod == 0 && this.job(x, z) != null && this.job(x, z).finished()) {
				mod = t;
			}
		}
		this.check(name + ": game finished at tick " + real + ", mod said " + mod, real > 0 && mod > 0 && Math.abs(real - mod) <= slack);
	}

	/** Ticks of cooking done so far. */
	private int cooked(int x, int z) {
		return this.server.computeOnServer(s -> {
			var tag = ((net.minecraft.world.level.block.entity.BlockEntity) this.container(x, z)).saveWithoutMetadata(s.registryAccess());
			return this.container(x, z).getItem(2).getCount() * 200 + tag.getIntOr("cooking_time_spent", 0);
		});
	}

	private void reset() {
		this.cmd("effect clear @a minecraft:levitation");
		this.cmd("tp @a 0.5 -60 0.5");
		this.link.waitForChunksDownload();
		this.cmd("fill -6 -60 -6 6 -57 12 air");
		this.cmd("fill -6 -61 -6 6 -61 12 grass_block");
		this.cmd("clear @a");
		this.ctx.waitTicks(10);
		this.ctx.runOnClient(client -> MeanwhileClient.tracker.remove(List.copyOf(MeanwhileClient.tracker.jobs())));
	}

	private void block(int x, int z, String name) {
		this.cmd("setblock " + x + " -60 " + z + " minecraft:" + name);
		this.ctx.waitTicks(3);
	}

	private void fill(int x, int z, String input, int count, String fuel, int fuelCount) {
		this.server.runOnServer(s -> {
			this.container(x, z).setItem(1, stack(fuel, fuelCount));
			this.container(x, z).setItem(0, stack(input, count));
		});
	}

	private static ItemStack stack(String id, int count) {
		return new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id)), count);
	}

	private Container container(int x, int z) {
		return (Container) this.overworld.getBlockEntity(new BlockPos(x, -60, z));
	}

	private void look(double x, double y, double z) {
		this.ctx.runOnClient(client -> client.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new net.minecraft.world.phys.Vec3(x, y, z)));
		this.ctx.waitTicks(2);
	}

	private void open(int x, int z) {
		this.look(x + 0.5, -59.6, z + 0.5);
		this.ctx.getInput().pressKey(o -> o.keyUse);
		this.ctx.waitFor(client -> client.player.containerMenu != client.player.inventoryMenu, 100);
		this.ctx.waitTicks(5);
	}

	private void close() {
		this.ctx.runOnClient(client -> client.player.closeContainer());
		this.ctx.waitTicks(2);
	}

	private Job job(int x, int z) {
		return this.ctx.computeOnClient(client -> MeanwhileClient.tracker.jobs().stream()
			.filter(j -> j.kind != Job.Kind.CROPS && j.x == x && j.z == z).findFirst().orElse(null));
	}

	private Job field() {
		return this.ctx.computeOnClient(client -> MeanwhileClient.tracker.jobs().stream()
			.filter(j -> j.kind == Job.Kind.CROPS).findFirst().orElse(null));
	}

	private void cmd(String command) {
		this.server.runCommand(command);
	}

	private void check(String what, boolean ok) {
		System.out.println("MEANWHILE " + (ok ? "ok   " : "FAIL ") + what);
		if (!ok) {
			this.ctx.takeScreenshot("failure");
			throw new AssertionError(what);
		}
		this.passed++;
	}
}
