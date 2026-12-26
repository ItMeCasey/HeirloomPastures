package com.itmecasey.heirloompastures.client;

import com.itmecasey.heirloompastures.Pastures;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The animal inside a filled animal crate, drawn between the crate's posts and shrunk to fit. */
public final class CrateRenderer implements SpecialModelRenderer<CompoundTag> {
    /** Room between the crate's floor and lid, and across it, in blocks. */
    private static final float TALL = 10.0F / 16.0F;
    private static final float ACROSS = 12.0F / 16.0F;
    private static final int KEPT = 64;
    private static final CameraRenderState CAMERA = new CameraRenderState();
    private static int nextId = -1_000_000;

    /** One animal for each crate seen lately; it is never added to the world. */
    private static final Map<CompoundTag, Entity> ANIMALS = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CompoundTag, Entity> eldest) {
            return size() > KEPT;
        }
    };

    public record Unbaked() implements SpecialModelRenderer.Unbaked<CompoundTag> {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<CompoundTag> bake(SpecialModelRenderer.BakingContext context) {
            return new CrateRenderer();
        }

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }
    }

    @Override
    public CompoundTag extractArgument(ItemStack stack) {
        return stack.get(Pastures.CRATE.get());
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(0.0F, 0.0F, 0.0F));
        output.accept(new Vector3f(1.0F, 1.0F, 1.0F));
    }

    private static Entity animal(CompoundTag crate, ClientLevel level) {
        Entity animal = ANIMALS.get(crate);
        if (animal != null && animal.level() == level) {
            return animal;
        }
        Identifier typeId = Identifier.tryParse(crate.getStringOr("type", "minecraft:pig"));
        if (typeId == null) {
            return null;
        }
        var type = BuiltInRegistries.ENTITY_TYPE.getValue(typeId);
        animal = type.create(level, EntitySpawnReason.LOAD);
        if (animal != null) {
            // it has no id from the server; renderers ask for one
            animal.setId(nextId--);
            animal.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), crate.getCompoundOrEmpty("data")));
            ANIMALS.put(crate.copy(), animal);
        }
        return animal;
    }

    @Override
    public void submit(CompoundTag crate, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil,
            int outline) {
        Minecraft mc = Minecraft.getInstance();
        if (crate == null || mc.level == null) {
            return;
        }
        Entity animal = animal(crate, mc.level);
        if (animal == null) {
            return;
        }
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        EntityRenderState state = dispatcher.extractEntity(animal, 1.0F);
        state.lightCoords = light;
        state.nameTag = null;
        state.shadowPieces.clear();
        state.leashStates = null;
        state.displayFireAnimation = false;
        state.outlineColor = outline;
        if (state instanceof LivingEntityRenderState living) {
            // side on in an item frame, three quarters on in a slot
            living.bodyRot = 270.0F;
            living.yRot = 0.0F;
            living.xRot = 0.0F;
            living.hasRedOverlay = false;
            living.walkAnimationSpeed = 0.0F;
            // a fish out of water lies on its side
            living.isInWater = animal instanceof AbstractFish;
        }
        // models reach past the entity box, mostly nose to tail and ears up, so small ones are not shown at full size
        // a horse holds its head far above its box
        float tall = animal.getBbHeight() * (animal instanceof AbstractHorse ? 1.35F : 1.0F);
        float scale = Math.min(0.75F, Math.min(TALL / tall, ACROSS / (animal.getBbWidth() * 1.3F)));
        pose.pushPose();
        pose.translate(0.5F, 2.0F / 16.0F, 0.5F);
        pose.scale(scale, scale, scale);
        dispatcher.submit(state, CAMERA, 0.0, 0.0, 0.0, pose, collector);
        pose.popPose();
    }
}
