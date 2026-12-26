package dev.meanwhile.client;

import dev.meanwhile.core.Group;
import dev.meanwhile.core.Job;
import dev.meanwhile.core.Times;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.LanguageMap;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.ItemStack;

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
		return new ItemStack(Game.item(id));
	}

	static ITextComponent item(String id) {
		return stack(id).getHoverName();
	}

	static ITextComponent title(Group group) {
		Job job = group.first();
		switch (job.kind) {
			case BREWING:
				return Text.of("meanwhile.title.potions", group.count(), item(job.item));
			case CROPS:
				return item(job.item);
			default:
				return Text.of("meanwhile.title.items", item(job.item), group.count());
		}
	}

	static ITextComponent status(Group group) {
		Job job = group.first();
		if (job.kind == Job.Kind.CROPS) {
			int percent = (int) (job.progress() * 100);
			return job.status == Job.Status.DONE ? Text.of("meanwhile.status.ripe", job.ripe, job.count)
				: job.status == Job.Status.PAUSED ? Text.of("meanwhile.status.paused", percent + "%")
				: Text.plain(percent + "%");
		}
		switch (job.status) {
			case RUNNING:
				return Text.plain(Times.clock(group.slowest().remaining));
			case PAUSED:
				return Text.of("meanwhile.status.paused", Times.clock(group.slowest().remaining));
			case DONE:
				return Text.of("meanwhile.status.ready");
			case NO_FUEL:
				return Text.of("meanwhile.status.no_fuel", group.left());
			case OUTPUT_FULL:
				return Text.of("meanwhile.status.full", group.left());
			default:
				return Text.of("meanwhile.status.stopped");
		}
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

	static ITextComponent place(Minecraft client, Job job) {
		if (client.level == null || client.player == null) {
			return Text.plain("");
		}
		if (!Tracker.dimension(client.level).equals(job.dimension)) {
			String key = "meanwhile.dimension." + job.dimension.replace(':', '.');
			return LanguageMap.getInstance().has(key) ? Text.of(key) : Text.plain(job.dimension);
		}
		double dx = job.x + 0.5 - client.player.getX();
		double dz = job.z + 0.5 - client.player.getZ();
		int distance = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
		return Text.of("meanwhile.place.away", distance, Text.of("meanwhile.direction." + DIRECTIONS[Times.direction(dx, dz)]));
	}

	static ITextComponent block(Job job, int stations) {
		if (job.kind == Job.Kind.CROPS) {
			return Text.of("meanwhile.plants", job.count);
		}
		ITextComponent name = Game.block(job.block).getName();
		return stations > 1 ? Text.of("meanwhile.stations", name, stations) : name;
	}
}
