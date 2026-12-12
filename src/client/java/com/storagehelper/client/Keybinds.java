package com.storagehelper.client;

import com.mojang.blaze3d.platform.InputConstants;

import com.storagehelper.StorageHelper;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;

import net.minecraft.client.KeyMapping;

/**
 * Клавиши мода:
 * <ul>
 *   <li>{@code V} — выделить зону;</li>
 *   <li>{@code H} — отладочный список зон;</li>
 *   <li>{@code G} — выбор предмета (подсветить зоны активного склада);</li>
 *   <li>{@code J} — настройки мода.</li>
 * </ul>
 */
public final class Keybinds {
	/** Своя категория в настройках управления. */
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(StorageHelper.id("main"));

	public static KeyMapping select;

	public static KeyMapping search;

	public static KeyMapping picker;

	public static KeyMapping config;

	private Keybinds() {
	}

	public static void register() {
		select = register("key.storage-helper.select", InputConstants.KEY_V);
		search = register("key.storage-helper.search", InputConstants.KEY_H);
		picker = register("key.storage-helper.picker", InputConstants.KEY_G);
		config = register("key.storage-helper.config", InputConstants.KEY_J);
	}

	private static KeyMapping register(final String name, final int key) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYBOARD, key, CATEGORY));
	}
}
