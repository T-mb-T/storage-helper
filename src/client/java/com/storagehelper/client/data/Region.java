package com.storagehelper.client.data;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

/**
 * Одна складская зона: параллелепипед, заданный двумя противоположными углами,
 * плюс список предметов, которые в этой зоне хранятся.
 *
 * <p>Поля публичные и не final — этого требует Gson (см. {@link WarehouseStorage}).
 */
public final class Region {
	/** Отображаемое имя зоны, придумывается игроком ("Булыжник", "Редстоун-склад"...). */
	public String name = "";
	/** Первый угол зоны. */
	public BlockPos pos1 = BlockPos.ZERO;
	/** Второй угол зоны. */
	public BlockPos pos2 = BlockPos.ZERO;
	/** Измерение, в котором находится зона. */
	public Identifier dimension = Identifier.withDefaultNamespace("overworld");
	/** К какому складу относится зона (на одном сервере их может быть несколько). */
	public String warehouse = "main";
	/** Предметы, которые должны лежать в этой зоне. */
	public List<Identifier> items = new ArrayList<>();

	public Region() {
	}

	public Region(final String name, final BlockPos pos1, final BlockPos pos2, final Identifier dimension) {
		this.name = name;
		this.pos1 = pos1;
		this.pos2 = pos2;
		this.dimension = dimension;
	}

	public BlockPos min() {
		return new BlockPos(
			Math.min(this.pos1.getX(), this.pos2.getX()),
			Math.min(this.pos1.getY(), this.pos2.getY()),
			Math.min(this.pos1.getZ(), this.pos2.getZ())
		);
	}

	public BlockPos max() {
		return new BlockPos(
			Math.max(this.pos1.getX(), this.pos2.getX()),
			Math.max(this.pos1.getY(), this.pos2.getY()),
			Math.max(this.pos1.getZ(), this.pos2.getZ())
		);
	}

	/** Ограничивающая рамка, покрывающая все блоки зоны целиком (включительно). */
	public AABB aabb() {
		return AABB.encapsulatingFullBlocks(this.min(), this.max());
	}

	public int volume() {
		BlockPos min = this.min();
		BlockPos max = this.max();
		return (max.getX() - min.getX() + 1) * (max.getY() - min.getY() + 1) * (max.getZ() - min.getZ() + 1);
	}

	/** Центр зоны — используется для подписи над зоной. */
	public BlockPos center() {
		BlockPos min = this.min();
		BlockPos max = this.max();
		return new BlockPos(
			(min.getX() + max.getX()) / 2,
			(min.getY() + max.getY()) / 2,
			(min.getZ() + max.getZ()) / 2
		);
	}

	public boolean contains(final Identifier item) {
		return this.items.contains(item);
	}

	public void add(final Identifier item) {
		if (!this.items.contains(item)) {
			this.items.add(item);
		}
	}

	public void remove(final Identifier item) {
		this.items.remove(item);
	}

	@Override
	public String toString() {
		return "Region[" + this.name + " @ " + this.min().toShortString() + ".." + this.max().toShortString() + ", items=" + this.items.size() + "]";
	}
}
