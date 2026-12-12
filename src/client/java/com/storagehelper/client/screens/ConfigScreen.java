package com.storagehelper.client.screens;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import com.storagehelper.client.config.ModConfig;

/**
 * Настройки мода: цвета подсветки, толщина линии, прозрачность заливки,
 * длительность, режим «предмет в руке», подсказки и активный склад.
 *
 * <p>Открывается из Mod Menu или клавишей из настроек управления.
 */
public class ConfigScreen extends Screen {
	private static final int ROW_HEIGHT = 18;
	private static final int LABEL_WIDTH = 150;
	private static final int SWATCH = 16;

	private static final int COLOR_PANEL = 0xF0121418;
	private static final int COLOR_BORDER = 0xFF3C424C;
	private static final int COLOR_TEXT = 0xFFE6E6E6;
	private static final int COLOR_TEXT_DIM = 0xFF9AA3AE;
	private static final int COLOR_FIELD = 0xFF0A0C0E;

	private final Screen parent;
	private int left;
	private int top;
	private int panelWidth;
	private int panelHeight;
	private int controlsX;

	private EditBox highlightField;
	private EditBox selectionField;
	private EditBox handField;
	private EditBox warehouseField;
	private Checkbox handCheckbox;
	private Checkbox hintsCheckbox;

	/** Снимок настроек, чтобы «Отмена» действительно отменяла. */
	private String originalHighlight;
	private String originalSelection;
	private String originalHand;
	private float originalStroke;
	private int originalFill;
	private int originalSeconds;
	private boolean originalHandEnabled;
	private boolean originalHints;
	private String originalWarehouse;

