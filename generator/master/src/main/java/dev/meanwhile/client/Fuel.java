package dev.meanwhile.client;

//#if MC>=260300
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
//#elseif MC>=12102
import net.minecraft.client.Minecraft;
//#endif
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.item.ItemStack;
//#if MC>=260300
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
//#elseif FABRIC && MC<12102
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
//#elseif NEOFORGE || FORGE && MC<12102
import net.minecraft.world.item.crafting.RecipeType;
//#endif
//#if FORGE && MC<12102
import net.minecraftforge.common.ForgeHooks;
//#endif

/** How long one piece of fuel burns, in ticks. */
final class Fuel {
	//#if MC>=260300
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
	//#endif

	private Fuel() {
	}

	static int burnTime(ItemStack fuel, AbstractFurnaceMenu menu, int litTotal) {
		boolean fast = menu instanceof BlastFurnaceMenu || menu instanceof SmokerMenu;
		//#if MC>=260300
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
		//#elseif NEOFORGE && MC>=12102
		int ticks = Minecraft.getInstance().level == null ? 0 : fuel.getBurnTime(type(menu), Minecraft.getInstance().level.fuelValues());
		return fast ? ticks / 2 : ticks;
		//#elseif NEOFORGE
		int ticks = fuel.isEmpty() ? 0 : fuel.getBurnTime(type(menu));
		return fast ? ticks / 2 : ticks;
		//#elseif FORGE && MC<12102
		int ticks = fuel.isEmpty() ? 0 : ForgeHooks.getBurnTime(fuel, type(menu));
		return fast ? ticks / 2 : ticks;
		//#elseif MC>=12102
		int ticks = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.fuelValues().burnDuration(fuel);
		return fast ? ticks / 2 : ticks;
		//#else
		Integer ticks = fuel.isEmpty() ? null : AbstractFurnaceBlockEntity.getFuel().get(fuel.getItem());
		return ticks == null ? 0 : fast ? ticks / 2 : ticks;
		//#endif
	}

	//#if NEOFORGE && MC<260300 || FORGE && MC<12102
	private static RecipeType<?> type(AbstractFurnaceMenu menu) {
		return menu instanceof BlastFurnaceMenu ? RecipeType.BLASTING : menu instanceof SmokerMenu ? RecipeType.SMOKING : RecipeType.SMELTING;
	}
	//#endif
}
