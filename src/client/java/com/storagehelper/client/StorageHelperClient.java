package com.storagehelper.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

import net.minecraft.client.Minecraft;

import com.storagehelper.StorageHelper;
import com.storagehelper.client.config.ModConfig;
import com.storagehelper.client.data.WarehouseManager;
import com.storagehelper.client.render.RegionRenderer;
import com.storagehelper.client.screens.BlockPickerScreen;
import com.storagehelper.client.screens.ConfigScreen;
import com.storagehelper.client.screens.RegionListScreen;

/** Точка входа клиентского мода. */
public class StorageHelperClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModConfig.get();
		Keybinds.register();
		RegionRenderer.register();

		ClientTickEvents.END_CLIENT_TICK.register(StorageHelperClient::onEndTick);
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> WarehouseManager.onJoin());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			WarehouseManager.onDisconnect();
			HandHighlight.clear();
		});

		StorageHelper.LOGGER.info("Storage Helper загружен");
	}

	private static void onEndTick(final Minecraft client) {
		boolean inGame = client.player != null && client.level != null && client.gui.screen() == null;

		// Очередь нажатий вычитываем всегда, иначе клик «накопится» и сработает
		// уже после закрытия окна.
		while (Keybinds.select != null && Keybinds.select.consumeClick()) {
			if (inGame) {
				SelectionManager.toggle();
			}
		}

		while (Keybinds.search != null && Keybinds.search.consumeClick()) {
			if (inGame) {
				client.gui.setScreen(new RegionListScreen());
			}
		}

		while (Keybinds.picker != null && Keybinds.picker.consumeClick()) {
			if (inGame) {
				client.gui.setScreen(new BlockPickerScreen(null));
			}
		}

		while (Keybinds.config != null && Keybinds.config.consumeClick()) {
			client.gui.setScreen(new ConfigScreen(client.gui.screen()));
		}

		HandHighlight.tick(client);
	}
}
