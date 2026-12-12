package com.storagehelper.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import com.storagehelper.client.config.ModConfig;
import com.storagehelper.client.data.Region;
import com.storagehelper.client.data.WarehouseManager;

/**
 * Режим «предмет в руке»: подсвечивает зоны склада, в которых настроен предмет,
 * который игрок сейчас держит.
 *
 * <p>Содержимое сундуков клиенту недоступно, поэтому сверяем предмет с тем,
 * что игрок сам прописал зонам в настройках.
 */
public final class HandHighlight {
	private static List<Region> matches = new ArrayList<>();
	private static Identifier lastItem;

	private HandHighlight() {
	}

	/** Вызывается каждый клиентский тик. */
	public static void tick(final Minecraft client) {
		if (!ModConfig.get().handHighlight) {
			clear();
			return;
		}

		if (client.player == null || client.level == null) {
			clear();
			return;
		}

		ItemStack held = client.player.getMainHandItem();

		if (held.isEmpty()) {
			clear();
			return;
		}

		Identifier heldId = BuiltInRegistries.ITEM.getKey(held.getItem());

		if (heldId == null) {
			clear();
			return;
		}

		Identifier dimension = client.level.dimension().identifier();
		String warehouse = ModConfig.get().activeWarehouse;
		List<Region> found = new ArrayList<>();

		for (Region region : WarehouseManager.regionsIn(dimension, warehouse)) {
			if (region.contains(heldId)) {
				found.add(region);
			}
		}

		matches = found;
		lastItem = heldId;
	}

	public static void clear() {
		matches = new ArrayList<>();
		lastItem = null;
	}

	public static List<Region> matches() {
		return matches;
	}

	public static Identifier lastItem() {
		return lastItem;
	}

	public static boolean isActive() {
		return !matches.isEmpty();
	}
}
