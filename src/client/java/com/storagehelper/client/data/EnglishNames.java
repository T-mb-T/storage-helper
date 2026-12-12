package com.storagehelper.client.data;

import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

/**
 * Английские названия предметов из {@code en_us.json}.
 *
 * <p>Нужны, чтобы игрок мог искать «deepslate bricks» даже если игра
 * запущена на русском (и наоборот) — перевод зависит от файла языковых
 * ресурсов, а не от текущего языка игры.
 */
public final class EnglishNames {
	private static final Map<String, String> NAMES = new HashMap<>();

	private static boolean loaded;
	private static boolean failed;

	private EnglishNames() {
	}

	/** @return английское название по ключу перевода или {@code null}. */
	public static String get(final String translationKey) {
		ensureLoaded();
		return NAMES.get(translationKey);
	}

	private static void ensureLoaded() {
		if (loaded || failed) {
			return;
		}

		Minecraft client = Minecraft.getInstance();

		if (client.getResourceManager() == null) {
			return;
		}

		try {
			Resource resource = client.getResourceManager()
				.getResource(Identifier.withDefaultNamespace("lang/en_us.json"))
				.orElse(null);

			if (resource == null) {
				failed = true;
				return;
			}

			JsonObject json = JsonParser.parseString(resource.readAllAsString()).getAsJsonObject();

			for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
				if (entry.getValue().isJsonPrimitive()) {
					NAMES.put(entry.getKey(), entry.getValue().getAsString());
				}
			}

			loaded = true;
		} catch (Exception e) {
			failed = true;
			com.storagehelper.StorageHelper.LOGGER.warn("Не удалось прочитать en_us.json для поиска", e);
		}
	}

	/** Сбрасывает кэш (например, после перезагрузки ресурсов). */
	public static void invalidate() {
		NAMES.clear();
		loaded = false;
		failed = false;
	}
}
