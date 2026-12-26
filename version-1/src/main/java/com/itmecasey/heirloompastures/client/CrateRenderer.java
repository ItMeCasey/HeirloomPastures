package com.itmecasey.heirloompastures.client;

import com.itmecasey.heirloompastures.Pastures;
import com.itmecasey.heirloompastures.version.AnimalStore;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/** The animal inside a filled animal crate, drawn between the crate's posts and shrunk to fit. */
public final class CrateRenderer {
    /** Room between the crate's floor and lid, and across it, in blocks. */
    private static final float TALL = 10.0F / 16.0F;
    private static final float ACROSS = 12.0F / 16.0F;
    private static final int KEPT = 64;
    private static int nextId = -1_000_000;

    /** One animal for each crate seen lately; it is never added to the world. */
    private static final Map<CompoundTag, Entity> ANIMALS = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CompoundTag, Entity> eldest) {
            return size() > KEPT;
        }
    };

    private CrateRenderer() {
    }

    private static Entity animal(CompoundTag crate, ClientLevel level) {
        Entity animal = ANIMALS.get(crate);
        if (animal != null && animal.level() == level) {
            return animal;
        }
        ResourceLocation typeId = ResourceLocation.tryParse(crate.getString("type"));
        if (typeId == null) {
            return null;
        }
        var type = BuiltInRegistries.ENTITY_TYPE.get(typeId);
        animal = type.create(level);
        if (animal != null) {
            // it has no id from the server; renderers ask for one
            animal.setId(nextId--);
            animal.load(crate.getCompound("data"));
            // a fish out of water lies on its side
            ((AnimalStore.Holder) animal).heirloompastures$upright();
            ANIMALS.put(crate.copy(), animal);
        }
        return animal;
    }

    /** Draws a filled crate's item, in the block space the item renderer hands over. */
    public static void draw(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        CompoundTag crate = stack.get(Pastures.CRATE.get());
        if (crate == null || mc.level == null) {
            return;
        }
        // the crate's own posts: the same item with its second model data draws the filled model
        ItemStack posts = stack.copy();
        posts.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(2));
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        mc.getItemRenderer().renderStatic(posts, ItemDisplayContext.NONE, light, overlay, pose, buffers, mc.level, 0);
        pose.popPose();
        Entity animal = animal(crate, mc.level);
        if (animal == null) {
            return;
        }
        if (animal instanceof LivingEntity living) {
            // side on in an item frame, three quarters on in a slot
            living.yBodyRot = living.yBodyRotO = 270.0F;
            living.yHeadRot = living.yHeadRotO = 270.0F;
            living.setXRot(0.0F);
            living.xRotO = 0.0F;
            living.hurtTime = 0;
        }
        // models reach past the entity box, mostly nose to tail and ears up, so small ones are not shown at full size
        // a horse holds its head far above its box
        float tall = animal.getBbHeight() * (animal instanceof AbstractHorse ? 1.35F : 1.0F);
        float scale = Math.min(0.75F, Math.min(TALL / tall, ACROSS / (animal.getBbWidth() * 1.3F)));
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        pose.pushPose();
        pose.translate(0.5F, 2.0F / 16.0F, 0.5F);
        pose.scale(scale, scale, scale);
        dispatcher.setRenderShadow(false);
        dispatcher.render(animal, 0.0, 0.0, 0.0, 0.0F, 1.0F, pose, buffers, light);
        dispatcher.setRenderShadow(true);
        pose.popPose();
    }
}
