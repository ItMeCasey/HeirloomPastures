package com.itmecasey.heirloompastures.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.heirloompastures.ModInfo;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import com.itmecasey.heirloompastures.HeirloomAnimal;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The model of a new animal, built from the boxes art/scripts/animals.py lays out (copied to assets/.../geo). Legs swing,
 * the head (with whatever sits on it) follows the look, and wings flap in the air.
 */
public final class AnimalModel extends HierarchicalModel<HeirloomAnimal> {
    private final ModelPart root;
    private final ModelPart head;
    private final List<ModelPart> legs = new ArrayList<>();
    private final List<Float> phase = new ArrayList<>();
    private final ModelPart[] wings = new ModelPart[2];

    public AnimalModel(ModelPart root) {
        this.root = root;
        this.head = root.hasChild("head_group") ? root.getChild("head_group") : null;
        for (int i = 0; i < 16; i++) {
            if (root.hasChild("leg" + i)) {
                legs.add(root.getChild("leg" + i));
                // diagonal legs move together
                phase.add((i == 1 || i == 2) ? Mth.PI : 0.0F);
            }
        }
        if (root.hasChild("wing0")) {
            wings[0] = root.getChild("wing0");
            wings[1] = root.getChild("wing1");
        }
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(HeirloomAnimal animal, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (head != null) {
            head.yRot = com.itmecasey.heirloompastures.Clamp.of(netHeadYaw, -45.0F, 45.0F) * Mth.DEG_TO_RAD;
            head.xRot = com.itmecasey.heirloompastures.Clamp.of(headPitch, -30.0F, 30.0F) * Mth.DEG_TO_RAD;
        }
        for (int i = 0; i < legs.size(); i++) {
            legs.get(i).xRot = Mth.cos(limbSwing * 0.6662F + phase.get(i)) * 1.2F * limbSwingAmount;
        }
        if (wings[0] != null && !animal.onGround() && !animal.isInWater()) {
            float flap = (Mth.sin(ageInTicks * 1.5F) + 1.0F) * 0.7F;
            wings[0].zRot = flap;
            wings[1].zRot = -flap;
        }
    }

    private record Box(String part, float x, float y, float z, float w, float h, float d, int[] cells, int u, int v) {
        /** The box's corners in model space, where y points down and 24 is the ground. */
        float top() {
            return 24 - y - h;
        }

        /** The box, on the whole number of texture pixels its sides are painted on, drawn at its real size. */
        private CubeListBuilder cube(float px, float py, float pz) {
            CubeDeformation fit = new CubeDeformation((w - cells[0]) / 2, (h - cells[1]) / 2, (d - cells[2]) / 2);
            return CubeListBuilder.create().texOffs(u, v).addBox(x - px + (w - cells[0]) / 2, top() - py + (h - cells[1]) / 2,
                    z - pz + (d - cells[2]) / 2, cells[0], cells[1], cells[2], fit);
        }

        void add(PartDefinition parent, String name, float px, float py, float pz) {
            parent.addOrReplaceChild(name, cube(px, py, pz),
                    PartPose.ZERO);
        }

        PartDefinition pivoted(PartDefinition parent, String name, float px, float py, float pz) {
            return parent.addOrReplaceChild(name, cube(px, py, pz),
                    PartPose.offset(px, py, pz));
        }
    }

    private static List<Box> boxes(String animal) {
        String path = "/assets/" + ModInfo.ID + "/geo/" + animal + ".json";
        try (InputStream in = AnimalModel.class.getResourceAsStream(path)) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            List<Box> out = new ArrayList<>();
            for (JsonElement element : json.getAsJsonArray("boxes")) {
                JsonObject o = element.getAsJsonObject();
                JsonArray size = o.getAsJsonArray("size");
                JsonArray at = o.getAsJsonArray("origin");
                JsonArray uv = o.getAsJsonArray("uv");
                JsonArray cells = o.getAsJsonArray("uv_size");
                out.add(new Box(o.get("part").getAsString(), at.get(0).getAsFloat(), at.get(1).getAsFloat(), at.get(2).getAsFloat(),
                        size.get(0).getAsFloat(), size.get(1).getAsFloat(), size.get(2).getAsFloat(),
                        new int[] {cells.get(0).getAsInt(), cells.get(1).getAsInt(), cells.get(2).getAsInt()}, uv.get(0).getAsInt(), uv.get(1).getAsInt()));
            }
            return out;
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }

    private static boolean onHead(String part) {
        for (String prefix : new String[] {"head", "beak", "muzzle", "horn_", "antler_", "ear_", "topknot", "wattle", "eye_", "stalk_",
                "antenna_", "neck"}) {
            if (part.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    public static LayerDefinition layer(String animal) {
        List<Box> boxes = boxes(animal);
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // the head turns about the foot of the neck, or the back of the head when there is none
        Box pivot = boxes.stream().filter(b -> b.part().equals("neck")).findFirst()
                .orElse(boxes.stream().filter(b -> b.part().equals("head")).findFirst().orElse(null));
        PartDefinition head = null;
        float hx = 0;
        float hy = 0;
        float hz = 0;
        if (pivot != null) {
            hy = 24 - pivot.y();
            hz = pivot.z() + pivot.d();
            head = root.addOrReplaceChild("head_group", CubeListBuilder.create(), PartPose.offset(hx, hy, hz));
        }
        List<String> feet = new ArrayList<>();
        int leg = 0;
        int wing = 0;
        int other = 0;
        for (Box box : boxes) {
            if (head != null && onHead(box.part())) {
                box.add(head, box.part(), hx, hy, hz);
            } else if (box.part().startsWith("leg_") && box.h() > 1) {
                float px = box.x() + box.w() / 2.0F;
                float py = box.top();
                float pz = box.z() + box.d() / 2.0F;
                PartDefinition part = box.pivoted(root, "leg" + leg++, px, py, pz);
                for (Box foot : boxes) {
                    if (foot.part().equals("foot_" + box.part().substring(4))) {
                        foot.add(part, foot.part(), px, py, pz);
                        feet.add(foot.part());
                    }
                }
            } else if (box.part().startsWith("wing_")) {
                float px = box.part().endsWith("left") ? box.x() + box.w() : box.x();
                box.pivoted(root, "wing" + wing++, px, box.top(), box.z() + box.d() / 2.0F);
            } else if (!feet.contains(box.part()) && !(box.part().startsWith("foot_") && boxes.stream()
                    .anyMatch(b -> b.part().equals("leg_" + box.part().substring(5)) && b.h() > 1))) {
                box.add(root, box.part() + "_" + other++, 0, 0, 0);
            }
        }
        return LayerDefinition.create(mesh, 128, 128);
    }
}
