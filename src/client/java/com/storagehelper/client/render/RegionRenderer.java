package com.storagehelper.client.render;

import java.util.List;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

import com.storagehelper.client.HandHighlight;
import com.storagehelper.client.HighlightManager;
import com.storagehelper.client.SelectionManager;
import com.storagehelper.client.config.ModConfig;
import com.storagehelper.client.data.Region;

/**
 * Отрисовка рамок зон в мире.
 *
 * <p>Цвета, толщина линии и прозрачность заливки берутся из {@link ModConfig}.
 * Гизмо-коллектор открываем сами: без него {@link Gizmos} бросает исключение.
 */
public final class RegionRenderer {
	private RegionRenderer() {
	}

	public static void register() {
		LevelRenderEvents.BEFORE_GIZMOS.register(context -> RegionRenderer.extract());
	}

	private static void extract() {
		Minecraft client = Minecraft.getInstance();

		if (client.level == null) {
			return;
		}

		ModConfig config = ModConfig.get();
		Identifier dimension = client.level.dimension().identifier();

		AABB preview = SelectionManager.previewAabb(dimension);
		List<Region> highlighted = HighlightManager.active();
		List<Region> hand = HandHighlight.matches();
		boolean handEnabled = config.handHighlight;

		if (preview == null && highlighted.isEmpty() && (!handEnabled || hand.isEmpty())) {
			return;
		}

		GizmoStyle selectionStyle = GizmoStyle.strokeAndFill(config.selectionStroke(), config.strokeWidth, config.selectionFill());
		GizmoStyle highlightStyle = GizmoStyle.strokeAndFill(config.highlightStroke(), config.strokeWidth, config.highlightFill());
		GizmoStyle handStyle = GizmoStyle.strokeAndFill(config.handStroke(), config.strokeWidth, config.handFill());

		try (Gizmos.TemporaryCollection ignored = client.levelRenderer.collectPerFrameRenderThreadGizmos()) {
			if (preview != null) {
				Gizmos.cuboid(preview, selectionStyle).setAlwaysOnTop();
			}

			for (Region region : highlighted) {
				if (dimension.equals(region.dimension)) {
					Gizmos.cuboid(region.aabb(), highlightStyle).setAlwaysOnTop();
				}
			}

			if (handEnabled) {
				for (Region region : hand) {
					if (dimension.equals(region.dimension)) {
						Gizmos.cuboid(region.aabb(), handStyle).setAlwaysOnTop();
					}
				}
			}
		}
	}
}
