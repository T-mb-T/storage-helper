package com.storagehelper.client.screens;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import com.storagehelper.client.HighlightManager;
import com.storagehelper.client.config.ModConfig;
import com.storagehelper.client.data.ItemFamilies;
import com.storagehelper.client.data.Region;
import com.storagehelper.client.data.WarehouseManager;

/**
 * Меню выбора блока: сетка предметов, клик по предмету подсвечивает зоны
 * активного склада, в которых этот предмет должен лежать.
 */
public class BlockPickerScreen extends Screen {
	private static final int CELL = 18;
	private static final int COLS = 9;
	private static final int ROWS = 6;

	private static final int COLOR_PANEL = 0xF0121418;
	private static final int COLOR_BORDER = 0xFF3C424C;
	private static final int COLOR_SLOT = 0xFF1E2228;
	private static final int COLOR_SLOT_HOVER = 0xFF2E3742;
	private static final int COLOR_TEXT = 0xFFE6E6E6;
	private static final int COLOR_TEXT_DIM = 0xFF9AA3AE;
	private static final int COLOR_MATCH = 0xFF8BD1FF;

	private final Screen parent;
	private final List<Identifier> filtered = new ArrayList<>();
	private EditBox searchBox;
	private String filter = "";
	private int scroll;
	private int left;
	private int top;
	private int panelWidth;
	private int panelHeight;
	private int gridX;
	private int gridY;
	private int gridW;
	private int gridH;
	private Component status = Component.empty();

	public BlockPickerScreen(final Screen parent) {
		super(Component.translatable("screen.storage-helper.picker"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.panelWidth = Math.min(this.width - 16, 200);
		this.panelHeight = Math.min(this.height - 16, 214);
		this.left = (this.width - this.panelWidth) / 2;
		this.top = (this.height - this.panelHeight) / 2;

		this.gridX = this.left + 10;
		this.gridY = this.top + 62;
		this.gridW = COLS * CELL;
		this.gridH = ROWS * CELL;

		this.searchBox = new EditBox(this.font, this.gridX, this.gridY - 24, this.gridW, 18, Component.translatable("screen.storage-helper.item_search"));
		this.searchBox.setHint(Component.translatable("screen.storage-helper.item_search_hint").withStyle(ChatFormatting.GRAY));
		this.searchBox.setMaxLength(48);
		this.searchBox.setValue(this.filter);
		this.searchBox.setResponder(value -> {
			this.filter = value;
			this.scroll = 0;
			this.rebuildFilter();
		});
		this.addRenderableWidget(this.searchBox);

		int buttonY = this.top + this.panelHeight - 26;
		this.addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> this.onClose())
			.bounds(this.left + 10, buttonY, this.panelWidth - 20, 20)
			.build());

		this.setInitialFocus(this.searchBox);
		this.rebuildFilter();
	}

	private void rebuildFilter() {
		this.filtered.clear();
		String normalized = ItemFamilies.normalizeForFilter(this.filter);

		for (Identifier id : ItemFamilies.creativeOrder()) {
			if (ItemFamilies.matchesFilter(id, normalized)) {
				this.filtered.add(id);
			}
		}

		this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll()));
	}

	private int maxScroll() {
		int rows = (this.filtered.size() + COLS - 1) / COLS;
		return Math.max(0, rows - ROWS);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		graphics.fill(this.left, this.top, this.left + this.panelWidth, this.top + this.panelHeight, COLOR_PANEL);
		graphics.outline(this.left, this.top, this.panelWidth, this.panelHeight, COLOR_BORDER);
		graphics.text(this.font, this.title, this.left + 10, this.top + 8, COLOR_TEXT);
		graphics.text(
			this.font,
			Component.translatable("screen.storage-helper.picker.warehouse", ModConfig.get().activeWarehouse),
			this.left + 10,
			this.top + 22,
			COLOR_MATCH
		);

		graphics.fill(this.gridX - 1, this.gridY - 1, this.gridX + this.gridW + 1, this.gridY + this.gridH + 1, 0xFF0A0C0E);
		graphics.enableScissor(this.gridX, this.gridY, this.gridX + this.gridW, this.gridY + this.gridH);

		for (int row = 0; row < ROWS; row++) {
			for (int col = 0; col < COLS; col++) {
				int x = this.gridX + col * CELL;
				int y = this.gridY + row * CELL;
				int index = (row + this.scroll) * COLS + col;
				boolean hovered = mouseX >= x && mouseX < x + CELL - 1 && mouseY >= y && mouseY < y + CELL - 1;
				graphics.fill(x, y, x + CELL - 1, y + CELL - 1, hovered ? COLOR_SLOT_HOVER : COLOR_SLOT);

				if (index >= this.filtered.size()) {
					continue;
				}

				ItemStack stack = ItemFamilies.stack(this.filtered.get(index));

				if (!stack.isEmpty()) {
					graphics.item(stack, x + 1, y + 1);
				}
			}
		}

		graphics.disableScissor();

		graphics.text(this.font, this.status, this.gridX, this.gridY + this.gridH + 6, COLOR_TEXT_DIM);
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}

		if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
			return false;
		}

		int mouseX = (int) event.x();
		int mouseY = (int) event.y();

		if (mouseX < this.gridX || mouseX >= this.gridX + this.gridW || mouseY < this.gridY || mouseY >= this.gridY + this.gridH) {
			return false;
		}

		int index = ((mouseY - this.gridY) / CELL + this.scroll) * COLS + (mouseX - this.gridX) / CELL;

		if (index < 0 || index >= this.filtered.size()) {
			return false;
		}

		this.pick(this.filtered.get(index));
		return true;
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (scrollY != 0.0 && this.maxScroll() > 0) {
			this.scroll = Math.max(0, Math.min(this.scroll - (int) Math.signum(scrollY), this.maxScroll()));
			return true;
		}

		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void pick(final Identifier id) {
		String warehouse = ModConfig.get().activeWarehouse;
		List<Region> found = new ArrayList<>();

		for (Region region : WarehouseManager.regions()) {
			if (warehouse.equals(region.warehouse) && region.contains(id)) {
				found.add(region);
			}
		}

		if (found.isEmpty()) {
			this.status = Component.translatable("screen.storage-helper.picker.none", ItemFamilies.displayName(id));
			return;
		}

		HighlightManager.highlight(ItemFamilies.displayName(id), found);
		this.status = Component.translatable("screen.storage-helper.picker.found", found.size());
		this.onClose();
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
