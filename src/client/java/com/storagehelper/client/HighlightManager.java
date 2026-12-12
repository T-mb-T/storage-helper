package com.storagehelper.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.Util;

import com.storagehelper.client.data.Region;

/**
 * Зоны, подсвеченные в мире после поиска. Живут ограниченное время,
 * чтобы игрок не оставался с вечными рамками.
 */
public final class HighlightManager {
	private static List<Region> highlighted = new ArrayList<>();
	private static String query = "";
	private static long expiresAt;

	private HighlightManager() {
	}

	private static long duration() {
		return com.storagehelper.client.config.ModConfig.get().highlightDurationMs();
	}

	public static void highlight(final String searchQuery, final List<Region> regions) {
		highlighted = new ArrayList<>(regions);
		query = searchQuery;
		expiresAt = Util.getMillis() + duration();
	}

	/** Добавляет зону к подсветке, не убирая уже подсвеченные. */
	public static void add(final Region region) {
		// Если прошлая подсветка уже истекла, начинаем список заново,
		// иначе старые зоны «оживут» вместе с новой.
		if (!isActive()) {
			highlighted.clear();
		}

		if (!highlighted.contains(region)) {
			highlighted.add(region);
		}

		expiresAt = Util.getMillis() + duration();
	}

	/** Убирает зону из подсветки. */
	public static void remove(final Region region) {
		highlighted.remove(region);
	}

	/**
	 * Переключает подсветку зоны: включена → выключить, выключена → включить.
	 *
	 * @return {@code true}, если зона теперь подсвечена
	 */
	public static boolean toggle(final Region region) {
		if (!isActive()) {
			highlighted.clear();
		}

		boolean nowHighlighted;

		if (highlighted.remove(region)) {
			nowHighlighted = false;
		} else {
			highlighted.add(region);
			nowHighlighted = true;
		}

		expiresAt = Util.getMillis() + duration();
		return nowHighlighted;
	}

	public static boolean isHighlighted(final Region region) {
		return isActive() && highlighted.contains(region);
	}

	public static void clear() {
		highlighted = new ArrayList<>();
		query = "";
		expiresAt = 0L;
	}

	public static boolean isActive() {
		return !highlighted.isEmpty() && Util.getMillis() < expiresAt;
	}

	/** Актуальные зоны для отрисовки; по истечении времени список пуст. */
	public static List<Region> active() {
		return isActive() ? highlighted : List.of();
	}

	public static String query() {
		return query;
	}

	/** Сколько миллисекунд подсветка ещё проживёт. */
	public static long remainingMs() {
		return Math.max(0L, expiresAt - Util.getMillis());
	}
}
