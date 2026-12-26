package dev.meanwhile.test;

import dev.meanwhile.client.Game;
import dev.meanwhile.client.ListScreen;
import dev.meanwhile.client.MeanwhileClient;
import dev.meanwhile.client.SettingsScreen;
import dev.meanwhile.core.Group;
import dev.meanwhile.core.Job;
//#if FABRIC || NEOFORGE
import dev.meanwhile.test.mixin.MouseAccessor;
//#endif
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Plays the game by itself and compares what the mod says with what really happens. Never part of a release. */
public final class Harness {
	private static final int Y = 200;
	private static volatile int ticks;
	private static final Minecraft MC = Minecraft.getInstance();
	private int bad;
	private int good;

	private static final class Stop extends RuntimeException {
	}

	public static void begin() {
		Thread thread = new Thread(() -> new Harness().main(), "harness");
		thread.setDaemon(true);
		thread.start();
	}

	public static void clientTick() {
		ticks++;
	}

	private void main() {
		try {
			this.enterWorld();
			this.run();
		} catch (Throwable e) {
			this.bad++;
			e.printStackTrace();
			System.out.println("MEANWHILE FAIL crashed: " + e);
			this.shot("crash");
		}
		System.out.println("MEANWHILE DONE good=" + this.good + " bad=" + this.bad);
	}

	private static void sleep(long ms) {
		try {
			Thread.sleep(ms);
		} catch (InterruptedException e) {
			throw new Stop();
		}
	}

	private static <T> T ask(Function<Minecraft, T> question) {
		return MC.submit(() -> question.apply(MC)).join();
	}

	private static void tell(Consumer<Minecraft> order) {
		ask(client -> {
			order.accept(client);
			return 0;
		});
	}

	private static void waitTicks(int count) {
		int end = ticks + count;
		long limit = System.currentTimeMillis() + 120000 + count * 200L;
		while (ticks < end) {
			sleep(5);
			if (System.currentTimeMillis() > limit) {
				throw new IllegalStateException("the game stopped ticking");
			}
		}
	}

	private void check(String what, boolean ok) {
		System.out.println("MEANWHILE " + (ok ? "ok   " : "FAIL ") + what);
		if (ok) {
			this.good++;
		} else {
			this.bad++;
			this.shot("fail" + this.bad);
		}
	}

	/** The script that started the game takes the picture. */
	private void shot(String name) {
		try {
			sleep(400);
			File file = new File("shot-" + name);
			file.createNewFile();
			for (int i = 0; i < 200 && file.exists(); i++) {
				sleep(50);
			}
		} catch (java.io.IOException e) {
			e.printStackTrace();
		}
	}

	// ---- getting into a world

	private static void collect(ContainerEventHandler from, List<AbstractButton> into) {
		for (GuiEventListener child : from.children()) {
			if (child instanceof AbstractButton) {
				into.add((AbstractButton) child);
			} else if (child instanceof ContainerEventHandler) {
				collect((ContainerEventHandler) child, into);
			}
		}
	}

	private static void press(AbstractButton button) {
		//#if MC>=12109
		button.onPress(new net.minecraft.client.input.MouseButtonInfo(0, 0));
		//#else
		button.onPress();
		//#endif
	}

	private void enterWorld() {
		long limit = System.currentTimeMillis() + 420000;
		String last = "";
		while (ask(client -> client.level == null || client.player == null)) {
			if (System.currentTimeMillis() > limit) {
				throw new IllegalStateException("never got into a world, stuck on " + last);
			}
			last = ask(client -> {
				Screen screen = Game.screen();
				if (screen == null) {
					return "loading";
				}
				//#if MC<260200
				if (client.getOverlay() != null) {
					return "loading";
				}
				//#endif
				List<AbstractButton> buttons = new ArrayList<>();
				collect(screen, buttons);
				for (String wanted : new String[]{"Create New World", "Singleplayer", "Proceed", "I know what I'm doing!", "Continue", "Yes"}) {
					for (AbstractButton button : buttons) {
						if (button.active && button.getMessage().getString().equals(wanted)) {
							press(button);
							return screen.getClass().getSimpleName() + ": " + wanted;
						}
					}
				}
				return screen.getClass().getSimpleName();
			});
			sleep(700);
		}
		waitTicks(40);
		for (int i = 0; i < 100 && ask(client -> Game.screen() != null); i++) {
			sleep(200);
		}
		this.check("the mod is on in singleplayer", MeanwhileClient.tracker.active());
	}

