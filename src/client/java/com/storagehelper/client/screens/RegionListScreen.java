package com.storagehelper.client.screens;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import com.storagehelper.client.HighlightManager;
import com.storagehelper.client.data.ItemFamilies;
import com.storagehelper.client.data.ItemSearch;
import com.storagehelper.client.data.Region;
import com.storagehelper.client.data.WarehouseManager;

/**
 * Список всех зон склада (клавиша {@code H}).
 *
 * <p>Поведение строк:
 * <ul>
 *   <li><b>ЛКМ</b> — просто выбрать зону (её можно открыть кнопкой «Настройки региона»);</li>
 *   <li><b>ПКМ</b> — подсветить эту зону в мире (можно подсветить несколько, список не закрывается).</li>
 * </ul>
 *
 * <p>Поле сверху фильтрует список: пустое — показываются все зоны, иначе по имени зоны
 * или по названию предмета внутри неё.
 */
public class RegionListScreen extends Screen {
	private static final int ROW_HEIGHT = 20;
	private static final int VISIBLE_ROWS = 6;

	private static final int COLOR_PANEL = 0xF0121418;
	private static final int COLOR_BORDER = 0xFF3C424C;
	private static final int COLOR_ROW = 0xFF1E2228;
	private static final int COLOR_ROW_HOVER = 0xFF2E3742;
	private static final int COLOR_ROW_SELECTED = 0xFF2B4A63;
	private static final int COLOR_TEXT = 0xFFE6E6E6;
	private static final int COLOR_TEXT_DIM = 0xFF9AA3AE;
	private static final int COLOR_MATCH = 0xFF8BD1FF;
	private static final int COLOR_HIGHLIGHT_MARK = 0xFF46E05A;

	private final List<ItemSearch.Match> shown = new ArrayList<>();

	private final Screen parent;
	private EditBox searchBox;
	private Button settingsButton;
	private Region selected;
	private String filter = "";
	private int scroll;
	private int left;
	private int top;
	private int panelWidth;
	private int panelHeight;

	public RegionListScreen() {
		this(null);
	}

	public RegionListScreen(final Screen parent) {
		super(Component.translatable("screen.storage-helper.regions"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.panelWidth = Math.min(this.width - 20, 400);
		this.panelHeight = Math.min(this.height - 20, 236);
		this.left = (this.width - this.panelWidth) / 2;
		this.top = (this.height - this.panelHeight) / 2;

		this.searchBox = new EditBox(this.font, this.left + 10, this.top + 26, this.panelWidth - 20, 18, Component.translatable("screen.storage-helper.search"));
		this.searchBox.setHint(Component.translatable("screen.storage-helper.search_hint").withStyle(ChatFormatting.GRAY));
		this.searchBox.setMaxLength(64);
		this.searchBox.setValue(this.filter);
		this.searchBox.setResponder(value -> {
			this.filter = value;
			this.refresh();
		});
		this.addRenderableWidget(this.searchBox);

		int buttonY = this.top + this.panelHeight - 26;
		int buttonWidth = (this.panelWidth - 26) / 2;

		this.settingsButton = this.addRenderableWidget(Button.builder(Component.translatable("screen.storage-helper.region_settings"), button -> this.openSettings())
			.bounds(this.left + 10, buttonY, buttonWidth, 20)
			.build());

		// Вторая кнопка пока пустая — задел под следующий функционал.
		this.addRenderableWidget(Button.builder(Component.empty(), button -> {
		}).bounds(this.left + 10 + buttonWidth + 6, buttonY, buttonWidth, 20).build()).active = false;

		this.setInitialFocus(this.searchBox);
		this.refresh();
	}

	private void refresh() {
		this.shown.clear();

		List<Region> regions = WarehouseManager.regions();

		if (this.filter == null || this.filter.isBlank()) {
			for (Region region : regions) {
				this.shown.add(new ItemSearch.Match(region, List.of()));
			}
		} else {
			this.shown.addAll(ItemSearch.search(this.filter));
		}

		// Выбранная зона могла исчезнуть (удалена в настройках).
		if (this.selected != null && !regions.contains(this.selected)) {
			this.selected = null;
		}

		this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll()));

		if (this.settingsButton != null) {
			this.settingsButton.active = this.selected != null;
		}
	}

