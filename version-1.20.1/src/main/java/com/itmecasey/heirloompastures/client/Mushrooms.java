package com.itmecasey.heirloompastures.client;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.Species;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** What grows on a breed mooshroom, in place of vanilla's red mushrooms. */
public final class Mushrooms {
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final Map<String, ModelPart> MODELS = new HashMap<>();

    private Mushrooms() {
    }

    /** Draws one where vanilla would draw a mushroom block, whose space the pose is in. */
    public static void submit(int breed, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        String name = Species.MOOSHROOM.breed(breed);
        ModelPart model = MODELS.computeIfAbsent(name, n -> AnimalModel.layer("mushroom/" + n).bakeRoot());
        pose.pushPose();
        // entity models are drawn upside down, with the ground 24 pixels below their origin
        pose.translate(0.5F, 1.5F, 0.5F);
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        model.render(pose, buffers.getBuffer(RenderType.entityCutout(
                com.itmecasey.heirloompastures.version.Ids.of(ModInfo.ID, "textures/entity/mushroom_" + name + ".png"))),
                name.equals("glowcap") ? FULL_BRIGHT : light, overlay);
        pose.popPose();
    }
}
