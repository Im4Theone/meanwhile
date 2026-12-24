package dev.meanwhile.client;

import com.google.gson.reflect.TypeToken;
import dev.meanwhile.core.FurnaceSim;
import dev.meanwhile.core.Job;
import dev.meanwhile.mixin.AbstractFurnaceMenuAccessor;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/** Reads an open furnace or brewing stand and works out what will come out of it, and when. */
final class Stations {
	/**
	 * Burn times in ticks. The game keeps these in data that servers do not send to clients, so the defaults are
	 * listed here by the name of that data entry. Fuels that carry a plain number do not need this table.
	 */
	private static final Map<String, Integer> BURN_TIMES = Map.ofEntries(
		Map.entry("time_bamboo", 50), Map.entry("time_wool_slabs", 50), Map.entry("time_wool_carpets", 67),
		Map.entry("time_dry_plants", 100), Map.entry("time_wood_items_extra_small", 100), Map.entry("time_wool", 100),
		Map.entry("time_wood_slabs", 150), Map.entry("time_wood_items_large", 200), Map.entry("time_roots", 300),
		Map.entry("time_wood_blocks", 300), Map.entry("time_wood_items_small", 300), Map.entry("time_hanging_signs", 800),
		Map.entry("time_boats", 1200), Map.entry("time_coal", 1600), Map.entry("time_blaze_rod", 2400),
		Map.entry("time_dried_kelp_block", 4001), Map.entry("time_coal_block", 16000), Map.entry("time_lava_bucket", 20000)
	);
	private static final Map<String, String> RESULTS = loadResults();

	private Stations() {
	}

	private static Map<String, String> loadResults() {
		try (Reader reader = new InputStreamReader(Stations.class.getResourceAsStream("/assets/meanwhile/results.json"), StandardCharsets.UTF_8)) {
			return Config.GSON.fromJson(reader, new TypeToken<Map<String, String>>() { }.getType());
		} catch (Exception e) {
			MeanwhileClient.LOG.warn("Could not read the list of smelting results", e);
			return Map.of();
		}
	}

	private static String id(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	private static String resultOf(String input) {
		String learned = MeanwhileClient.config.learned.get(input);
		if (learned != null) {
			return learned;
		}
		String known = input.startsWith("minecraft:") ? RESULTS.get(input.substring(10)) : null;
		return known == null ? null : "minecraft:" + known;
	}

	static Job furnace(AbstractFurnaceMenu menu) {
		ContainerData data = ((AbstractFurnaceMenuAccessor) menu).meanwhile$data();
		int lit = data.get(0);
		int litTotal = data.get(1);
		int progress = data.get(2);
		int cookTime = data.get(3);
		ItemStack input = menu.getSlot(0).getItem();
		ItemStack fuel = menu.getSlot(1).getItem();
		ItemStack output = menu.getSlot(2).getItem();
		if (input.isEmpty()) {
			return null;
		}
		boolean fast = menu instanceof BlastFurnaceMenu || menu instanceof SmokerMenu;
		String result = resultOf(id(input));
		if (lit <= 0 || cookTime <= 0) {
			// Items may have gone in a moment ago, with the server's answer still on its way. Only trust that for
			// combinations known to work, or the menu could be closed before the job was ever noticed.
			boolean fits = result != null && (output.isEmpty() || id(output).equals(result));
			if (!fits || burnTime(fuel, fast, litTotal) <= 0) {
				return null;
			}
			cookTime = fast ? 100 : 200;
			progress = 0;
			lit = 0;
		} else {
			learn(id(input), output, progress);
			result = resultOf(id(input));
		}

		int max = output.isEmpty() ? 64 : output.getMaxStackSize();
		int room = max - output.getCount();
		FurnaceSim.Outcome outcome = FurnaceSim.run(new FurnaceSim.State(
			input.getCount(), fuel.getCount(), burnTime(fuel, fast, litTotal), lit, progress, cookTime, room));
		if (outcome.cooked() == 0) {
			return null;
		}
		Job job = new Job();
		job.kind = Job.Kind.FURNACE;
		job.item = result == null ? id(input) : result;
		job.count = outcome.cooked() + output.getCount();
		job.left = input.getCount() - outcome.cooked();
		job.total = job.remaining = outcome.ticks();
		job.stop = outcome.stop();
		return job;
	}

	/** If the output slot holds something while this input cooks, that something is what this input turns into. */
	private static void learn(String input, ItemStack output, int progress) {
		if (output.isEmpty() || progress <= 0) {
			return;
		}
		String result = id(output);
		if (!result.equals(resultOf(input))) {
			MeanwhileClient.config.learned.put(input, result);
			MeanwhileClient.config.save();
		}
	}

	private static int burnTime(ItemStack fuel, boolean fast, int litTotal) {
		CookingFuel component = fuel.get(DataComponents.COOKING_FUEL);
		if (component == null) {
			return 0;
		}
		return switch (component.burnTime()) {
			case ResolvableInt.Constant constant -> constant.value();
			case ResolvableInt.Reference reference -> {
				String path = reference.key().identifier().getPath();
				Integer ticks = BURN_TIMES.get(path.substring(path.lastIndexOf('/') + 1));
				yield ticks == null ? litTotal : fast ? ticks / 2 : ticks;
			}
		};
	}

	/** @param settled true if the contents have not changed for a while, so the server had time to react to them */
	static Job brewing(BrewingStandMenu menu, boolean settled) {
		int ticks = menu.getBrewingTicks();
		ItemStack ingredient = menu.getSlot(3).getItem();
		if (ingredient.isEmpty()) {
			return null;
		}
		if (ticks <= 0) {
			boolean bottles = menu.getSlot(0).hasItem() || menu.getSlot(1).hasItem() || menu.getSlot(2).hasItem();
			boolean fuel = menu.getFuel() > 0 || menu.getSlot(4).hasItem();
			if (settled || !bottles || !fuel) {
				return null;
			}
			ticks = 400;
		}
		Job job = new Job();
		job.kind = Job.Kind.BREWING;
		job.item = id(ingredient);
		for (int slot = 0; slot < 3; slot++) {
			job.count += menu.getSlot(slot).hasItem() ? 1 : 0;
		}
		job.remaining = ticks;
		job.total = Math.max(ticks, menu.getTotalBrewingTicks());
		return job;
	}
}