	private int maxScroll() {
		return Math.max(0, this.shown.size() - VISIBLE_ROWS);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		graphics.fill(this.left, this.top, this.left + this.panelWidth, this.top + this.panelHeight, COLOR_PANEL);
		graphics.outline(this.left, this.top, this.panelWidth, this.panelHeight, COLOR_BORDER);
		graphics.text(this.font, this.title, this.left + 10, this.top + 8, COLOR_TEXT);

		int listX = this.left + 10;
		int listY = this.top + 50;
		int listW = this.panelWidth - 20;
		int listH = VISIBLE_ROWS * ROW_HEIGHT;

		graphics.fill(listX - 1, listY - 1, listX + listW + 1, listY + listH + 1, 0xFF0A0C0E);
		graphics.enableScissor(listX, listY, listX + listW, listY + listH);

		if (this.shown.isEmpty()) {
			Component empty = this.filter.isBlank()
				? Component.translatable("screen.storage-helper.regions_empty")
				: Component.translatable("screen.storage-helper.search_empty");

			graphics.text(this.font, empty, listX + 4, listY + 6, COLOR_TEXT_DIM);
		}

		for (int row = 0; row < VISIBLE_ROWS; row++) {
			int index = row + this.scroll;

			if (index >= this.shown.size()) {
				break;
			}

			int y = listY + row * ROW_HEIGHT;
			ItemSearch.Match match = this.shown.get(index);
			Region region = match.region();
			boolean isSelected = region == this.selected;
			boolean isHighlighted = HighlightManager.isHighlighted(region);
			boolean hovered = mouseX >= listX && mouseX < listX + listW && mouseY >= y && mouseY < y + ROW_HEIGHT - 1;

			graphics.fill(listX, y, listX + listW, y + ROW_HEIGHT - 1, isSelected ? COLOR_ROW_SELECTED : hovered ? COLOR_ROW_HOVER : COLOR_ROW);

			// Две колонки значков: подсветка в мире и выбор строки — это разные вещи.
			if (isHighlighted) {
				graphics.text(this.font, "\u2726", listX + 4, y + 2, COLOR_HIGHLIGHT_MARK);
			}

			if (isSelected) {
				graphics.text(this.font, "\u25B6", listX + 13, y + 2, 0xFFFFFFFF);
			}

			String name = this.font.plainSubstrByWidth(region.name.isBlank() ? "—" : region.name, listW - 70);
			graphics.text(this.font, name, listX + 24, y + 2, COLOR_TEXT);

			String items = this.itemLabel(match);
			graphics.text(this.font, this.font.plainSubstrByWidth(items, listW - 32), listX + 24, y + 11, COLOR_MATCH);

			String right = this.rightLabel(region);
			graphics.text(this.font, right, listX + listW - 4 - this.font.width(right), y + 2, COLOR_TEXT_DIM);
		}

		graphics.disableScissor();

		int hintY = listY + listH + 4;
		Component hint = Component.translatable("screen.storage-helper.regions_hint");

		if (HighlightManager.isActive()) {
			hint = hint.copy()
				.append(" · ")
				.append(Component.translatable("screen.storage-helper.highlighted_count", HighlightManager.active().size()));
		}

		graphics.text(this.font, hint, listX, hintY, COLOR_TEXT_DIM);

		if (this.shown.size() > VISIBLE_ROWS) {
			String count = Component.translatable("screen.storage-helper.results", this.shown.size()).getString();
			graphics.text(this.font, count, listX + listW - this.font.width(count), hintY, COLOR_TEXT_DIM);
		}

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	private String itemLabel(final ItemSearch.Match match) {
		if (!match.items().isEmpty()) {
			StringBuilder builder = new StringBuilder();

			for (int i = 0; i < Math.min(2, match.items().size()); i++) {
				if (i > 0) {
					builder.append(", ");
				}

				builder.append(ItemFamilies.displayName(match.items().get(i)));
			}

			if (match.items().size() > 2) {
				builder.append(" +").append(match.items().size() - 2);
			}

			return builder.toString();
		}

		return Component.translatable("screen.storage-helper.item_count", match.region().items.size()).getString();
	}

	private String rightLabel(final Region region) {
		Minecraft client = Minecraft.getInstance();

		if (client.level != null && !client.level.dimension().identifier().equals(region.dimension)) {
			return Component.translatable("screen.storage-helper.other_dimension_short").getString();
		}

		String prefix = "";

		// Отладочный список показывает все склады: чужой помечаем именем.
		if (region.warehouse != null && !region.warehouse.isBlank()
			&& !region.warehouse.equals(com.storagehelper.client.config.ModConfig.get().activeWarehouse)) {
			String tag = region.warehouse.length() > 10 ? region.warehouse.substring(0, 10) : region.warehouse;
			prefix = tag + " · ";
		}

		if (client.player == null) {
			return prefix;
		}

		BlockPos player = client.player.blockPosition();
		return prefix + (int) Math.sqrt(player.distSqr(region.center())) + " м";
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		boolean handledByWidget = super.mouseClicked(event, doubleClick);

		if (handledByWidget) {
			return true;
		}

		int listX = this.left + 10;
		int listY = this.top + 50;
		int listW = this.panelWidth - 20;
		int listH = VISIBLE_ROWS * ROW_HEIGHT;
		int mouseX = (int) event.x();
		int mouseY = (int) event.y();

		if (mouseX < listX || mouseX >= listX + listW || mouseY < listY || mouseY >= listY + listH) {
			return false;
		}

		int index = (mouseY - listY) / ROW_HEIGHT + this.scroll;

		if (index < 0 || index >= this.shown.size()) {
			return false;
		}

		Region region = this.shown.get(index).region();

		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			// ЛКМ — только выбор строки.
			this.selected = region;

			if (this.settingsButton != null) {
				this.settingsButton.active = true;
			}

			return true;
		}

		if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			// ПКМ — переключает подсветку этой зоны в мире.
			// Список не закрываем: так видно значок ✦ и можно снять подсветку повторным ПКМ.
			this.toggleHighlight(region);
			return true;
		}

		return false;
	}

	@Override
	public boolean mouseScrolled(final double mouseX, final double mouseY, final double scrollX, final double scrollY) {
		if (scrollY != 0.0) {
			this.scroll = Math.max(0, Math.min(this.scroll - (int) Math.signum(scrollY), this.maxScroll()));
			return true;
		}

		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void toggleHighlight(final Region region) {
		Minecraft client = Minecraft.getInstance();
		Identifier dimension = client.level != null ? client.level.dimension().identifier() : null;

		// Снять подсветку можно всегда, включить — только в своём измерении.
		if (!HighlightManager.isHighlighted(region)) {
			if (dimension == null || !dimension.equals(region.dimension)) {
				if (client.gui != null && com.storagehelper.client.config.ModConfig.get().actionBarHints) {
					client.gui.hud.setOverlayMessage(Component.translatable("message.storage-helper.wrong_dimension"), false);
				}

				return;
			}
		}

		HighlightManager.toggle(region);
	}

	private void openSettings() {
		if (this.selected == null) {
			return;
		}

		this.minecraft.gui.setScreen(new RegionConfigScreen(this.selected, false, this));
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
