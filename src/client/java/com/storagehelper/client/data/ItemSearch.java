package com.storagehelper.client.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/**
 * Поиск предметов по зонам склада: по локализованному имени, по английскому
 * названию и по самому id ({@code minecraft:deepslate_bricks}).
 */
public final class ItemSearch {
	private ItemSearch() {
	}

	/** Результат поиска: зона и те её предметы, которые подошли под запрос. */
	public record Match(Region region, List<Identifier> items) {
	}

	public static String normalize(final String raw) {
		if (raw == null) {
			return "";
		}

		return raw.toLowerCase(Locale.ROOT).replace('_', ' ').trim();
	}

	public static List<Match> search(final String rawQuery) {
		String query = normalize(rawQuery);
		List<Match> result = new ArrayList<>();

		if (query.isEmpty()) {
			return result;
		}

		for (Region region : WarehouseManager.regions()) {
			List<Identifier> matched = new ArrayList<>();

			for (Identifier id : region.items) {
				if (matches(id, query)) {
					matched.add(id);
				}
			}

			if (!matched.isEmpty() || normalize(region.name).contains(query)) {
				result.add(new Match(region, matched));
			}
		}

		return result;
	}

	public static boolean matches(final Identifier id, final String normalizedQuery) {
		if (normalizedQuery.isEmpty()) {
			return true;
		}

		if (normalize(id.getPath()).contains(normalizedQuery)) {
			return true;
		}

		Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id);

		if (item == null) {
			return false;
		}

		if (normalize(ItemFamilies.displayName(id)).contains(normalizedQuery)) {
			return true;
		}

		// Игра может быть на русском, а игрок — искать по-английски (и наоборот).
		String english = EnglishNames.get(item.getDescriptionId());
		return english != null && normalize(english).contains(normalizedQuery);
	}
}
