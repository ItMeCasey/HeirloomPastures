package com.itmecasey.heirloompastures.client;

import com.itmecasey.heirloompastures.compat.ClientMc;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.CareBlock;
import com.itmecasey.heirloompastures.CareBlockEntity;
import com.itmecasey.heirloompastures.Settings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The feed and water lying in the troughs, and the eggs in the nesting box and incubator, as many as are really there. */
public final class CareRenderer implements BlockEntityRenderer<CareBlockEntity, CareRenderer.State> {
    /** A full nesting box of the default size shows every egg; a bigger one stops here. */
    private static final int NEST_SHOWN = 16;
    private static final int INCUBATOR_SHOWN = 9;
    private static final Identifier HAY = Identifier.withDefaultNamespace("textures/block/hay_block_top.png");
    private static final Identifier WATER = Identifier.withDefaultNamespace("textures/block/water_still.png");
    /** water_still is a strip of this many square frames. */
    private static final int WATER_FRAMES = 32;
    private static final float PIXEL = 1.0F / 16.0F;

    public static final class State extends BlockEntityRenderState {
        CareBlock.Kind kind;
        /** How full the trough is, from 0 to 1. */
        float level;
        int frame;
        final List<TextureAtlasSprite> eggs = new ArrayList<>();
    }

    private final ItemModelResolver items;

