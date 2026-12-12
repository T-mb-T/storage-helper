package com.storagehelper.client.screens;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import com.storagehelper.client.HighlightManager;
import com.storagehelper.client.data.ItemFamilies;
import com.storagehelper.client.data.Region;
import com.storagehelper.client.data.WarehouseManager;

/**
 * Окно настройки зоны: имя зоны + выбор предметов в виде «креативного меню».
 *
 * <p>Слева — сетка всех предметов с поиском, справа — уже выбранный ассортимент.
 * Галочка «добавлять варианты» разворачивает блок во все его формы
 * (плита, ступени, стена, забор…).
 */
public class RegionConfigScreen extends Screen {
	private static final int CELL = 18;
	private static final int COLS = 9;
	private static final int VISIBLE_ROWS = 6;
	private static final int LIST_ROWS = 6;

	private static final int COLOR_PANEL = 0xF0121418;
	private static final int COLOR_BORDER = 0xFF3C424C;
	private static final int COLOR_SLOT = 0xFF1E2228;
	private static final int COLOR_SLOT_HOVER = 0xFF2E3742;
	private static final int COLOR_SLOT_SELECTED = 0xFF2F6B33;
	private static final int COLOR_TEXT = 0xFFE6E6E6;
	private static final int COLOR_TEXT_DIM = 0xFF9AA3AE;

	private final Region region;
	private final boolean isNew;
	/** Экран, на который вернёмся при закрытии (список зон), либо {@code null} — в игру. */
	private final Screen parent;
	private final List<Identifier> selected = new ArrayList<>();
	private final List<Identifier> filtered = new ArrayList<>();

	private EditBox nameBox;
	private EditBox searchBox;
	private EditBox warehouseBox;
	private Checkbox variantsBox;

	private boolean addVariants;
	private String filter = "";
	private int gridScroll;
	private int listScroll;

	private int left;
	private int top;
	private int panelWidth;
	private int panelHeight;
	private int gridX;
	private int gridY;
	private int gridW;
	private int gridH;
	private int listX;
	private int listY;
	private int listW;
	private int listH;

	public RegionConfigScreen(final Region region, final boolean isNew) {
		this(region, isNew, null);
	}

	public RegionConfigScreen(final Region region, final boolean isNew, final Screen parent) {
		super(Component.translatable(isNew ? "screen.storage-helper.region.new" : "screen.storage-helper.region.edit"));
		this.region = region;
		this.isNew = isNew;
		this.parent = parent;
		this.selected.addAll(region.items);
	}

	@Override
	protected void init() {
		this.panelWidth = Math.min(this.width - 16, 430);
		this.panelHeight = Math.min(this.height - 16, 232);
		this.left = (this.width - this.panelWidth) / 2;
		this.top = (this.height - this.panelHeight) / 2;

		this.gridX = this.left + 10;
		this.gridY = this.top + 54;
		this.gridW = COLS * CELL;
		this.gridH = VISIBLE_ROWS * CELL;

		this.listX = this.gridX + this.gridW + 10;
		this.listY = this.gridY + 14;
		this.listW = this.left + this.panelWidth - 10 - this.listX;
		this.listH = LIST_ROWS * CELL;

		this.searchBox = new EditBox(this.font, this.gridX, this.gridY - 22, this.gridW, 18, Component.translatable("screen.storage-helper.item_search"));
		this.searchBox.setHint(Component.translatable("screen.storage-helper.item_search_hint").withStyle(ChatFormatting.GRAY));
		this.searchBox.setResponder(value -> {
			this.filter = ItemFamilies.normalizeForFilter(value);
			this.gridScroll = 0;
			this.rebuildFilter();
		});
		this.addRenderableWidget(this.searchBox);

		// init() вызывается и при возврате из редактора границ — не теряем уже введённое имя.
		String typedName = this.nameBox != null
			? this.nameBox.getValue()
			: this.region.name == null ? "" : this.region.name;

		this.nameBox = new EditBox(this.font, this.listX, this.gridY - 22, this.listW, 18, Component.translatable("screen.storage-helper.zone_name"));
		this.nameBox.setMaxLength(48);
		this.nameBox.setValue(typedName);
		this.nameBox.setHint(Component.translatable("screen.storage-helper.zone_name_hint").withStyle(ChatFormatting.GRAY));
		this.addRenderableWidget(this.nameBox);

		this.variantsBox = Checkbox.builder(Component.translatable("screen.storage-helper.variants"), this.font)
			.pos(this.gridX, this.gridY + this.gridH + 4)
			.maxWidth(this.gridW)
			.selected(this.addVariants)
			.tooltip(Tooltip.create(Component.translatable("screen.storage-helper.variants_tooltip")))
			.onValueChange((checkbox, value) -> this.addVariants = value)
			.build();
		this.addRenderableWidget(this.variantsBox);

		// К какому складу относится зона (на сервере их может быть несколько).
		int warehouseY = this.gridY + this.gridH + 24;
		this.warehouseBox = new EditBox(this.font, this.gridX + 44, warehouseY, this.gridW - 44, 18, Component.translatable("screen.storage-helper.zone_warehouse"));
		this.warehouseBox.setMaxLength(32);
		this.warehouseBox.setValue(this.region.warehouse == null || this.region.warehouse.isBlank() ? "main" : this.region.warehouse);
		this.warehouseBox.setHint(Component.translatable("screen.storage-helper.zone_warehouse_hint").withStyle(ChatFormatting.GRAY));
		this.addRenderableWidget(this.warehouseBox);

		int buttonY = this.top + this.panelHeight - 26;

		// Слева снизу — вход в редактор границ (позиция/размер зоны).
		this.addRenderableWidget(Button.builder(Component.translatable("screen.storage-helper.bounds_button"), button -> this.openBounds())
			.bounds(this.gridX, buttonY, this.gridW, 20)
			.build());

		if (this.isNew) {
			int buttonWidth = (this.listW - 6) / 2;

			this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.save())
				.bounds(this.listX, buttonY, buttonWidth, 20)
				.build());

