package com.storagehelper.client.screens;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import com.storagehelper.client.data.Region;

/**
 * Редактор границ зоны: можно ввести координаты обоих углов руками
 * либо покрутить значение колесом мыши над полем (Shift — шаг 10).
 *
 * <p>Изменения применяются к тому же объекту {@link Region}, поэтому родительское
 * окно настроек сразу показывает новые размеры.
 */
public class RegionBoundsScreen extends Screen {
	private static final int FIELD_WIDTH = 64;
	private static final int FIELD_HEIGHT = 18;
	private static final int GAP = 6;
	private static final int MAX_COORDINATE = 30_000_000;

	private static final int COLOR_PANEL = 0xF0121418;
	private static final int COLOR_BORDER = 0xFF3C424C;
	private static final int COLOR_TEXT = 0xFFE6E6E6;
	private static final int COLOR_TEXT_DIM = 0xFF9AA3AE;
	private static final int COLOR_ERROR = 0xFFFF6B6B;

	private final Region region;
	private final Screen parent;
	private final EditBox[] fields = new EditBox[6];

	private int left;
	private int top;
	private int panelWidth;
	private int panelHeight;
	private Component error;

	public RegionBoundsScreen(final Region region, final Screen parent) {
		super(Component.translatable("screen.storage-helper.bounds"));
		this.region = region;
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.panelWidth = Math.min(this.width - 20, 320);
		this.panelHeight = Math.min(this.height - 20, 160);
		this.left = (this.width - this.panelWidth) / 2;
		this.top = (this.height - this.panelHeight) / 2;

		int startX = this.left + 62;
		int row1 = this.top + 34;
		int row2 = this.top + 62;

		this.fields[0] = this.addField(startX, row1, this.region.pos1.getX());
		this.fields[1] = this.addField(startX + FIELD_WIDTH + GAP, row1, this.region.pos1.getY());
		this.fields[2] = this.addField(startX + 2 * (FIELD_WIDTH + GAP), row1, this.region.pos1.getZ());

		this.fields[3] = this.addField(startX, row2, this.region.pos2.getX());
		this.fields[4] = this.addField(startX + FIELD_WIDTH + GAP, row2, this.region.pos2.getY());
		this.fields[5] = this.addField(startX + 2 * (FIELD_WIDTH + GAP), row2, this.region.pos2.getZ());

		int buttonY = this.top + this.panelHeight - 26;
		int buttonWidth = (this.panelWidth - 26) / 2;

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.apply())
			.bounds(this.left + 10, buttonY, buttonWidth, 20)
			.build());

		this.addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> this.onClose())
			.bounds(this.left + this.panelWidth - 10 - buttonWidth, buttonY, buttonWidth, 20)
			.build());

		this.setInitialFocus(this.fields[0]);
	}

	private EditBox addField(final int x, final int y, final int value) {
		EditBox box = new EditBox(this.font, x, y, FIELD_WIDTH, FIELD_HEIGHT, Component.empty());
		box.setMaxLength(10);
		box.setValue(String.valueOf(value));
		this.addRenderableWidget(box);
		return box;
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		graphics.fill(this.left, this.top, this.left + this.panelWidth, this.top + this.panelHeight, COLOR_PANEL);
		graphics.outline(this.left, this.top, this.panelWidth, this.panelHeight, COLOR_BORDER);
		graphics.text(this.font, this.title, this.left + 10, this.top + 8, COLOR_TEXT);

		int startX = this.left + 62;
		graphics.text(this.font, "X", startX + 2, this.top + 24, COLOR_TEXT_DIM);
		graphics.text(this.font, "Y", startX + FIELD_WIDTH + GAP + 2, this.top + 24, COLOR_TEXT_DIM);
		graphics.text(this.font, "Z", startX + 2 * (FIELD_WIDTH + GAP) + 2, this.top + 24, COLOR_TEXT_DIM);

		graphics.text(this.font, Component.translatable("screen.storage-helper.corner1"), this.left + 10, this.top + 39, COLOR_TEXT);
		graphics.text(this.font, Component.translatable("screen.storage-helper.corner2"), this.left + 10, this.top + 67, COLOR_TEXT);

		BlockPos a = this.previewPos(0);
		BlockPos b = this.previewPos(3);

		if (a != null && b != null) {
			int width = Math.abs(a.getX() - b.getX()) + 1;
			int height = Math.abs(a.getY() - b.getY()) + 1;
			int depth = Math.abs(a.getZ() - b.getZ()) + 1;

			graphics.text(
				this.font,
				Component.translatable("screen.storage-helper.bounds_size", width, height, depth, width * height * depth),
				this.left + 10,
				this.top + 90,
				COLOR_TEXT
			);
		}

		graphics.text(this.font, Component.translatable("screen.storage-helper.bounds_hint"), this.left + 10, this.top + 102, COLOR_TEXT_DIM);

		if (this.error != null) {
			graphics.text(this.font, this.error, this.left + 10, this.top + 116, COLOR_ERROR);
		}

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	/** Позиция из полей, начиная с индекса {@code from} (0 — угол 1, 3 — угол 2). */
	private BlockPos previewPos(final int from) {
		Integer x = parse(this.fields[from]);
		Integer y = parse(this.fields[from + 1]);
		Integer z = parse(this.fields[from + 2]);

		if (x == null || y == null || z == null) {
			return null;
		}

		return new BlockPos(x, y, z);
	}

	private static Integer parse(final EditBox box) {
		if (box == null) {
			return null;
		}

		String raw = box.getValue().trim();
		raw = raw.replace("+", "");

		if (raw.isEmpty() || raw.equals("-")) {
			return null;
		}

		try {
			int value = Integer.parseInt(raw);
			return Math.max(-MAX_COORDINATE, Math.min(MAX_COORDINATE, value));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (scrollY != 0.0) {
			for (EditBox box : this.fields) {
				if (box != null && box.isMouseOver(mouseX, mouseY)) {
					Integer current = parse(box);
					int step = Minecraft.getInstance().hasShiftDown() ? 10 : 1;
					int base = current != null ? current : 0;
					box.setValue(String.valueOf(base + (int) Math.signum(scrollY) * step));
					this.error = null;
					return true;
				}
			}
		}

		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void apply() {
		BlockPos a = this.previewPos(0);
		BlockPos b = this.previewPos(3);

		if (a == null || b == null) {
			this.error = Component.translatable("screen.storage-helper.bounds_invalid").withStyle(ChatFormatting.RED);
			return;
		}

		this.region.pos1 = a;
		this.region.pos2 = b;
		this.onClose();
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
