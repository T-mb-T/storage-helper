package com.storagehelper.client.data;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Разворачивает один предмет в «семейство» блоков того же материала:
 * {@code deepslate_bricks} → плита, ступени, стены, забор, кнопка…
 *
 * <p>Работает по эвристике над путём идентификатора, но ничего не выдумывает:
 * в результат попадают только реально существующие предметы.
 */
public final class ItemFamilies {
	/** Формы, которые считаются «тем же материалом» в другой геометрии. */
	private static final String[] SHAPE_SUFFIXES = {
		"_hanging_sign",
		"_pressure_plate",
		"_fence_gate",
		"_trapdoor",
		"_stairs",
		"_button",
		"_slab",
		"_wall",
		"_fence",
		"_door",
		"_sign",
		"_carpet",
		"_pane",
		"_bars"
	};

	private static final String PLANKS_SUFFIX = "_planks";

	private static final String WOOL_SUFFIX = "_wool";

	private static final Map<Identifier, ItemStack> STACKS = new java.util.HashMap<>();

	private static List<Identifier> cachedAll;

	private static List<Identifier> cachedCreative;

	private ItemFamilies() {
	}

	/**
	 * @return выбранный предмет плюс все существующие «формы» того же материала.
	 */
	public static List<Identifier> expand(final Identifier selected) {
		Set<Identifier> result = new LinkedHashSet<>();
		result.add(selected);

		for (Identifier candidate : candidates(selected)) {
			if (BuiltInRegistries.ITEM.containsKey(candidate)) {
				result.add(candidate);
			}
		}

		return new ArrayList<>(result);
	}

	/** Кандидаты без проверки на существование (удобно для тестов). */
	public static Set<Identifier> candidates(final Identifier selected) {
		String path = selected.getPath();
		Set<String> stems = new LinkedHashSet<>();
		stems.add(path);

		String stripped = stripShape(path);

		if (!stripped.equals(path)) {
			stems.add(stripped);
		}

		// Доска — «базовый» блок дерева, поэтому oak_planks должен дать oak_slab, а не oak_planks_slab.
		for (String stem : new ArrayList<>(stems)) {
			if (stem.endsWith(PLANKS_SUFFIX)) {
				stems.add(stem.substring(0, stem.length() - PLANKS_SUFFIX.length()));
			}
		}

		// deepslate_bricks → deepslate_brick, stone_bricks → stone_brick.
		for (String stem : new ArrayList<>(stems)) {
			if (stem.endsWith("s")) {
				stems.add(stem.substring(0, stem.length() - 1));
			} else {
				stems.add(stem + "s");
			}
		}

		Set<Identifier> names = new LinkedHashSet<>();

		for (String stem : stems) {
			if (stem.isEmpty()) {
				continue;
			}

			names.add(Identifier.fromNamespaceAndPath(selected.getNamespace(), stem));

			for (String shape : SHAPE_SUFFIXES) {
				names.add(Identifier.fromNamespaceAndPath(selected.getNamespace(), stem + shape));
			}

			// Шерсть и ковёр — один материал, но ковёр называется не «<цвет>_wool_carpet».
			if (stem.endsWith(WOOL_SUFFIX)) {
				names.add(Identifier.fromNamespaceAndPath(selected.getNamespace(), stem.substring(0, stem.length() - WOOL_SUFFIX.length()) + "_carpet"));
			}
		}

		return names;
	}

	private static String stripShape(final String path) {
		for (String shape : SHAPE_SUFFIXES) {
			if (path.endsWith(shape) && path.length() > shape.length()) {
				return path.substring(0, path.length() - shape.length());
			}
		}

		return path;
	}

	/**
	 * Человеческое имя предмета на текущем языке игры.
	 * Вне мира/String без загруженных ресурсов вернёт ключ перевода — это нормально.
	 */
	public static String displayName(final Identifier id) {
		Item item = BuiltInRegistries.ITEM.getValue(id);

		if (item == null) {
			return id.toString();
		}

		// ItemStack, а не строка: имя должно переводиться на текущий язык каждый раз.
		return stack(id).getHoverName().getString();
	}

	/** Кэшированный {@link ItemStack} без компонентов — используется только для показа. */
	public static ItemStack stack(final Identifier id) {
		ItemStack cached = STACKS.get(id);

		if (cached != null) {
			return cached;
		}

		Item item = BuiltInRegistries.ITEM.getValue(id);

		if (item == null) {
			return ItemStack.EMPTY;
		}

		ItemStack created = new ItemStack(item);
		STACKS.put(id, created);
		return created;
	}

	/** Нормализация строки поиска (нижний регистр, {@code _} → пробел). */
	public static String normalizeForFilter(final String raw) {
		return ItemSearch.normalize(raw);
	}

	/** Подходит ли предмет под уже нормализованный фильтр. */
	public static boolean matchesFilter(final Identifier id, final String normalizedFilter) {
		return ItemSearch.matches(id, normalizedFilter);
	}

	/**
	 * Все предметы, которые вообще имеет смысл показывать в меню выбора.
	 * Реестр после загрузки игры не меняется, поэтому список кэшируется.
	 */
	public static List<Identifier> allItems() {
		if (cachedAll == null) {
			List<Identifier> result = new ArrayList<>();

			for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
				if (!stack(id).isEmpty()) {
					result.add(id);
				}
			}

			cachedAll = java.util.Collections.unmodifiableList(result);
		}

		return cachedAll;
	}

	/**
	 * Порядок предметов как в креативном меню — во вкладке «поиск» с иконкой компаса.
	 *
	 * <p>Содержимое вкладки строит сам Minecraft ({@link CreativeModeTabs#tryRebuildTabContents}),
	 * поэтому порядок в точности совпадает с креативным инвентарём. Дубликаты
	 * (зелья, книги с разными компонентами) схлопываются по id предмета, а предметы,
	 * которые мод не показывает в креативе, всё равно добираются из реестра в конце.
	 */
	public static List<Identifier> creativeOrder() {
		if (cachedCreative != null) {
			return cachedCreative;
		}

		Set<Identifier> ordered = new LinkedHashSet<>();
		Minecraft client = Minecraft.getInstance();

		if (client.player != null && client.level != null) {
			try {
				FeatureFlagSet flags = client.getConnection() != null
					? client.getConnection().enabledFeatures()
					: FeatureFlags.VANILLA_SET;

				CreativeModeTabs.tryRebuildTabContents(flags, client.player.canUseGameMasterBlocks(), client.level.registryAccess());

				for (ItemStack stack : CreativeModeTabs.searchTab().getDisplayItems()) {
					Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());

					if (id != null) {
						ordered.add(id);
					}
				}
			} catch (Exception e) {
				com.storagehelper.StorageHelper.LOGGER.warn("Не удалось получить порядок креативных вкладок, берём порядок реестра", e);
			}
		}

		for (Identifier id : allItems()) {
			ordered.add(id);
		}

		cachedCreative = List.copyOf(ordered);
		return cachedCreative;
	}

	/** Сброс кэшей — например, при перезагрузке ресурсов/датапаков. */
	public static void invalidate() {
		cachedAll = null;
		cachedCreative = null;
		STACKS.clear();
	}
}
