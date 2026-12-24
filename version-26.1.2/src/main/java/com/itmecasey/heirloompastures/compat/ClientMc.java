package com.itmecasey.heirloompastures.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** What differs in 26.1.2 from the other 26.x versions on the client. */
public final class ClientMc {
    private ClientMc() {
    }

    public static void open(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    public static RenderType water(Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }

    public static void rotateZ(PoseStack pose, float degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
    }

    public static void part(SubmitNodeCollector collector, ModelPart model, PoseStack pose, RenderType type, int light, int overlay,
            int outline) {
        collector.submitModelPart(model, pose, type, light, overlay, null, false, false, -1, null, outline);
    }
}
