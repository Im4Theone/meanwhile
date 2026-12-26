package dev.meanwhile.client;

//#if MC<12000
import com.mojang.blaze3d.vertex.PoseStack;
//#endif
import dev.meanwhile.core.FurnaceSim;
import dev.meanwhile.core.Group;
import dev.meanwhile.core.Job;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
//#if MC>=260000
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#elseif MC>=12000
import net.minecraft.client.gui.GuiGraphics;
//#endif
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
//#if MC>=11700
import net.minecraft.client.gui.narration.NarratableEntry;
//#endif
import net.minecraft.client.gui.screens.Screen;
//#if MC>=12109
import net.minecraft.client.input.KeyEvent;
//#endif
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;

/** The whole mod in one place: a line for everything that is running, with the details on hover. */
public final class ListScreen extends BaseScreen {
	private static final int LINE = 22;
	private JobList list;
	private boolean clearShown;

	public ListScreen(Screen parent) {
		super(Text.of("meanwhile.screen.title"), parent);
	}

	private static boolean anyFinished() {
		return MeanwhileClient.tracker.jobs().stream().anyMatch(Job::finished);
	}

	@Override
	protected void init() {
		this.list = new JobList(this, this.minecraft, this.width, this.height);
		//#if MC>=11700
		this.addRenderableWidget(this.list);
		//#else
		this.addWidget(this.list);
		//#endif

		// Buttons only show up when there is something for them to do.
		boolean crop = MeanwhileClient.tracker.active() && this.minecraft.level != null && this.minecraft.hitResult instanceof BlockHitResult
			&& Crops.isCrop(this.minecraft.level.getBlockState(((BlockHitResult) this.minecraft.hitResult).getBlockPos()));
		this.clearShown = anyFinished();
		// Four of them have to fit on the narrowest screen the game allows, which is 320 wide.
		int buttonWidth = this.width >= 420 ? 98 : 74;
		int buttons = 2 + (crop ? 1 : 0) + (this.clearShown ? 1 : 0);
		int x = (this.width - buttons * buttonWidth - (buttons - 1) * 4) / 2;
		int y = this.height - FOOTER + 6;
		if (crop) {
			this.put(button(x, y, buttonWidth, 20, Text.of("meanwhile.screen.track"), b -> {
				this.onClose();
				MeanwhileClient.tracker.trackLookedAt(Minecraft.getInstance());
			}));
			x += buttonWidth + 4;
		}
		if (this.clearShown) {
			this.put(button(x, y, buttonWidth, 20, Text.of("meanwhile.screen.clear"), b -> MeanwhileClient.tracker.clearFinished()));
			x += buttonWidth + 4;
		}
		this.put(button(x, y, buttonWidth, 20, Text.of("meanwhile.screen.settings"), b -> Game.open(new SettingsScreen(this))));
		this.put(button(x + buttonWidth + 4, y, buttonWidth, 20, CommonComponents.GUI_DONE, b -> this.onClose()));
		this.list.refresh();
	}

	@Override
	public void tick() {
		if (this.clearShown != anyFinished()) {
			this.rebuild();
		} else {
			this.list.refresh();
		}
	}

	//#if MC<11700
	@Override
	void paintBelow(Draw draw, int mouseX, int mouseY, float delta) {
		this.list.render(draw.to, mouseX, mouseY, delta);
	}
	//#endif

	@Override
	void paint(Draw draw, int mouseX, int mouseY) {
		if (this.list.children().isEmpty()) {
			int middle = HEADER + (this.height - HEADER - FOOTER) / 2;
			draw.centered(Text.of("meanwhile.screen.empty"), this.width / 2, middle - 10, Names.WHITE);
			draw.centered(Text.of(MeanwhileClient.tracker.active() ? "meanwhile.screen.empty.hint" : "meanwhile.screen.empty.server"),
				this.width / 2, middle + 3, Names.GREY);
		}
	}

	//#if MC>=12109
	@Override
	public boolean keyPressed(KeyEvent event) {
		if (MeanwhileClient.OPEN.matches(event)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}
	//#else
	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		if (MeanwhileClient.OPEN.matches(key, scan)) {
			this.onClose();
			return true;
		}
		return super.keyPressed(key, scan, modifiers);
	}
	//#endif

	private static final class JobList extends ContainerObjectSelectionList<Row> {
		private final ListScreen screen;
		private List<Job> shown = Collections.emptyList();

		JobList(ListScreen screen, Minecraft client, int width, int height) {
			//#if MC>=12003
			super(client, width, height - HEADER - FOOTER, HEADER, LINE);
			//#else
			super(client, width, height, HEADER, height - FOOTER, LINE);
			//#endif
			this.screen = screen;
			this.centerListVertically = false;
		}

		private double scrolled() {
			//#if MC>=12104
			return this.scrollAmount();
			//#else
			return this.getScrollAmount();
			//#endif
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
			double scroll = this.scrolled();
			List<Row> rows = new ArrayList<>();
			for (Group group : groups) {
				rows.add(new Row(this.minecraft, group, this));
			}
			this.replaceEntries(rows);
			this.setScrollAmount(scroll);
		}

