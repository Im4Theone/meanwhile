package dev.meanwhile.client;

import dev.meanwhile.core.FurnaceSim;
import dev.meanwhile.core.Group;
import dev.meanwhile.core.Job;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** The whole mod in one place: a line for everything that is running, with the details on hover. */
public final class ListScreen extends Screen {
	private static final int LINE = 22;
	private final @Nullable Screen parent;
	private HeaderAndFooterLayout layout;
	private JobList list;
	private boolean clearShown;

	public ListScreen(@Nullable Screen parent) {
		super(Component.translatable("meanwhile.screen.title"));
		this.parent = parent;
	}

	private static boolean anyFinished() {
		return MeanwhileClient.tracker.jobs().stream().anyMatch(Job::finished);
	}

	@Override
	protected void init() {
		this.layout = new HeaderAndFooterLayout(this);
		this.layout.addTitleHeader(this.title, this.font);
		this.list = this.layout.addToContents(new JobList(this.minecraft));

		// Buttons only show up when there is something for them to do.
		boolean crop = MeanwhileClient.tracker.active() && this.minecraft.level != null && this.minecraft.hitResult instanceof BlockHitResult hit
			&& Crops.isCrop(this.minecraft.level.getBlockState(hit.getBlockPos()));
		this.clearShown = anyFinished();
		// Four of them have to fit on the narrowest screen the game allows, which is 320 wide.
		int buttonWidth = this.width >= 420 ? 98 : 74;
		LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(4));
		if (crop) {
			footer.addChild(Button.builder(Component.translatable("meanwhile.screen.track"), b -> {
				this.onClose();
				MeanwhileClient.tracker.trackLookedAt(this.minecraft);
			}).width(buttonWidth).build());
		}
		if (this.clearShown) {
			footer.addChild(Button.builder(Component.translatable("meanwhile.screen.clear"),
				b -> MeanwhileClient.tracker.clearFinished()).width(buttonWidth).build());
		}
		footer.addChild(Button.builder(Component.translatable("meanwhile.screen.settings"),
			b -> this.minecraft.setScreen(new SettingsScreen(this))).width(buttonWidth).build());
		footer.addChild(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).width(buttonWidth).build());

		this.layout.visitWidgets(this::addRenderableWidget);
		this.repositionElements();
		this.list.refresh();
	}

	@Override
	protected void repositionElements() {
		this.layout.arrangeElements();
		this.list.updateSize(this.width, this.layout);
	}

	@Override
	public void resize(int width, int height) {
		this.width = width;
		this.height = height;
		this.rebuildWidgets();
	}

	@Override
	public void tick() {
		if (this.clearShown != anyFinished()) {
			this.rebuildWidgets();
		} else {
			this.list.refresh();
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		if (this.list.children().isEmpty()) {
			int middle = this.layout.getHeaderHeight() + this.layout.getContentHeight() / 2;
			graphics.drawCenteredString(this.font, Component.translatable("meanwhile.screen.empty"), this.width / 2, middle - 10, Names.WHITE);
			graphics.drawCenteredString(this.font, Component.translatable(
				MeanwhileClient.tracker.active() ? "meanwhile.screen.empty.hint" : "meanwhile.screen.empty.server"), this.width / 2, middle + 3, Names.GREY);
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (MeanwhileClient.OPEN.matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		this.minecraft.setScreen(this.parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false; // timers would freeze in front of the player otherwise
	}

	private static final class JobList extends ContainerObjectSelectionList<Row> {
		private List<Job> shown = List.of();

		JobList(Minecraft client) {
			super(client, 0, 0, 0, LINE);
			this.centerListVertically = false;
		}

		/** Rebuilds the lines only when jobs came, went or moved between them, so focus and scrolling survive. */
		void refresh() {
			List<Group> groups = Group.of(MeanwhileClient.tracker.jobs());
			List<Job> order = new ArrayList<>();
			for (Group group : groups) {
				order.addAll(group.jobs);
			}
			if (order.equals(this.shown) && groups.size() == this.children().size()) {
				for (int i = 0; i < groups.size(); i++) {
					this.children().get(i).group = groups.get(i);
				}
				return;
			}
			this.shown = order;
			double scroll = this.scrollAmount();
			this.replaceEntries(groups.stream().map(group -> new Row(this.minecraft, group, this)).toList());
			this.setScrollAmount(scroll);
		}

		@Override
		public int getRowWidth() {
			return Math.min(270, this.width - 40);
		}
	}

	private static final class Row extends ContainerObjectSelectionList.Entry<Row> {
		private final Minecraft client;
		private final Button remove;
		private Group group;

		Row(Minecraft client, Group group, JobList list) {
			this.client = client;
			this.group = group;
			this.remove = Button.builder(Component.literal("×"), b -> {
				MeanwhileClient.tracker.remove(List.copyOf(this.group.jobs));
				list.refresh();
			}).size(14, 14).createNarration(text -> Component.translatable("meanwhile.screen.remove.narration", Names.title(this.group))).build();
		}

		@Override
		public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float delta) {
			Font font = this.client.font;
			Job job = this.group.first();
			int x = this.getContentX();
			int y = this.getContentY();
			if (hovered) {
				graphics.fill(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight(), 0x20FFFFFF);
			}
			graphics.renderFakeItem(Names.stack(job.item), x + 2, y + 1);

			Component status = Names.status(this.group);
			int right = this.getContentRight() - 20;
			boolean early = Names.willStopEarly(job) && job.status == Job.Status.RUNNING;
			graphics.drawString(font, status, right - font.width(status), y + 5, early ? Names.AMBER : Names.color(job));

			Component title = Names.title(this.group);
			int room = right - font.width(status) - 8 - (x + 24);
			int color = job.status == Job.Status.PAUSED ? Names.GREY : Names.WHITE;
			if (font.width(title) <= room) {
				graphics.drawString(font, title, x + 24, y + 5, color);
			} else {
				graphics.drawString(font, font.plainSubstrByWidth(title.getString(), room - font.width("...")) + "...", x + 24, y + 5, color);
			}

			// The button is always there for the keyboard, but only drawn on the line that is being used.
			this.remove.setPosition(this.getContentRight() - 15, y + 2);
			if (hovered || this.remove.isFocused()) {
				this.remove.render(graphics, mouseX, mouseY, delta);
			}
			if (hovered) {
				// Details stay away from the right half, so they never cover the time.
				if (this.remove.isMouseOver(mouseX, mouseY)) {
					graphics.setComponentTooltipForNextFrame(font, List.of(Component.translatable("meanwhile.screen.remove")), mouseX, mouseY);
				} else if (mouseX < x + 24 + Math.min(room, font.width(title))) {
					graphics.setComponentTooltipForNextFrame(font, this.details(title), mouseX, mouseY);
				}
			}
		}

		private List<Component> details(Component title) {
			Job job = this.group.first();
			List<Component> lines = new ArrayList<>();
			lines.add(title);
			lines.add(Names.block(job, this.group.jobs.size()).copy().withColor(Names.GREY));
			// Furnaces that share a line stand next to each other, so one position is enough.
			lines.add(Component.translatable("meanwhile.coordinates", job.x, job.y, job.z).withColor(Names.GREY));
			if (this.client.level != null && !Tracker.dimension(this.client.level).equals(job.dimension)) {
				lines.add(Names.place(this.client, job).copy().withColor(Names.GREY));
			}
			if (Names.willStopEarly(job)) {
				String key = job.stop == FurnaceSim.Stop.OUTPUT_FULL ? "meanwhile.warn.full" : "meanwhile.warn.fuel";
				lines.add(Component.translatable(key, this.group.left()).withColor(Names.AMBER));
			}
			return lines;
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of(this.remove);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of(this.remove);
		}
	}
}
