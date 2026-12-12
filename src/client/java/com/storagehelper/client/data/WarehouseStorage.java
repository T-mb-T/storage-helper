package com.storagehelper.client.data;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/**
 * Чтение и запись склада в {@code config/storage-helper/<worldKey>.json}.
 *
 * <p>Данные полностью локальные — сервер о них ничего не знает.
 */
public final class WarehouseStorage {
	private static final Gson GSON = new GsonBuilder()
		.setPrettyPrinting()
		.disableHtmlEscaping()
		.registerTypeAdapter(Identifier.class, new IdentifierAdapter())
		.registerTypeAdapter(BlockPos.class, new BlockPosAdapter())
		.create();

	private WarehouseStorage() {
	}

	public static Path directory() {
		return FabricLoader.getInstance().getConfigDir().resolve("storage-helper");
	}

	public static Path fileFor(final String worldKey) {
		return directory().resolve(worldKey + ".json");
	}

	/**
	 * Загружает склад для указанного мира. Любая проблема (нет файла, битый JSON)
	 * приводит к пустому складу — мод не должен ронять игру из-за конфига.
	 */
	public static WarehouseData load(final String worldKey) {
		Path file = fileFor(worldKey);

		if (!Files.isRegularFile(file)) {
			return new WarehouseData();
		}

		try (Reader reader = Files.newBufferedReader(file)) {
			WarehouseData data = GSON.fromJson(reader, WarehouseData.class);
			return sanitize(data);
		} catch (Exception e) {
			com.storagehelper.StorageHelper.LOGGER.error("Не удалось прочитать {} — начинаем с пустого склада", file, e);
			return new WarehouseData();
		}
	}

	public static boolean save(final String worldKey, final WarehouseData data) {
		Path file = fileFor(worldKey);

		try {
			Files.createDirectories(file.getParent());

			try (Writer writer = Files.newBufferedWriter(file)) {
				GSON.toJson(data, writer);
			}

			return true;
		} catch (IOException e) {
			com.storagehelper.StorageHelper.LOGGER.error("Не удалось сохранить {}", file, e);
			return false;
		}
	}

	/** Чинит то, что могло пострадать при ручном редактировании файла. */
	private static WarehouseData sanitize(final WarehouseData data) {
		if (data == null) {
			return new WarehouseData();
		}

		if (data.regions == null) {
			data.regions = new ArrayList<>();
		}

		List<Region> valid = new ArrayList<>(data.regions.size());

		for (Region region : data.regions) {
			if (region == null) {
				continue;
			}

			if (region.pos1 == null) {
				region.pos1 = BlockPos.ZERO;
			}

			if (region.pos2 == null) {
				region.pos2 = BlockPos.ZERO;
			}

			if (region.dimension == null) {
				region.dimension = Identifier.withDefaultNamespace("overworld");
			}

			if (region.items == null) {
				region.items = new ArrayList<>();
			}

			region.items.removeIf(item -> item == null);

			if (region.name == null) {
				region.name = "";
			}

			if (region.warehouse == null || region.warehouse.isBlank()) {
				region.warehouse = "main";
			}

			region.warehouse = region.warehouse.trim();

			valid.add(region);
		}

		data.regions = valid;
		return data;
	}

	/** {@code "minecraft:stone"} в JSON — читаемо и правится руками. */
	private static final class IdentifierAdapter extends TypeAdapter<Identifier> {
		@Override
		public void write(final JsonWriter out, final Identifier value) throws IOException {
			if (value == null) {
				out.nullValue();
			} else {
				out.value(value.toString());
			}
		}

		@Override
		public Identifier read(final JsonReader in) throws IOException {
			if (in.peek() == JsonToken.NULL) {
				in.nextNull();
				return null;
			}

			String raw = in.nextString();
			Identifier parsed = Identifier.tryParse(raw);

			if (parsed == null) {
				com.storagehelper.StorageHelper.LOGGER.warn("Пропущен некорректный идентификатор: {}", raw);
			}

			return parsed;
		}
	}

	/** Позиция пишется компактным массивом {@code [x, y, z]}. */
	private static final class BlockPosAdapter extends TypeAdapter<BlockPos> {
		@Override
		public void write(final JsonWriter out, final BlockPos value) throws IOException {
			if (value == null) {
				out.nullValue();
				return;
			}

			out.beginArray();
			out.value(value.getX());
			out.value(value.getY());
			out.value(value.getZ());
			out.endArray();
		}

		@Override
		public BlockPos read(final JsonReader in) throws IOException {
			JsonToken token = in.peek();

			if (token == JsonToken.NULL) {
				in.nextNull();
				return null;
			}

			if (token == JsonToken.BEGIN_ARRAY) {
				in.beginArray();
				int x = in.nextInt();
				int y = in.nextInt();
				int z = in.nextInt();
				in.endArray();
				return new BlockPos(x, y, z);
			}

			// Ручная правка могла превратить массив в объект {"x":..,"y":..,"z":..}
			JsonElement element = GSON.fromJson(in, JsonElement.class);

			if (element != null && element.isJsonObject()) {
				JsonElement x = element.getAsJsonObject().get("x");
				JsonElement y = element.getAsJsonObject().get("y");
				JsonElement z = element.getAsJsonObject().get("z");

				if (x != null && y != null && z != null) {
					return new BlockPos(x.getAsInt(), y.getAsInt(), z.getAsInt());
				}
			}

			return BlockPos.ZERO;
		}
	}
}
