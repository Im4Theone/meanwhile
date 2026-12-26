package dev.meanwhile.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/** How long one piece of fuel burns, in ticks. */
final class Fuel {
	/**
	 * The game keeps burn times in data that servers do not send to clients, so the defaults are listed here by the
	 * name of that data entry. Fuels that carry a plain number do not need this table.
	 */
	private static final Map<String, Integer> BURN_TIMES = new HashMap<>();

	static {
		Object[] times = {"time_bamboo", 50, "time_wool_slabs", 50, "time_wool_carpets", 67, "time_dry_plants", 100,
			"time_wood_items_extra_small", 100, "time_wool", 100, "time_wood_slabs", 150, "time_wood_items_large", 200,
			"time_roots", 300, "time_wood_blocks", 300, "time_wood_items_small", 300, "time_hanging_signs", 800,
			"time_boats", 1200, "time_coal", 1600, "time_blaze_rod", 2400, "time_dried_kelp_block", 4001,
			"time_coal_block", 16000, "time_lava_bucket", 20000};
		for (int i = 0; i < times.length; i += 2) {
			BURN_TIMES.put((String) times[i], (Integer) times[i + 1]);
		}
	}

	private Fuel() {
	}

	static int burnTime(ItemStack fuel, AbstractFurnaceMenu menu, int litTotal) {
		boolean fast = menu instanceof BlastFurnaceMenu || menu instanceof SmokerMenu;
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

}
