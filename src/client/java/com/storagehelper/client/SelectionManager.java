package com.storagehelper.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import com.storagehelper.client.data.Region;
import com.storagehelper.client.screens.RegionConfigScreen;

/**
 * Выделение зоны двумя углами по клавише {@code V}.
 *
 * <p>Первый клик запоминает угол, второй — открывает окно настройки предметов.
 */
public final class SelectionManager {
	/** Первый угол будущей зоны. */
	private static BlockPos pos1;
	/** Измерение, в котором начато выделение. */
	private static Identifier dimension;

	private SelectionManager() {
	}

	public static boolean isSelecting() {
		return pos1 != null;
	}

	public static BlockPos pos1() {
		return pos1;
	}

	/** Насколько далеко «достаёт» выделение (как в litematica — дальше обычной руки). */
	public static final double SELECT_REACH = 64.0;

	/**
	 * Угол зоны — **самый дальний блок, который видит игрок** вдоль прицела.
	 *
	 * <p>Это честный рейкаст по лучу взгляда на расстояние {@link #SELECT_REACH}:
	 * берётся блок, в котором луч останавливается. Если прицел смотрит в пустоту
	 * (небо, открытое пространство) — возвращается {@code null}, и выделение не меняется.
	 *
	 * @return позиция блока либо {@code null}, если игрок ни во что не смотрит
	 */
	public static BlockPos targetPos() {
		Minecraft client = Minecraft.getInstance();

		if (client.level == null || client.player == null) {
			return null;
		}

		HitResult hit = client.player.pick(SELECT_REACH, 1.0F, false);

		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
			// pick() возвращает переиспользуемый MutableBlockPos — копируем,
			// иначе сохранённый угол «уедет» при следующем рейкасте.
			return block.getBlockPos().immutable();
		}

		return null;
	}

	/** Обработка нажатия клавиши выделения. */
	public static void toggle() {
		Minecraft client = Minecraft.getInstance();

		if (client.player == null || client.level == null) {
			return;
		}

		Identifier currentDimension = client.level.dimension().identifier();

		// Сменили измерение — старое выделение бессмысленно.
		if (pos1 != null && !currentDimension.equals(dimension)) {
			pos1 = null;
			dimension = null;
		}

		BlockPos target = targetPos();

		// Прицел смотрит в пустоту — как в litematica, ничего не выбираем.
		if (target == null) {
			return;
		}

		if (pos1 == null) {
			pos1 = target;
			dimension = currentDimension;
			message(Component.translatable("message.storage-helper.corner1", target.getX(), target.getY(), target.getZ()));
			return;
		}

		if (client.hasShiftDown()) {
			cancel();
			return;
		}

		Region region = new Region("", pos1, target, dimension);
		region.warehouse = com.storagehelper.client.config.ModConfig.get().activeWarehouse;
		BlockPos start = pos1;
		pos1 = null;
		dimension = null;

		client.gui.setScreen(new RegionConfigScreen(region, true));
		message(Component.translatable("message.storage-helper.zone_created", region.volume(), start.toShortString()));
	}

	public static void cancel() {
		pos1 = null;
		dimension = null;
		message(Component.translatable("message.storage-helper.cancelled"));
	}

	/**
	 * Рамка для предпросмотра: от первого угла до блока, на который игрок смотрит сейчас.
	 * Если игрок смотрит в пустоту, показываем одиночный блок — чтобы было видно,
	 * что первый угол уже поставлен.
	 *
	 * @return {@code null}, если выделение не начато или игрок в другом измерении.
	 */
	public static AABB previewAabb(final Identifier playerDimension) {
		if (pos1 == null || !playerDimension.equals(dimension)) {
			return null;
		}

		BlockPos target = targetPos();
		return new Region("", pos1, target != null ? target : pos1, dimension).aabb();
	}

	public static Identifier dimension() {
		return dimension;
	}

	private static void message(final Component text) {
		Minecraft client = Minecraft.getInstance();

		// В чат не пишем — только короткая строка над хотбаром (и то если включено).
		if (client.gui != null && com.storagehelper.client.config.ModConfig.get().actionBarHints) {
			client.gui.hud.setOverlayMessage(text, false);
		}
	}
}