			this.addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> this.onClose())
				.bounds(this.listX + this.listW - buttonWidth, buttonY, buttonWidth, 20)
				.build());
		} else {
			int buttonWidth = (this.listW - 12) / 3;

			this.addRenderableWidget(Button.builder(Component.translatable("screen.storage-helper.delete"), button -> this.delete())
				.bounds(this.listX, buttonY, buttonWidth, 20)
				.build());

			this.addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> this.onClose())
				.bounds(this.listX + buttonWidth + 6, buttonY, buttonWidth, 20)
				.build());

			this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.save())
				.bounds(this.listX + this.listW - buttonWidth, buttonY, buttonWidth, 20)
				.build());
		}

		this.rebuildFilter();
		this.setInitialFocus(this.nameBox);
	}

	private void rebuildFilter() {
		this.filtered.clear();
		List<Identifier> all = ItemFamilies.creativeOrder();

		for (Identifier id : all) {
			if (ItemFamilies.matchesFilter(id, this.filter)) {
				this.filtered.add(id);
			}
		}

		this.gridScroll = Math.max(0, Math.min(this.gridScroll, this.maxGridScroll()));
	}

	private int maxGridScroll() {
		int rows = (this.filtered.size() + COLS - 1) / COLS;
		return Math.max(0, rows - VISIBLE_ROWS);
	}

	private int maxListScroll() {
		return Math.max(0, this.selected.size() - LIST_ROWS);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		graphics.fill(this.left, this.top, this.left + this.panelWidth, this.top + this.panelHeight, COLOR_PANEL);
		graphics.outline(this.left, this.top, this.panelWidth, this.panelHeight, COLOR_BORDER);

		graphics.text(this.font, this.title, this.left + 10, this.top + 8, COLOR_TEXT);

		// Подписи к полям — чтобы было понятно, где поиск предметов, а где имя зоны.
		graphics.text(this.font, Component.translatable("screen.storage-helper.item_search"), this.gridX, this.gridY - 32, COLOR_TEXT_DIM);
		graphics.text(this.font, Component.translatable("screen.storage-helper.zone_name"), this.listX, this.gridY - 32, COLOR_TEXT_DIM);
		graphics.text(this.font, Component.translatable("screen.storage-helper.selected_count", this.selected.size()), this.listX, this.listY - 12, COLOR_TEXT_DIM);
		graphics.text(this.font, Component.translatable("screen.storage-helper.zone_warehouse"), this.gridX, this.gridY + this.gridH + 29, COLOR_TEXT_DIM);

		this.extractGrid(graphics, mouseX, mouseY);
		this.extractSelected(graphics, mouseX, mouseY);


		// Позиция и размер зоны — в правой колонке, под списком предметов:
		// в левой колонке для этой строки просто нет места.
		BlockPos min = this.region.min();
		BlockPos max = this.region.max();
		Component bounds = Component.translatable(
			"screen.storage-helper.bounds_summary",
			min.getX(), min.getY(), min.getZ(),
			max.getX(), max.getY(), max.getZ(),
			max.getX() - min.getX() + 1, max.getY() - min.getY() + 1, max.getZ() - min.getZ() + 1
		);

		graphics.text(this.font, this.font.plainSubstrByWidth(bounds.getString(), this.listW), this.listX, this.listY + this.listH + 4, COLOR_TEXT_DIM);

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);

		this.extractTooltip(graphics, mouseX, mouseY);
	}

	private void extractGrid(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		graphics.fill(this.gridX - 1, this.gridY - 1, this.gridX + this.gridW + 1, this.gridY + this.gridH + 1, 0xFF0A0C0E);
		graphics.enableScissor(this.gridX, this.gridY, this.gridX + this.gridW, this.gridY + this.gridH);

		for (int row = 0; row < VISIBLE_ROWS; row++) {
			for (int col = 0; col < COLS; col++) {
				int x = this.gridX + col * CELL;
				int y = this.gridY + row * CELL;
				int index = (row + this.gridScroll) * COLS + col;
				boolean isHovered = mouseX >= x && mouseX < x + CELL - 1 && mouseY >= y && mouseY < y + CELL - 1;
				Identifier id = index >= 0 && index < this.filtered.size() ? this.filtered.get(index) : null;
				boolean isSelected = id != null && this.selected.contains(id);

				graphics.fill(x, y, x + CELL - 1, y + CELL - 1, isSelected ? COLOR_SLOT_SELECTED : isHovered ? COLOR_SLOT_HOVER : COLOR_SLOT);

				if (id == null) {
					continue;
				}

				ItemStack stack = ItemFamilies.stack(id);

				if (stack.isEmpty()) {
					continue;
				}

				graphics.item(stack, x + 1, y + 1);

				if (isSelected) {
					graphics.outline(x, y, CELL - 1, CELL - 1, 0xFF7CF08C);
				}
			}
		}

		graphics.disableScissor();
		this.extractScrollbar(graphics, this.gridX + this.gridW + 1, this.gridY, this.gridH, this.gridScroll, this.maxGridScroll() + VISIBLE_ROWS, VISIBLE_ROWS);
	}

	private void extractSelected(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		graphics.fill(this.listX - 1, this.listY - 1, this.listX + this.listW + 1, this.listY + this.listH + 1, 0xFF0A0C0E);
		graphics.enableScissor(this.listX, this.listY, this.listX + this.listW, this.listY + this.listH);

		for (int row = 0; row < LIST_ROWS; row++) {
			int index = row + this.listScroll;

			if (index >= this.selected.size()) {
				break;
			}

			int y = this.listY + row * CELL;
			boolean hovered = mouseX >= this.listX && mouseX < this.listX + this.listW && mouseY >= y && mouseY < y + CELL - 1;

			graphics.fill(this.listX, y, this.listX + this.listW, y + CELL - 1, hovered ? COLOR_SLOT_HOVER : COLOR_SLOT);

			Identifier id = this.selected.get(index);
			ItemStack stack = ItemFamilies.stack(id);

			if (stack.isEmpty()) {
				graphics.text(this.font, id.toString(), this.listX + 20, y + 5, 0xFFFF5555);
				continue;
			}

			graphics.item(stack, this.listX + 1, y + 1);

			String name = this.font.plainSubstrByWidth(ItemFamilies.displayName(id), this.listW - 26);
			graphics.text(this.font, name, this.listX + 20, y + 5, COLOR_TEXT);
			graphics.text(this.font, "x", this.listX + this.listW - 10, y + 5, 0xFFFF8080);
		}

		graphics.disableScissor();

		if (this.selected.isEmpty()) {
			graphics.text(this.font, Component.translatable("screen.storage-helper.empty_list"), this.listX + 2, this.listY + 5, COLOR_TEXT_DIM);
		}

		this.extractScrollbar(graphics, this.listX + this.listW + 1, this.listY, this.listH, this.listScroll, this.selected.size(), LIST_ROWS);
	}

	private void extractScrollbar(final GuiGraphicsExtractor graphics, final int x, final int y, final int height, final int scroll, final int total, final int visible) {
		if (total <= visible) {
			return;
		}

		int trackWidth = 3;
		graphics.fill(x, y, x + trackWidth, y + height, 0xFF0A0C0E);

		int thumbHeight = Math.max(8, height * visible / total);
		int maxScroll = Math.max(1, total - visible);
		int thumbY = y + (height - thumbHeight) * scroll / maxScroll;
		graphics.fill(x, thumbY, x + trackWidth, thumbY + thumbHeight, COLOR_BORDER);
	}

	private void extractTooltip(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		if (this.isOverGrid(mouseX, mouseY)) {
			int index = this.gridIndexAt(mouseX, mouseY);

			if (index >= 0 && index < this.filtered.size()) {
				Identifier id = this.filtered.get(index);
				Component name = Component.literal(ItemFamilies.displayName(id));
				graphics.setTooltipForNextFrame(this.font, name, mouseX, mouseY);
			}
		}
	}

	private boolean isOverGrid(final int mouseX, final int mouseY) {
		return mouseX >= this.gridX && mouseX < this.gridX + this.gridW && mouseY >= this.gridY && mouseY < this.gridY + this.gridH;
	}

	private int gridIndexAt(final int mouseX, final int mouseY) {
		int col = (mouseX - this.gridX) / CELL;
		int row = (mouseY - this.gridY) / CELL;
		return (row + this.gridScroll) * COLS + col;
	}

	private int listIndexAt(final int mouseX, final int mouseY) {
		if (mouseX < this.listX || mouseX >= this.listX + this.listW || mouseY < this.listY || mouseY >= this.listY + this.listH) {
			return -1;
		}

		int row = (mouseY - this.listY) / CELL;
		int index = row + this.listScroll;
		return index < this.selected.size() ? index : -1;
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}

		// В 26.3 кнопки мыши нумеруются с единицы: 1 — ЛКМ, 2 — средняя, 3 — ПКМ.
		if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
			return false;
		}

		int mouseX = (int) event.x();
		int mouseY = (int) event.y();

		if (this.isOverGrid(mouseX, mouseY)) {
			int index = this.gridIndexAt(mouseX, mouseY);

			if (index >= 0 && index < this.filtered.size()) {
				this.toggleItem(this.filtered.get(index));
				return true;
			}
		}

		int listIndex = this.listIndexAt(mouseX, mouseY);

		if (listIndex >= 0) {
			this.selected.remove(listIndex);
			this.listScroll = Math.min(this.listScroll, this.maxListScroll());
			return true;
		}

		return false;
	}

	private void toggleItem(final Identifier id) {
		if (this.selected.contains(id)) {
			this.selected.remove(id);
			return;
		}

		if (this.addVariants) {
			for (Identifier variant : ItemFamilies.expand(id)) {
				if (!this.selected.contains(variant)) {
					this.selected.add(variant);
				}
			}
		} else {
			this.selected.add(id);
		}
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (this.isOverGrid((int) mouseX, (int) mouseY)) {
			if (scrollY != 0.0) {
				this.gridScroll = Math.max(0, Math.min(this.gridScroll - (int) Math.signum(scrollY), this.maxGridScroll()));
				return true;
			}
		}

		if (this.listIndexAt((int) mouseX, (int) mouseY) >= 0 && scrollY != 0.0) {
			this.listScroll = Math.max(0, Math.min(this.listScroll - (int) Math.signum(scrollY), this.maxListScroll()));
			return true;
		}

		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void save() {
		this.region.name = this.nameBox.getValue().trim();

		if (this.region.name.isEmpty()) {
			this.region.name = Component.translatable("screen.storage-helper.default_name", WarehouseManager.regions().size() + 1).getString();
		}

		String warehouse = this.warehouseBox.getValue().trim();
		this.region.warehouse = warehouse.isEmpty() ? "main" : warehouse;
		this.region.items = new ArrayList<>(this.selected);

		if (this.isNew) {
			WarehouseManager.addRegion(this.region);
		} else {
			WarehouseManager.save();
		}

		this.onClose();
	}

	private void delete() {
		HighlightManager.remove(this.region);
		WarehouseManager.removeRegion(this.region);
		this.onClose();
	}

	private void openBounds() {
		this.minecraft.gui.setScreen(new RegionBoundsScreen(this.region, this));
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