	public ConfigScreen(final Screen parent) {
		super(Component.translatable("screen.storage-helper.config"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		ModConfig config = ModConfig.get();

		this.originalHighlight = config.highlightColor;
		this.originalSelection = config.selectionColor;
		this.originalHand = config.handColor;
		this.originalStroke = config.strokeWidth;
		this.originalFill = config.fillAlpha;
		this.originalSeconds = config.highlightSeconds;
		this.originalHandEnabled = config.handHighlight;
		this.originalHints = config.actionBarHints;
		this.originalWarehouse = config.activeWarehouse;

		this.panelWidth = Math.min(this.width - 16, 430);
		this.panelHeight = Math.min(this.height - 16, 236);
		this.left = (this.width - this.panelWidth) / 2;
		this.top = (this.height - this.panelHeight) / 2;
		this.controlsX = this.left + 168;

		this.highlightField = this.addHex(this.row(0), config.highlightColor);
		this.selectionField = this.addHex(this.row(1), config.selectionColor);
		this.handField = this.addHex(this.row(2), config.handColor);

		this.addNumeric(this.row(3), () -> String.format(java.util.Locale.ROOT, "%.1f", ModConfig.get().strokeWidth), (delta) -> {
			ModConfig cfg = ModConfig.get();
			cfg.strokeWidth = Math.max(0.5F, Math.min(10.0F, cfg.strokeWidth + delta * 0.5F));
		});

		this.addNumeric(this.row(4), () -> String.valueOf(ModConfig.get().fillAlpha), (delta) -> {
			ModConfig cfg = ModConfig.get();
			cfg.fillAlpha = Math.max(0, Math.min(255, cfg.fillAlpha + delta * 15));
		});

		this.addNumeric(this.row(5), () -> String.valueOf(ModConfig.get().highlightSeconds), (delta) -> {
			ModConfig cfg = ModConfig.get();
			cfg.highlightSeconds = Math.max(3, Math.min(600, cfg.highlightSeconds + delta * 5));
		});

		this.handCheckbox = Checkbox.builder(Component.translatable("screen.storage-helper.config.hand"), this.font)
			.pos(this.controlsX, this.row(6))
			.maxWidth(this.left + this.panelWidth - 10 - this.controlsX)
			.selected(ModConfig.get().handHighlight)
			.onValueChange((box, value) -> ModConfig.get().handHighlight = value)
			.build();
		this.addRenderableWidget(this.handCheckbox);

		this.hintsCheckbox = Checkbox.builder(Component.translatable("screen.storage-helper.config.hints"), this.font)
			.pos(this.controlsX, this.row(7))
			.maxWidth(this.left + this.panelWidth - 10 - this.controlsX)
			.selected(ModConfig.get().actionBarHints)
			.onValueChange((box, value) -> ModConfig.get().actionBarHints = value)
			.build();
		this.addRenderableWidget(this.hintsCheckbox);

		this.warehouseField = new EditBox(this.font, this.controlsX, this.row(8), 150, 16, Component.translatable("screen.storage-helper.config.warehouse"));
		this.warehouseField.setMaxLength(32);
		this.warehouseField.setValue(ModConfig.get().activeWarehouse);
		this.warehouseField.setHint(Component.translatable("screen.storage-helper.config.warehouse_hint").withStyle(ChatFormatting.GRAY));
		this.addRenderableWidget(this.warehouseField);

		int buttonY = this.top + this.panelHeight - 26;
		int buttonWidth = 110;

		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> this.apply())
			.bounds(this.left + this.panelWidth - 10 - buttonWidth * 2 - 6, buttonY, buttonWidth, 20)
			.build());

		this.addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> this.cancel())
			.bounds(this.left + this.panelWidth - 10 - buttonWidth, buttonY, buttonWidth, 20)
			.build());
	}

	private int row(final int index) {
		return this.top + 24 + index * ROW_HEIGHT;
	}

	private EditBox addHex(final int y, final String value) {
		EditBox box = new EditBox(this.font, this.controlsX + SWATCH + 4, y, 78, 16, Component.empty());
		box.setMaxLength(7);
		box.setValue(value);
		this.addRenderableWidget(box);
		return box;
	}

	private void addNumeric(final int y, final java.util.function.Supplier<String> value, final java.util.function.IntConsumer adjust) {
		this.addRenderableWidget(Button.builder(Component.literal("-"), button -> adjust.accept(-1))
			.bounds(this.controlsX, y, 20, 16)
			.build());

		this.addRenderableWidget(Button.builder(Component.literal("+"), button -> adjust.accept(1))
			.bounds(this.controlsX + 118, y, 20, 16)
			.build());
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		ModConfig config = ModConfig.get();

		graphics.fill(this.left, this.top, this.left + this.panelWidth, this.top + this.panelHeight, COLOR_PANEL);
		graphics.outline(this.left, this.top, this.panelWidth, this.panelHeight, COLOR_BORDER);
		graphics.text(this.font, this.title, this.left + 10, this.top + 8, COLOR_TEXT);

		graphics.text(this.font, Component.translatable("screen.storage-helper.config.highlight_color"), this.left + 10, this.row(0) + 5, COLOR_TEXT);
		graphics.text(this.font, Component.translatable("screen.storage-helper.config.selection_color"), this.left + 10, this.row(1) + 5, COLOR_TEXT);
		graphics.text(this.font, Component.translatable("screen.storage-helper.config.hand_color"), this.left + 10, this.row(2) + 5, COLOR_TEXT);
		graphics.text(this.font, Component.translatable("screen.storage-helper.config.stroke"), this.left + 10, this.row(3) + 5, COLOR_TEXT);
		graphics.text(this.font, Component.translatable("screen.storage-helper.config.fill"), this.left + 10, this.row(4) + 5, COLOR_TEXT);
		graphics.text(this.font, Component.translatable("screen.storage-helper.config.duration"), this.left + 10, this.row(5) + 5, COLOR_TEXT);
		graphics.text(this.font, Component.translatable("screen.storage-helper.config.warehouse"), this.left + 10, this.row(8) + 5, COLOR_TEXT);

		this.extractSwatch(graphics, this.row(0), this.highlightField.getValue(), config.highlightColor);
		this.extractSwatch(graphics, this.row(1), this.selectionField.getValue(), config.selectionColor);
		this.extractSwatch(graphics, this.row(2), this.handField.getValue(), config.handColor);

		graphics.text(this.font, String.format(java.util.Locale.ROOT, "%.1f", config.strokeWidth), this.controlsX + 44, this.row(3) + 5, COLOR_TEXT);
		graphics.text(this.font, String.valueOf(config.fillAlpha), this.controlsX + 44, this.row(4) + 5, COLOR_TEXT);
		graphics.text(this.font, String.valueOf(config.highlightSeconds), this.controlsX + 44, this.row(5) + 5, COLOR_TEXT);

		graphics.text(this.font, Component.translatable("screen.storage-helper.config.colors_preview"), this.left + 10, this.top + this.panelHeight - 21, COLOR_TEXT_DIM);

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	private void extractSwatch(final GuiGraphicsExtractor graphics, final int y, final String raw, final String fallback) {
		int rgb = ModConfig.parseHex(raw, ModConfig.parseHex(fallback, 0xFFFFFF));
		graphics.fill(this.controlsX, y, this.controlsX + SWATCH, y + 18, COLOR_FIELD);
		graphics.fill(this.controlsX + 1, y + 1, this.controlsX + SWATCH - 1, y + 17, 0xFF000000 | rgb);
		graphics.outline(this.controlsX, y, SWATCH, 18, COLOR_BORDER);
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

		for (int row = 0; row < 3; row++) {
			int y = this.row(row);

			if (mouseX >= this.controlsX && mouseX < this.controlsX + SWATCH && mouseY >= y && mouseY < y + 18) {
				String next = ModConfig.nextPreset(this.fieldFor(row).getValue());
				this.fieldFor(row).setValue(next);
				return true;
			}
		}

		return false;
	}

	private EditBox fieldFor(final int row) {
		return switch (row) {
			case 0 -> this.highlightField;
			case 1 -> this.selectionField;
			default -> this.handField;
		};
	}

	private void apply() {
		ModConfig config = ModConfig.get();
		config.highlightColor = ModConfig.normalizeHex(this.highlightField.getValue(), config.highlightColor);
		config.selectionColor = ModConfig.normalizeHex(this.selectionField.getValue(), config.selectionColor);
		config.handColor = ModConfig.normalizeHex(this.handField.getValue(), config.handColor);

		String warehouse = this.warehouseField.getValue().trim();
		config.activeWarehouse = warehouse.isEmpty() ? "main" : warehouse;

		config.save();
		this.minecraft.gui.setScreen(this.parent);
	}

	private void cancel() {
		ModConfig config = ModConfig.get();
		config.highlightColor = this.originalHighlight;
		config.selectionColor = this.originalSelection;
		config.handColor = this.originalHand;
		config.strokeWidth = this.originalStroke;
		config.fillAlpha = this.originalFill;
		config.highlightSeconds = this.originalSeconds;
		config.handHighlight = this.originalHandEnabled;
		config.actionBarHints = this.originalHints;
		config.activeWarehouse = this.originalWarehouse;
		this.minecraft.gui.setScreen(this.parent);
	}

	@Override
	public void onClose() {
		this.cancel();
	}

	/** Список строк-подсказок не нужен, но полезен для отладки. */
	public static List<String> debugRows() {
		return new ArrayList<>();
	}
}
