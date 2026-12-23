package com.itmecasey.heirloompastures.neoforge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.heirloompastures.ModInfo;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block shapes and animal sizes, read from the same model files the client draws, so neither can drift from what is on
 * screen. Both sides read them from the mod's own resources.
 */
public final class ModelShapes {
    private ModelShapes() {
    }

    /** The box an animal of ours takes up, grown; vanilla halves all three for the young, as the renderer does. */
    public record Size(float width, float height, float eyeHeight) {}

    /**
     * One shape for each stage of a care block: a single box around the model that stage shows. A shape of many boxes
     * costs more in every collision and ray check, so the detail stays in the model. Build it once and keep it.
     */
    static VoxelShape[] block(String id) {
        VoxelShape[] shapes = new VoxelShape[2];
        for (Map.Entry<String, JsonElement> variant : read("blockstates/" + id).getAsJsonObject("variants").entrySet()) {
            JsonObject entry = variant.getValue().getAsJsonObject();
            if (entry.has("x") || entry.has("y")) {
                throw new IllegalStateException(id + " turns its model; the shape would need turning too");
            }
            String model = entry.get("model").getAsString();
            VoxelShape shape = shape(read("models/" + model.substring(model.indexOf(':') + 1)));
            if (variant.getKey().isEmpty()) {
                shapes[0] = shapes[1] = shape;
            } else {
                shapes[Integer.parseInt(variant.getKey().substring("stage=".length()))] = shape;
            }
        }
        return shapes;
    }

    private static VoxelShape shape(JsonObject model) {
        double[] min = {16, 16, 16};
        double[] max = {0, 0, 0};
        for (JsonElement element : model.getAsJsonArray("elements")) {
            JsonObject box = element.getAsJsonObject();
            if (box.has("rotation")) {
                throw new IllegalStateException("a rotated element has no matching shape");
            }
            JsonArray from = box.getAsJsonArray("from");
            JsonArray to = box.getAsJsonArray("to");
            for (int axis = 0; axis < 3; axis++) {
                min[axis] = Math.min(min[axis], at(from, axis));
                max[axis] = Math.max(max[axis], at(to, axis));
            }
        }
        return Block.box(min[0], min[1], min[2], max[0], max[1], max[2]);
    }

    /**
     * The entity box is a square that does not turn with the animal, so its width is the mean of the model's width and
     * length. Its height is the top of the model. Thin trim (antlers, ears, antennae, a one-pixel tuft) is left out of
     * both, as vanilla leaves horns out; eyes on stalks count toward the height. The eyes are where the texture paints
     * them: on their own boxes if the model has any, else on the head.
     */
    public static Size animal(String animal) {
        double minX = 0, maxX = 0, minZ = 0, maxZ = 0, top = 0, eyes = -1, head = -1;
        for (JsonElement element : read("geo/" + animal).getAsJsonArray("boxes")) {
            JsonObject box = element.getAsJsonObject();
            String part = box.get("part").getAsString();
            JsonArray origin = box.getAsJsonArray("origin");
            JsonArray size = box.getAsJsonArray("size");
            double boxTop = at(origin, 1) + at(size, 1);
            if (part.startsWith("eye_")) {
                eyes = at(origin, 1) + at(size, 1) / 2;
                top = Math.max(top, boxTop);
            }
            if (part.equals("head")) {
                head = boxTop - (at(size, 1) - 1) / 2;
            }
            // a body made of rings is thin box by box, and still the body
            boolean ring = part.matches("(segment|tail)_\\d+");
            if (!ring && Math.min(at(size, 0), at(size, 2)) < 2) {
                continue;
            }
            minX = Math.min(minX, at(origin, 0));
            maxX = Math.max(maxX, at(origin, 0) + at(size, 0));
            minZ = Math.min(minZ, at(origin, 2));
            maxZ = Math.max(maxZ, at(origin, 2) + at(size, 2));
            top = Math.max(top, boxTop);
        }
        double eye = eyes >= 0 ? eyes : head;
        return new Size((float) ((maxX - minX + maxZ - minZ) / 2 / 16), (float) (top / 16), (float) (eye / 16));
    }

    private static double at(JsonArray array, int index) {
        return array.get(index).getAsDouble();
    }

    private static JsonObject read(String file) {
        String path = "/assets/" + ModInfo.ID + "/" + file + ".json";
        try (InputStream in = ModelShapes.class.getResourceAsStream(path);
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
