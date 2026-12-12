package com.storagehelper.client.data;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.resources.Identifier;

import com.storagehelper.client.config.ModConfig;

/**
 * Единственная точка доступа к «текущему» складу: сам подгружает нужный JSON
 * при входе в мир и сохраняет его при выходе.
 */
public final class WarehouseManager {
	private static String worldKey;
	private static WarehouseData data = new WarehouseData();

	private WarehouseManager() {
	}

	/** Вызывается при входе в мир (в т.ч. на сервер). */
	public static void onJoin() {
		String key = WorldKey.current();

		if (key == null) {
			worldKey = null;
			data = new WarehouseData();
			return;
		}

		if (key.equals(worldKey)) {
			return;
		}

		worldKey = key;
		data = WarehouseStorage.load(key);
		com.storagehelper.StorageHelper.LOGGER.info("Загружен склад {}: зон — {}", key, data.regions.size());
	}

	/** Вызывается при выходе из мира. */
	public static void onDisconnect() {
		save();
		worldKey = null;
		data = new WarehouseData();
	}

	public static boolean isLoaded() {
		return worldKey != null;
	}

	public static String worldKey() {
		return worldKey;
	}

	public static WarehouseData data() {
		// Страховка: если событие входа почему-то не пришло, подгружаемся лениво.
		if (worldKey == null) {
			onJoin();
		}

		return data;
	}

	public static List<Region> regions() {
		return data().regions;
	}

	public static void addRegion(final Region region) {
		data().regions.add(region);
		save();
	}

	public static void removeRegion(final Region region) {
		data().regions.remove(region);
		save();
	}

	/** Зоны, подходящие под фильтр (обычно — по измерению игрока). */
	public static List<Region> regionsMatching(final Predicate<Region> filter) {
		List<Region> result = new ArrayList<>();

		for (Region region : regions()) {
			if (filter.test(region)) {
				result.add(region);
			}
		}

		return result;
	}

	public static List<Region> regionsIn(final Identifier dimension) {
		return regionsMatching(region -> dimension.equals(region.dimension));
	}

	/** Зоны указанного склада в указанном измерении. */
	public static List<Region> regionsIn(final Identifier dimension, final String warehouse) {
		return regionsMatching(region -> dimension.equals(region.dimension) && warehouse.equals(region.warehouse));
	}

	/** Все склады, которые встречаются в зонах (плюс «main» и активный из настроек). */
	public static List<String> warehouses() {
		Set<String> names = new LinkedHashSet<>();
		names.add("main");
		names.add(ModConfig.get().activeWarehouse);

		for (Region region : regions()) {
			if (region.warehouse != null && !region.warehouse.isBlank()) {
				names.add(region.warehouse);
			}
		}

		return new ArrayList<>(names);
	}

	public static boolean save() {
		if (worldKey == null) {
			return false;
		}

		return WarehouseStorage.save(worldKey, data);
	}
}
