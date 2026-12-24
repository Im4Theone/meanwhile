package dev.meanwhile.client;

import dev.meanwhile.core.Group;
import dev.meanwhile.core.Job;
import dev.meanwhile.core.Times;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Turns jobs into words. */
final class Names {
	static final int WHITE = 0xFFFFFFFF;
	static final int GREY = 0xFFA8A8A8;
	static final int GREEN = 0xFF80E27E;
	static final int AMBER = 0xFFFFC04D;
	private static final String[] DIRECTIONS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

	private Names() {
	}

	static ItemStack stack(String id) {
		Identifier key = Identifier.tryParse(id);
		return key == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(key));
	}

	static Component item(String id) {
		return stack(id).getHoverName();
	}

	static Component title(Group group) {
		Job job = group.first();
		return switch (job.kind) {
			case BREWING -> Component.translatable("meanwhile.title.potions", group.count(), item(job.item));
			case CROPS -> item(job.item);
			case FURNACE -> Component.translatable("meanwhile.title.items", item(job.item), group.count());
		};
	}

	static Component status(Group group) {
		Job job = group.first();
		if (job.kind == Job.Kind.CROPS) {
			int percent = (int) (job.progress() * 100);
			return job.status == Job.Status.DONE ? Component.translatable("meanwhile.status.ripe", job.ripe, job.count)
				: job.status == Job.Status.PAUSED ? Component.translatable("meanwhile.status.paused", percent + "%")
				: Component.literal(percent + "%");
		}
		return switch (job.status) {
			case RUNNING -> Component.literal(Times.clock(group.slowest().remaining));
			case PAUSED -> Component.translatable("meanwhile.status.paused", Times.clock(group.slowest().remaining));
			case DONE -> Component.translatable("meanwhile.status.ready");
			case NO_FUEL -> Component.translatable("meanwhile.status.no_fuel", group.left());
			case OUTPUT_FULL -> Component.translatable("meanwhile.status.full", group.left());
			case STOPPED -> Component.translatable("meanwhile.status.stopped");
		};
	}

	static int color(Job job) {
		return job.status == Job.Status.DONE ? GREEN : job.needsHelp() ? AMBER : job.status == Job.Status.PAUSED ? GREY : WHITE;
	}

	/** True for a running job that will stop early, so the player can fix it before walking off. */
	static boolean willStopEarly(Job job) {
		return !job.finished() && job.left > 0;
	}

	static boolean isHere(Minecraft client, Job job) {
		return client.level != null && client.player != null && Tracker.dimension(client.level).equals(job.dimension)
			&& Math.hypot(job.x + 0.5 - client.player.getX(), job.z + 0.5 - client.player.getZ()) < 8;
	}

	static Component place(Minecraft client, Job job) {
		if (client.level == null || client.player == null) {
			return Component.empty();
		}
		if (!Tracker.dimension(client.level).equals(job.dimension)) {
			return Component.translatableWithFallback("meanwhile.dimension." + job.dimension.replace(':', '.'), job.dimension);
		}
		double dx = job.x + 0.5 - client.player.getX();
		double dz = job.z + 0.5 - client.player.getZ();
		int distance = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
		return Component.translatable("meanwhile.place.away", distance, Component.translatable("meanwhile.direction." + DIRECTIONS[Times.direction(dx, dz)]));
	}

	static Component block(Job job, int stations) {
		Identifier key = Identifier.tryParse(job.block);
		Component name = key == null ? Component.empty() : BuiltInRegistries.BLOCK.getValue(key).getName();
		if (job.kind == Job.Kind.CROPS) {
			return Component.translatable("meanwhile.plants", job.count);
		}
		return stations > 1 ? Component.translatable("meanwhile.stations", name, stations) : name;
	}
}
