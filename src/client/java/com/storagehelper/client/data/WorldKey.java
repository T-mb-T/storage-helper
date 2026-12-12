package com.storagehelper.client.data;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;

/**
 * Ключ мира, под которым хранится отдельный JSON: {@code mp_<ip>} для серверов
 * и {@code sp_<имя мира>} для одиночной игры.
 *
 * <p>Так планы складов с разных серверов не перемешиваются.
 */
public final class WorldKey {
	private WorldKey() {
	}

	/** @return ключ текущего мира либо {@code null}, если игрок ещё не в мире. */
	public static String current() {
		Minecraft client = Minecraft.getInstance();
		ServerData server = client.getCurrentServer();

		if (server != null) {
			String address = server.ip;

			if (address == null || address.isBlank()) {
				address = server.name;
			}

			return "mp_" + sanitize(address);
		}

		IntegratedServer singleplayer = client.getSingleplayerServer();

		if (singleplayer != null) {
			String name;

			try {
				name = singleplayer.getWorldData().getLevelName();
			} catch (Exception e) {
				name = "world";
			}

			return "sp_" + sanitize(name);
		}

		return null;
	}

	/** Приводит произвольную строку к безопасному имени файла. */
	public static String sanitize(final String raw) {
		String cleaned = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]+", "_");

		while (cleaned.startsWith("_")) {
			cleaned = cleaned.substring(1);
		}

		while (cleaned.endsWith("_")) {
			cleaned = cleaned.substring(0, cleaned.length() - 1);
		}

		if (cleaned.isEmpty()) {
			cleaned = "unknown";
		}

		return cleaned.length() > 120 ? cleaned.substring(0, 120) : cleaned;
	}
}