		@Override
		public int getRowWidth() {
			return Math.min(270, this.width - 40);
		}

		//#if MC<12104
		@Override
		protected int getScrollbarPosition() {
			return this.width / 2 + this.getRowWidth() / 2 + 6;
		}
		//#endif
	}

	private static final class Row extends ContainerObjectSelectionList.Entry<Row> {
		private final Minecraft client;
		private final JobList list;
		private final Button remove;
		private Group group;

		Row(Minecraft client, Group group, JobList list) {
			this.client = client;
			this.group = group;
			this.list = list;
			this.remove = button(0, 0, 14, 14, Text.plain("×"), b -> {
				MeanwhileClient.tracker.remove(new ArrayList<>(this.group.jobs));
				list.refresh();
			});
		}

		//#if MC>=260400
		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			this.paint(new Draw(graphics), this.getX(), this.getY(), this.getWidth(), this.getHeight(), graphics.mouseX(), graphics.mouseY(), hovered, 0);
		}
		//#elseif MC>=260000
		@Override
		public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float delta) {
			this.paint(new Draw(graphics), this.getX(), this.getY(), this.getWidth(), this.getHeight(), mouseX, mouseY, hovered, delta);
		}
		//#elseif MC>=12109
		@Override
		public void renderContent(GuiGraphics graphics, int mouseX, int mouseY, boolean hovered, float delta) {
			this.paint(new Draw(graphics), this.getX(), this.getY(), this.getWidth(), this.getHeight(), mouseX, mouseY, hovered, delta);
		}
		//#elseif MC>=12000
		@Override
		public void render(GuiGraphics graphics, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float delta) {
			this.paint(new Draw(graphics), left - 2, top - 2, width, height + 4, mouseX, mouseY, hovered, delta);
		}
		//#else
		@Override
		public void render(PoseStack pose, int index, int top, int left, int width, int height, int mouseX, int mouseY, boolean hovered, float delta) {
			this.paint(new Draw(pose), left - 2, top - 2, width, height + 4, mouseX, mouseY, hovered, delta);
		}
		//#endif

		/** Draws the line into the box it was given. */
		private void paint(Draw draw, int left, int top, int width, int height, int mouseX, int mouseY, boolean hovered, float delta) {
			Job job = this.group.first();
			int x = left + 2;
			int y = top + 2;
			int end = left + width - 2;
			if (hovered) {
				draw.fill(left, top, left + width, top + height, 0x20FFFFFF);
			}
			draw.item(Names.stack(job.item), x + 2, y + 1, 16);

			Component status = Names.status(this.group);
			int right = end - 20;
			boolean early = Names.willStopEarly(job) && job.status == Job.Status.RUNNING;
			draw.text(status, right - Draw.width(status), y + 5, early ? Names.AMBER : Names.color(job));

			Component title = Names.title(this.group);
			int room = right - Draw.width(status) - 8 - (x + 24);
			int color = job.status == Job.Status.PAUSED ? Names.GREY : Names.WHITE;
			Component shown = Draw.width(title) <= room ? title
				: Text.plain(this.client.font.plainSubstrByWidth(title.getString(), room - this.client.font.width("...")) + "...");
			draw.text(shown, x + 24, y + 5, color);

			// The button is always there for the keyboard, but only drawn on the line that is being used.
			move(this.remove, end - 15, y + 2);
			if (hovered || this.remove.isFocused()) {
				draw.button(this.remove, mouseX, mouseY, delta);
			}
			if (hovered) {
				// Details stay away from the right half, so they never cover the time.
				if (this.remove.isMouseOver(mouseX, mouseY)) {
					this.list.screen.showTooltip(Collections.singletonList(Text.of("meanwhile.screen.remove")));
				} else if (mouseX < x + 24 + Math.min(room, Draw.width(title))) {
					this.list.screen.showTooltip(this.details(title));
				}
			}
		}

		private List<Component> details(Component title) {
			Job job = this.group.first();
			List<Component> lines = new ArrayList<>();
			lines.add(title);
			lines.add(Text.colored(Names.block(job, this.group.jobs.size()), Names.GREY));
			// Furnaces that share a line stand next to each other, so one position is enough.
			lines.add(Text.colored(Text.of("meanwhile.coordinates", job.x, job.y, job.z), Names.GREY));
			if (this.client.level != null && !Tracker.dimension(this.client.level).equals(job.dimension)) {
				lines.add(Text.colored(Names.place(this.client, job), Names.GREY));
			}
			if (Names.willStopEarly(job)) {
				String key = job.stop == FurnaceSim.Stop.OUTPUT_FULL ? "meanwhile.warn.full" : "meanwhile.warn.fuel";
				lines.add(Text.colored(Text.of(key, this.group.left()), Names.AMBER));
			}
			return lines;
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return Collections.singletonList(this.remove);
		}

		//#if MC>=11700
		@Override
		public List<? extends NarratableEntry> narratables() {
			return Collections.singletonList(this.remove);
		}
		//#endif
	}
}
