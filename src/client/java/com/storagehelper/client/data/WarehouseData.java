package com.storagehelper.client.data;

import java.util.ArrayList;
import java.util.List;

/**
 * Полный склад одного мира/сервера: просто список зон.
 * Именно этот объект сериализуется в JSON.
 */
public final class WarehouseData {
	/** Версия формата файла — пригодится для миграций. */
	public int version = 1;
	/** Все зоны склада. */
	public List<Region> regions = new ArrayList<>();

	public boolean isEmpty() {
		return this.regions.isEmpty();
	}
}