	// ---- helpers in the world

	private static MinecraftServer server() {
		return MC.getSingleplayerServer();
	}

	private static <T> T onServer(Function<MinecraftServer, T> question) {
		return server().submit(() -> question.apply(server())).join();
	}

	private static void cmd(String command) {
		onServer(s -> {
			//#if MC>=11900
			s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), command);
			//#else
			s.getCommands().performCommand(s.createCommandSourceStack(), command);
			//#endif
			return 0;
		});
	}

	private static Container container(MinecraftServer s, int x, int z) {
		return (Container) s.overworld().getBlockEntity(new BlockPos(x, Y, z));
	}

	private static ItemStack stack(String item, int count) {
		return new ItemStack(Game.item("minecraft:" + item), count);
	}

	private static void block(int x, int z, String name) {
		// Putting a furnace on a furnace keeps the old one's fire but not its looks, so clear the place first.
		cmd("setblock " + x + " " + Y + " " + z + " minecraft:air");
		cmd("setblock " + x + " " + Y + " " + z + " minecraft:" + name);
		waitTicks(3);
	}

	private static void fill(int x, int z, String input, int count, String fuel, int fuelCount) {
		onServer(s -> {
			container(s, x, z).setItem(1, stack(fuel, fuelCount));
			container(s, x, z).setItem(0, stack(input, count));
			return 0;
		});
	}

	private static void look(double x, double y, double z) {
		tell(client -> client.player.lookAt(EntityAnchorArgument.Anchor.EYES, new Vec3(x, y, z)));
		waitTicks(2);
	}

	private static void use(BlockPos pos, Direction side) {
		tell(client -> {
			BlockHitResult hit = new BlockHitResult(new Vec3(pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5), side, pos, false);
			//#if MC>=11900
			client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
			//#else
			client.gameMode.useItemOn(client.player, client.level, InteractionHand.MAIN_HAND, hit);
			//#endif
		});
	}

	private static void openAndClose(int x, int z) {
		look(x + 0.5, Y + 0.5, z + 0.5);
		use(new BlockPos(x, Y, z), Direction.NORTH);
		for (int i = 0; i < 100 && ask(client -> client.player.containerMenu == client.player.inventoryMenu); i++) {
			waitTicks(1);
			if (i % 20 == 19) {
				use(new BlockPos(x, Y, z), Direction.NORTH);
			}
		}
		waitTicks(5);
		System.out.println("TRACE open " + ask(client -> client.player.containerMenu.getClass().getSimpleName() + " " + client.player.containerMenu.getItems()
			+ " screen " + Game.screen() + " at " + client.player.position() + " jobs " + MeanwhileClient.tracker.jobs().size()) + " tick " + ticks);
		tell(client -> client.player.closeContainer());
		waitTicks(2);
	}

	private static Job job(int x, int z) {
		return ask(client -> MeanwhileClient.tracker.jobs().stream()
			.filter(j -> j.kind != Job.Kind.CROPS && j.x == x && j.z == z).findFirst().orElse(null));
	}

	private static Job field() {
		return ask(client -> MeanwhileClient.tracker.jobs().stream().filter(j -> j.kind == Job.Kind.CROPS).findFirst().orElse(null));
	}

	private static void hold(String item, int count) {
		//#if MC>=11700
		cmd("item replace entity @a hotbar.0 with minecraft:" + item + " " + count);
		//#else
		cmd("replaceitem entity @a hotbar.0 minecraft:" + item + " " + count);
		//#endif
	}

	private static boolean floorThere() {
		BlockPos floor = new BlockPos(0, Y - 1, 0);
		return onServer(m -> m.overworld().getBlockState(floor).is(net.minecraft.world.level.block.Blocks.SMOOTH_STONE))
			&& ask(client -> client.level.getBlockState(floor).is(net.minecraft.world.level.block.Blocks.SMOOTH_STONE)
				&& client.player.getY() > Y - 0.5 && client.player.getY() < Y + 0.5 && Math.abs(client.player.getX()) < 2);
	}

	private static void reset() {
		cmd("effect give @a minecraft:resistance 9999 5 true");
		cmd("gamemode spectator @a");
		// The place may still be loading, and then neither the floor nor the player stay where they are put.
		for (int i = 0; i < 120; i++) {
			cmd("tp @a 0.5 " + Y + " 0.5");
			cmd("fill -8 " + (Y - 1) + " -14 8 " + (Y - 1) + " 12 minecraft:smooth_stone");
			cmd("fill -8 " + Y + " -14 8 " + (Y + 3) + " 12 minecraft:air");
			waitTicks(8);
			if (floorThere()) {
				break;
			}
		}
		cmd("effect clear @a");
		cmd("tp @a 0.5 " + Y + " 0.5");
		cmd("gamemode survival @a");
		cmd("effect give @a minecraft:resistance 9999 5 true");
		waitTicks(8);
		tell(client -> MeanwhileClient.tracker.remove(new ArrayList<>(MeanwhileClient.tracker.jobs())));
	}

	private static void remember(int x, int z) {
		openAndClose(x, z);
	}

	private void endsTogether(String name, int x, int z, int items) {
		int real = 0;
		int mod = 0;
		int start = ticks;
		while (ticks - start < 1500 && (real == 0 || mod == 0)) {
			waitTicks(1);
			if (real == 0 && onServer(s -> container(s, x, z).getItem(2).getCount()) >= items) {
				real = ticks - start;
			}
			Job job = job(x, z);
			if (mod == 0 && job != null && job.finished()) {
				mod = ticks - start;
			}
		}
		this.check(name + ": game finished at tick " + real + ", mod said " + mod, real > 0 && mod > 0 && Math.abs(real - mod) <= 6);
	}

	private static void mouse(double x, double y) {
		tell(client -> {
			double scale = (double) client.getWindow().getScreenWidth() / client.getWindow().getGuiScaledWidth();
			//#if FABRIC || NEOFORGE
			((MouseAccessor) client.mouseHandler).test$x(x * scale);
			((MouseAccessor) client.mouseHandler).test$y(y * scale);
			//#else
			try {
				//#if MC<12005
				// The fields have other names in a player's game, so go by what they do.
				double[] values = {x * scale + 0.001, y * scale + 0.002};
				for (int i = 0; i < 2; i++) {
					for (java.lang.reflect.Field field : net.minecraft.client.MouseHandler.class.getDeclaredFields()) {
						if (field.getType() == double.class && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
							field.setAccessible(true);
							double before = field.getDouble(client.mouseHandler);
							field.setDouble(client.mouseHandler, values[i]);
							if ((i == 0 ? client.mouseHandler.xpos() : client.mouseHandler.ypos()) == values[i]) {
								break;
							}
							field.setDouble(client.mouseHandler, before);
						}
					}
				}
				//#else
				String[] names = {"xpos", "ypos"};
				double[] values = {x * scale, y * scale};
				for (int i = 0; i < 2; i++) {
					java.lang.reflect.Field field = net.minecraft.client.MouseHandler.class.getDeclaredField(names[i]);
					field.setAccessible(true);
					field.setDouble(client.mouseHandler, values[i]);
				}
				//#endif
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
			//#endif
		});
		sleep(200);
	}

	private static ItemStack water() {
		//#if MC>=12005
		return net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, Potions.WATER);
		//#else
		return net.minecraft.world.item.alchemy.PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
		//#endif
	}

	private static void brew(int x, int z) {
		block(x, z, "brewing_stand");
		onServer(s -> {
			Container stand = container(s, x, z);
			for (int i = 0; i < 3; i++) {
				stand.setItem(i, water());
			}
			stand.setItem(3, stack("nether_wart", 1));
			stand.setItem(4, stack("blaze_powder", 1));
			return 0;
		});
	}

	// ---- the tests

	private void run() {
		cmd("difficulty peaceful");
		cmd("time set 6000");
		cmd("weather clear 999999");
		reset();
		waitTicks(40);

		block(0, 3, "furnace[facing=north]");
		fill(0, 3, "iron_ore", 3, "coal", 1);
		remember(0, 3);
		Job job = job(0, 3);
		this.check("furnace is noticed", job != null && job.count == 3 && job.item.equals("minecraft:iron_ingot"));
		this.endsTogether("furnace", 0, 3, 3);
		waitTicks(24);
		look(0.5, Y + 1.4, 3.5);
		this.shot("alert");
		remember(0, 3);
		Job after = job(0, 3);
		this.check("a finished furnace clears when opened", after == null);

		reset();
		block(0, 3, "blast_furnace");
		fill(0, 3, "gold_ore", 4, "oak_planks", 2);
		remember(0, 3);
		job = job(0, 3);
		this.check("fuel shortage is predicted", job != null && job.left == 1);
		this.endsTogether("blast furnace", 0, 3, 3);
		this.check("ends as out of fuel", job(0, 3) != null && job(0, 3).status == Job.Status.NO_FUEL);

		reset();
		brew(0, 3);
		remember(0, 3);
		job = job(0, 3);
		this.check("brewing is noticed", job != null && job.count == 3 && job.kind == Job.Kind.BREWING);
		int real = 0;
		int mod = 0;
		int start = ticks;
		while (ticks - start < 700 && (real == 0 || mod == 0)) {
			waitTicks(1);
			if (real == 0 && onServer(s -> container(s, 0, 3).getItem(3).isEmpty())) {
				real = ticks - start;
			}
			Job now = job(0, 3);
			if (mod == 0 && now != null && now.finished()) {
				mod = ticks - start;
			}
		}
		this.check("brewing: game " + real + ", mod " + mod, real > 0 && mod > 0 && Math.abs(real - mod) <= 6);
		block(0, 3, "air");
		waitTicks(20);
		this.check("breaking a finished stand removes it", job(0, 3) == null);
		fillAgain();
		this.check("a new brew is noticed", job(0, 3) != null);
		block(0, 3, "air");
		waitTicks(20);
		this.check("breaking a running stand removes it", job(0, 3) == null);

		this.distance();
		this.crops();
		this.pictures();
		this.rejoin();
	}

	/** Puts new potions on, so there is a running job to lose. */
	private static void fillAgain() {
		block(0, 3, "air");
		waitTicks(20);
		brew(0, 3);
		remember(0, 3);
	}

	private void distance() {
		// Around the edge of what runs, and very far away. The start of the world is always kept running by old versions.
		int edge = onServer(m -> m.getPlayerList().getViewDistance());
		boolean stopped = false;
		for (int chunks : new int[]{60, edge + 1, edge + 2, 61}) {
			if (chunks == edge + 1) {
				cmd("setworldspawn 6000 100 6000");
			}
			reset();
			block(0, 3, "smoker");
			fill(0, 3, "beef", 40, "coal", 8);
			remember(0, 3);
			if (job(0, 3) == null) {
				System.out.println("TRACE server " + onServer(m -> m.overworld().getBlockState(new BlockPos(0, Y, 3)) + " " + container(m, 0, 3).getItem(0) + " " + container(m, 0, 3).getItem(1)
					+ " " + container(m, 0, 3).getItem(2)));
				remember(0, 3);
				System.out.println("TRACE second try " + (job(0, 3) != null));
				this.check(chunks + " chunks away: the smoker is noticed", false);
				continue;
			}
			cmd("gamemode spectator @a"); // stays in the air
			cmd("tp @a " + (chunks * 16 + 8) + " " + (Y + 20) + " 0.5");
			waitTicks(160);
			int cookedBefore = onServer(s -> container(s, 0, 3).getItem(2).getCount());
			int modBefore = job(0, 3).remaining;
			waitTicks(300);
			int cooked = onServer(s -> container(s, 0, 3).getItem(2).getCount()) - cookedBefore;
			int moved = modBefore - job(0, 3).remaining;
			this.check(chunks + " chunks away: game cooked " + cooked + ", mod counted " + moved / 100.0 + " (" + job(0, 3).status + ")",
				Math.abs(cooked - moved / 100.0) <= 1.1 && (cooked == 0) == (moved < 20));
			stopped |= job(0, 3).status == Job.Status.PAUSED;
		}
		this.check("a furnace that is too far away is shown as paused", stopped);
	}

	private void crops() {
		reset();
		cmd("fill -1 " + (Y - 1) + " 2 1 " + (Y - 1) + " 3 minecraft:farmland[moisture=7]");
		hold("wheat_seeds", 64);
		waitTicks(10);
		for (int x = -1; x <= 1; x++) {
			for (int z = 2; z <= 3; z++) {
				look(x + 0.5, Y, z + 0.5);
				use(new BlockPos(x, Y - 1, z), Direction.UP);
				waitTicks(5);
			}
		}
		Job field = field();
		int planted = onServer(m -> {
			int count = 0;
			for (int x = -1; x <= 1; x++) {
				for (int z = 2; z <= 3; z++) {
					count += m.overworld().getBlockState(new BlockPos(x, Y, z)).is(net.minecraft.world.level.block.Blocks.WHEAT) ? 1 : 0;
				}
			}
			return count;
		});
		this.check("planted " + planted + ", mod found a field of " + (field == null ? 0 : field.plants.size()),
			planted >= 3 && field != null && field.plants.size() == planted);
		cmd("fill -1 " + Y + " 2 1 " + Y + " 3 minecraft:wheat[age=7]");
		waitTicks(25);
		this.check("a ripe field is ready", field() != null && field().status == Job.Status.DONE);
		cmd("fill -1 " + Y + " 2 1 " + Y + " 3 minecraft:air");
		waitTicks(25);
		this.check("a harvested field goes away", field() == null);

		reset();
		cmd("fill -4 " + (Y - 1) + " 2 4 " + (Y - 1) + " 9 minecraft:farmland[moisture=7]");
		cmd("fill -4 " + Y + " 2 4 " + Y + " 9 minecraft:carrots[age=3]");
		cmd("fill 0 " + Y + " 2 0 " + Y + " 9 minecraft:air");
		waitTicks(10);
		tell(client -> {
			client.hitResult = new BlockHitResult(new Vec3(1.5, Y, 2.5), Direction.UP, new BlockPos(1, Y, 2), false);
			MeanwhileClient.tracker.trackLookedAt(client);
		});
		field = field();
		this.check("a field that was there is found: " + (field == null ? 0 : field.plants.size()), field != null && field.plants.size() == 64);
	}

	private void pictures() {
		String[] stations = {"furnace", "furnace", "blast_furnace", "smoker"};
		String[] inputs = {"iron_ore", "iron_ore", "gold_ore", "beef"};
		int[] counts = {64, 64, 2, 12};
		for (int i = 0; i < 4; i++) {
			int x = i - 2;
			block(x, 1, "air");
			cmd("setblock " + x + " " + Y + " -4 minecraft:" + stations[i] + "[facing=south]");
			fill(x, -4, inputs[i], counts[i], "coal", 8);
		}
		brew(3, -4);
		cmd("tp @a 0.5 " + Y + " -1.5");
		waitTicks(5);
		for (int x : new int[]{-2, -1, 0, 1, 3}) {
			remember(x, -4);
		}
		waitTicks(230);
		look(0.5, Y + 1.4, -3.5);
		this.shot("waypoint-near");
		cmd("tp @a 6.5 " + Y + " 11.5");
		waitTicks(5);
		look(0.5, Y + 1.4, -3.5);
		this.shot("waypoint-aimed");
		int groups = ask(client -> Group.of(MeanwhileClient.tracker.jobs()).size());
		this.check("lines in the menu: " + groups, groups == 5);
		tell(client -> Game.open(new ListScreen(null)));
		waitTicks(4);
		mouse(1, 1);
		this.shot("menu");
		double middle = ask(client -> client.getWindow().getGuiScaledWidth() / 2.0);
		mouse(middle - 90, 33 + 4 + 22 + 11);
		this.shot("menu-hover");
		tell(client -> Game.open(new SettingsScreen(Game.screen())));
		waitTicks(4);
		mouse(middle - 80, 33 + 6 + 25 + 10);
		sleep(900);
		this.shot("settings");
		tell(client -> Game.screen().onClose());
		waitTicks(2);
		this.check("back from the settings to the menu", ask(client -> Game.screen() instanceof ListScreen));
		mouse(1, 1);
		tell(client -> Game.screen().onClose());
		waitTicks(2);
		this.check("the menu closes", ask(client -> Game.screen() == null));
	}

	private void rejoin() {
		reset();
		block(0, 3, "furnace");
		fill(0, 3, "iron_ore", 10, "coal", 2);
		remember(0, 3);
		int before = job(0, 3).remaining;
		tell(client -> MeanwhileClient.stopping());
		this.check("leaving empties the list", MeanwhileClient.tracker.jobs().isEmpty());
		tell(client -> MeanwhileClient.joined());
		waitTicks(5);
		Job back = job(0, 3);
		this.check("it is back after rejoining", back != null && back.remaining <= before && back.remaining > before - 60);
	}
}
