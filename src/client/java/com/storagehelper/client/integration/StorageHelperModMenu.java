package com.storagehelper.client.integration;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

import com.storagehelper.client.screens.ConfigScreen;

/** Интеграция с Mod Menu: кнопка «Настроить» в списке модов. */
public class StorageHelperModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return parent -> new ConfigScreen(parent);
	}
}
