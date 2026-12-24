package dev.meanwhile.client;

import dev.meanwhile.core.Group;
import dev.meanwhile.core.Job;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** One sound and one message per batch, so a wall of furnaces does not ring sixteen times. */
final class Alerts {
	private static final int WAIT = 20;
	private final List<Job> pending = new ArrayList<>();
	private int wait;

	void add(Job job) {
		if (this.pending.isEmpty()) {
			this.wait = WAIT;
		}
		this.pending.add(job);
	}

	void clear() {
		this.pending.clear();
	}

	void tick(Minecraft client) {
		if (this.pending.isEmpty() || --this.wait > 0) {
			return;
		}
		// Jobs that were collected or restarted in the meantime are no longer news.
		this.pending.removeIf(job -> !job.finished() || !MeanwhileClient.tracker.jobs().contains(job));
		if (!this.pending.isEmpty()) {
			this.announce(client);
		}
		this.pending.clear();
	}

	private void announce(Minecraft client) {
		boolean trouble = this.pending.stream().allMatch(Job::needsHelp);
		Config config = MeanwhileClient.config;
		if (config.volume > 0) {
			client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), trouble ? 0.6F : 1.2F, config.volume / 100F));
		}
		if (!config.message) {
			return;
		}
		List<Group> groups = Group.of(this.pending);
		Component text;
		if (groups.size() == 1) {
			Group group = groups.getFirst();
			// The waypoint already shows the way.
			boolean marked = config.waypoints && group.first().kind != Job.Kind.CROPS && client.level != null
				&& group.first().dimension.equals(Tracker.dimension(client.level));
			text = marked || Names.isHere(client, group.first())
				? Component.translatable("meanwhile.alert.here", Names.title(group), Names.status(group))
				: Component.translatable("meanwhile.alert.one", Names.title(group), Names.status(group), Names.place(client, group.first()));
		} else {
			text = Component.translatable("meanwhile.alert.many", groups.size());
		}
		client.gui.setOverlayMessage(text.copy().withColor(trouble ? Names.AMBER : Names.GREEN), false);
	}
}
