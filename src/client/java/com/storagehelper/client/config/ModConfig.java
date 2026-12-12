package com.storagehelper.client.config;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

import com.storagehelper.StorageHelper;

/**
 * Настройки мода. Лежат в {@code config/storage-helper/config.json} и правятся
 * через экран настроек (в т.ч. из Mod Menu).
 */
public final class ModConfig {
	/** Пресеты, по которым щёлкает клик по цветному квадратику. */
	public static final List<String> COLOR_PRESETS = List.of(
		"#46E05A", // зелёный
		"#FFC24A", // оранжевый
		"#55C8FF", // голубой
		"#FF6B6B", // красный
		"#C77DFF", // фиолетовый
		"#FFFFFF", // белый
		"#FF4FD8", // розовый
		"#E8E86B"  // жёлтый
	);

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ModConfig instance;

	/** Цвет контура подсветки зон. */
	public String highlightColor = "#46E05A";
	/** Цвет рамки предпросмотра выделения. */
	public String selectionColor = "#FFC24A";
	/** Цвет зон, которые подходят под предмет в руке. */
	public String handColor = "#55C8FF";

	/** Толщина линии контура. */
	public float strokeWidth = 2.5F;
	/** Прозрачность заливки (0 — без заливки, 255 — непрозрачная). */
	public int fillAlpha = 60;
	/** Сколько секунд держится подсветка. */
	public int highlightSeconds = 30;

	/** Подсвечивать зоны, в которых настроен предмет из руки. */
	public boolean handHighlight = true;
	/** Показывать короткие подсказки над хотбаром. */
	public boolean actionBarHints = true;

	/** Активный склад: подсветка и выбор предмета работают только с ним. */
	public String activeWarehouse = "main";

	private ModConfig() {
	}

	public static ModConfig get() {
		if (instance == null) {
			instance = load();
		}

		return instance;
	}

	public static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("storage-helper").resolve("config.json");
	}

	private static ModConfig load() {
		Path file = file();

		if (Files.isRegularFile(file)) {
			try (Reader reader = Files.newBufferedReader(file)) {
				ModConfig loaded = GSON.fromJson(reader, ModConfig.class);

				if (loaded != null) {
					loaded.sanitize();
					return loaded;
				}
			} catch (Exception e) {
				StorageHelper.LOGGER.error("Не удалось прочитать настройки {}", file, e);
			}
		}

		ModConfig fresh = new ModConfig();
		fresh.save();
		return fresh;
	}

	public void save() {
		this.sanitize();

		try {
			Path file = file();
			Files.createDirectories(file.getParent());

			try (Writer writer = Files.newBufferedWriter(file)) {
				GSON.toJson(this, writer);
			}
		} catch (Exception e) {
			StorageHelper.LOGGER.error("Не удалось сохранить настройки", e);
		}
	}

	private void sanitize() {
		this.highlightColor = normalizeHex(this.highlightColor, "#46E05A");
		this.selectionColor = normalizeHex(this.selectionColor, "#FFC24A");
		this.handColor = normalizeHex(this.handColor, "#55C8FF");
		this.strokeWidth = Math.max(0.5F, Math.min(10.0F, this.strokeWidth));
		this.fillAlpha = Math.max(0, Math.min(255, this.fillAlpha));
		this.highlightSeconds = Math.max(3, Math.min(600, this.highlightSeconds));

		if (this.activeWarehouse == null || this.activeWarehouse.isBlank()) {
			this.activeWarehouse = "main";
		}

		this.activeWarehouse = this.activeWarehouse.trim();
	}

	// --- цвета ---

	public long highlightDurationMs() {
		return this.highlightSeconds * 1000L;
	}

	/** Контур подсветки: RGB + полная альфа. */
	public int highlightStroke() {
		return 0xFF000000 | rgb(this.highlightColor);
	}

	public int selectionStroke() {
		return 0xFF000000 | rgb(this.selectionColor);
	}

	public int handStroke() {
		return 0xFF000000 | rgb(this.handColor);
	}

	public int highlightFill() {
		return (this.fillAlpha & 0xFF) << 24 | rgb(this.highlightColor);
	}

	public int selectionFill() {
		return (this.fillAlpha & 0xFF) << 24 | rgb(this.selectionColor);
	}

	public int handFill() {
		return (this.fillAlpha & 0xFF) << 24 | rgb(this.handColor);
	}

	public static int rgb(final String hex) {
		return parseHex(hex, 0xFFFFFF);
	}

	/** Разбирает {@code #RRGGBB}, {@code RRGGBB} или {@code #AARRGGBB} (альфа отбрасывается). */
	public static int parseHex(final String raw, final int fallback) {
		if (raw == null) {
			return fallback;
		}

		String cleaned = raw.trim();

		if (cleaned.startsWith("#")) {
			cleaned = cleaned.substring(1);
		}

		cleaned = cleaned.replaceAll("[^0-9a-fA-F]", "");

		if (cleaned.length() == 8) {
			cleaned = cleaned.substring(2);
		}

		if (cleaned.length() != 6) {
			return fallback;
		}

		try {
			return Integer.parseInt(cleaned, 16) & 0xFFFFFF;
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	public static String toHex(final int rgb) {
		return String.format(Locale.ROOT, "#%06X", rgb & 0xFFFFFF);
	}

	public static String normalizeHex(final String raw, final String fallback) {
		int value = parseHex(raw, -1);
		return value < 0 ? fallback : toHex(value);
	}

	/** Следующий пресет по кругу — для клика по цветному квадратику. */
	public static String nextPreset(final String current) {
		int rgb = rgb(current);
		int index = COLOR_PRESETS.indexOf(toHex(rgb));
		return COLOR_PRESETS.get((index + 1) % COLOR_PRESETS.size());
	}
}
