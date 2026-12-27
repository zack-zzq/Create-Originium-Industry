package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.element.TextElementBuilder;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Keep the caption order and the key frames together, leaving the machinery clear in the middle. */
final class IndustryScene extends CreateSceneBuilder {
    private final COIPonderKeys keys;
    private int step;

    IndustryScene(SceneBuilder builder, COIPonderKeys keys) {
        super(builder);
        this.keys = keys;
        title(keys.id(), COIPonderKeys.copy(keys.header()));
        configureBasePlate(0, 0, 7);
        // Ponder also compiles stories without a world for language generation.
        if (getScene().getWorld() != null) {
            var window = Minecraft.getInstance().getWindow();
            // Keep the mixer clear of the title and the front corner above the playback controls.
            float scale = Math.min(window.getGuiScaledWidth() / 440f, (window.getGuiScaledHeight() - 100) / 240f);
            scaleSceneView(Math.clamp(scale, 0.63f, 1.22f));
        }
        showBasePlate();
        idle(10);
    }

    TextElementBuilder caption(Vec3 point) {
        return overlay().showText(90)
                .text(COIPonderKeys.copy(keys.caption(++step)))
                .pointAt(point)
                .attachKeyFrame();
    }

    void finish() {
        finish(0);
    }

    void finish(int elapsed) {
        finishAfter(85 - elapsed);
    }

    void finishAfter(int ticks) {
        assert step == keys.captions() : "Check caption count for " + keys.id();
        idle(ticks);
        markAsFinished();
        idle(10);
    }
}
