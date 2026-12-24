package com.itmecasey.heirloompastures.client;

import com.itmecasey.heirloompastures.compat.ClientMc;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.Species;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** What grows on a breed mooshroom, in place of vanilla's red mushrooms. */
public final class Mushrooms {
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final Map<String, ModelPart> MODELS = new HashMap<>();

    private Mushrooms() {
    }

    /** Draws one where vanilla would draw a mushroom block, whose space the pose is in. */
    public static void submit(int breed, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline) {
        String name = Species.MOOSHROOM.breed(breed);
        ModelPart model = MODELS.computeIfAbsent(name, n -> AnimalModel.layer("mushroom/" + n).bakeRoot());
        pose.pushPose();
        // entity models are drawn upside down, with the ground 24 pixels below their origin
        pose.translate(0.5F, 1.5F, 0.5F);
        ClientMc.rotateZ(pose, 180.0F);
        ClientMc.part(collector, model, pose, RenderTypes.entityCutout(
                Identifier.fromNamespaceAndPath(ModInfo.ID, "textures/entity/mushroom_" + name + ".png")),
                name.equals("glowcap") ? FULL_BRIGHT : light, overlay, outline);
        pose.popPose();
    }
}