    public CareRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CareBlockEntity care, State state, float partialTicks, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(care, state, partialTicks, camera, breaking);
        state.kind = care.getBlockState().getBlock() instanceof CareBlock block ? block.kind() : null;
        state.level = 0.0F;
        state.eggs.clear();
        if (state.kind == CareBlock.Kind.FEED_TROUGH) {
            state.level = Math.min(1.0F, care.feed() / (float) Settings.troughCapacity.get());
        } else if (state.kind == CareBlock.Kind.WATER_TROUGH) {
            state.level = care.water();
            state.frame = care.getLevel() == null ? 0 : (int) (care.getLevel().getGameTime() / 2 % WATER_FRAMES);
        } else if (state.kind != null && care.getLevel() != null) {
            int shown = state.kind == CareBlock.Kind.NESTING_BOX ? NEST_SHOWN : INCUBATOR_SHOWN;
            for (ItemStack egg : care.shownEggs(shown)) {
                state.eggs.add(sprite(egg, care.getLevel()));
            }
        }
    }

    private TextureAtlasSprite sprite(ItemStack stack, Level level) {
        ItemStackRenderState look = new ItemStackRenderState();
        items.updateForTopItem(look, stack, ItemDisplayContext.GUI, level, null, 0);
        Material.Baked material = look.pickParticleMaterial(level.getRandom());
        return material == null ? null : material.sprite();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.kind == CareBlock.Kind.FEED_TROUGH && state.level > 0) {
            // the basin floor is 5 pixels up and its rim 9
            surface(state, pose, collector, false, (5.6F + 2.9F * state.level) * PIXEL, 0, 1, 0xFFFFFFFF);
        } else if (state.kind == CareBlock.Kind.WATER_TROUGH && state.level > 0) {
            surface(state, pose, collector, true, (5.6F + 2.9F * state.level) * PIXEL, state.frame / (float) WATER_FRAMES,
                    1.0F / WATER_FRAMES, 0xD03F76E4);
        } else if (state.kind == CareBlock.Kind.NESTING_BOX) {
            // four rows of four on the straw, the middle filling first
            for (int i = 0; i < state.eggs.size(); i++) {
                int[] at = NEST_SPOTS[i];
                egg(state, pose, collector, state.eggs.get(i), 4.25F + at[0] * 2.5F, 4.0F, 4.25F + at[1] * 2.5F, 2.1F);
            }
        } else if (state.kind == CareBlock.Kind.INCUBATOR) {
            boolean few = state.eggs.size() <= 4;
            for (int i = 0; i < state.eggs.size(); i++) {
                if (few) {
                    egg(state, pose, collector, state.eggs.get(i), 5.5F + (i % 2) * 5.0F, 6.0F, 5.5F + (i / 2) * 5.0F, 3.0F);
                } else {
                    egg(state, pose, collector, state.eggs.get(i), 4.5F + (i % 3) * 3.5F, 6.0F, 4.5F + (i / 3) * 3.5F, 2.5F);
                }
            }
        }
    }

    private static final int[][] NEST_SPOTS = {{1, 1}, {2, 2}, {2, 1}, {1, 2}, {0, 1}, {3, 2}, {1, 0}, {2, 3}, {2, 0}, {1, 3},
            {3, 1}, {0, 2}, {0, 0}, {3, 3}, {3, 0}, {0, 3}};

    /** The top of what fills a trough; its sides are hidden by the trough's own walls. */
    private static void surface(State state, PoseStack pose, SubmitNodeCollector collector, boolean clear, float y, float v,
            float tall, int color) {
        int light = state.lightCoords;
        float x0 = 2 * PIXEL;
        float x1 = 14 * PIXEL;
        float z0 = 5 * PIXEL;
        float z1 = 11 * PIXEL;
        float v0 = v + tall * z0;
        float v1 = v + tall * z1;
        collector.submitCustomGeometry(pose, clear ? ClientMc.water(WATER) : RenderTypes.entityCutoutCull(HAY),
                (at, buffer) -> {
                    vertex(buffer, at, x0, y, z0, x0, v0, color, light, 0, 1, 0);
                    vertex(buffer, at, x0, y, z1, x0, v1, color, light, 0, 1, 0);
                    vertex(buffer, at, x1, y, z1, x1, v1, color, light, 0, 1, 0);
                    vertex(buffer, at, x1, y, z0, x1, v0, color, light, 0, 1, 0);
                });
    }

    /** The boxes an egg is stacked from, bottom up: width and height, both as parts of the egg's width. */
    private static final float[][] SHELL = {{0.72F, 0.22F}, {1.0F, 0.66F}, {0.74F, 0.3F}, {0.42F, 0.17F}};

    /** An egg as a small stack of boxes, skinned from the middle of its item's picture. Sizes in pixels. */
    private static void egg(State state, PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite, float x,
            float bottom, float z, float width) {
        if (sprite == null) {
            return;
        }
        int light = state.lightCoords;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(sprite.atlasLocation()), (at, buffer) -> {
            float from = bottom * PIXEL;
            for (float[] tier : SHELL) {
                float to = from + tier[1] * width * PIXEL;
                box(buffer, at, x * PIXEL, z * PIXEL, tier[0] * width / 2 * PIXEL, from, to, sprite, light);
                from = to;
            }
        });
    }

    /** The top and four sides of a box; nothing sees its underside. */
    private static void box(VertexConsumer buffer, PoseStack.Pose at, float x, float z, float half, float y0, float y1,
            TextureAtlasSprite sprite, int light) {
        float x0 = x - half;
        float x1 = x + half;
        float z0 = z - half;
        float z1 = z + half;
        float u0 = sprite.getU(0.38F);
        float u1 = sprite.getU(0.62F);
        float v0 = sprite.getV(0.38F);
        float v1 = sprite.getV(0.68F);
        face(buffer, at, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, u1, v0, v1, light, 0, 1, 0);
        face(buffer, at, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, u1, v0, v1, light, 0, 0, -1);
        face(buffer, at, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, u1, v0, v1, light, 0, 0, 1);
        face(buffer, at, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u0, u1, v0, v1, light, -1, 0, 0);
        face(buffer, at, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u0, u1, v0, v1, light, 1, 0, 0);
    }

    private static void face(VertexConsumer buffer, PoseStack.Pose at,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float x2, float y2, float z2, float x3, float y3, float z3,
            float u0, float u1, float v0, float v1, int light, float nx, float ny, float nz) {
        // the middle of the picture is all shell
        vertex(buffer, at, x0, y0, z0, u0, v0, 0xFFFFFFFF, light, nx, ny, nz);
        vertex(buffer, at, x1, y1, z1, u0, v1, 0xFFFFFFFF, light, nx, ny, nz);
        vertex(buffer, at, x2, y2, z2, u1, v1, 0xFFFFFFFF, light, nx, ny, nz);
        vertex(buffer, at, x3, y3, z3, u1, v0, 0xFFFFFFFF, light, nx, ny, nz);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose at, float x, float y, float z, float u, float v, int color,
            int light, float nx, float ny, float nz) {
        buffer.addVertex(at, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(at, nx, ny, nz);
    }
}
