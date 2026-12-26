package com.itmecasey.heirloompastures.client;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.CareBlock;
import com.itmecasey.heirloompastures.CareBlockEntity;
import com.itmecasey.heirloompastures.Settings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The feed and water lying in the troughs, and the eggs in the nesting box and incubator, as many as are really there. */
public final class CareRenderer implements BlockEntityRenderer<CareBlockEntity> {
    /** A full nesting box of the default size shows every egg; a bigger one stops here. */
    private static final int NEST_SHOWN = 16;
    private static final int INCUBATOR_SHOWN = 9;
    private static final ResourceLocation HAY = com.itmecasey.heirloompastures.version.Ids.of("textures/block/hay_block_top.png");
    private static final ResourceLocation WATER = com.itmecasey.heirloompastures.version.Ids.of("textures/block/water_still.png");
    /** water_still is a strip of this many square frames. */
    private static final int WATER_FRAMES = 32;
    private static final float PIXEL = 1.0F / 16.0F;

    public CareRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CareBlockEntity care, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(care.getBlockState().getBlock() instanceof CareBlock block) || care.getLevel() == null) {
            return;
        }
        CareBlock.Kind kind = block.kind();
        if (kind == CareBlock.Kind.FEED_TROUGH) {
            float level = Math.min(1.0F, care.feed() / (float) Settings.troughCapacity.get());
            if (level > 0) {
                // the basin floor is 5 pixels up and its rim 9
                surface(pose, buffers.getBuffer(RenderType.entityCutout(HAY)), light, (5.6F + 2.9F * level) * PIXEL, 0, 1,
                        0xFFFFFFFF);
            }
        } else if (kind == CareBlock.Kind.WATER_TROUGH) {
            float level = care.water();
            if (level > 0) {
                int frame = (int) (care.getLevel().getGameTime() / 2 % WATER_FRAMES);
                surface(pose, buffers.getBuffer(RenderType.entityTranslucent(WATER)), light, (5.6F + 2.9F * level) * PIXEL,
                        frame / (float) WATER_FRAMES, 1.0F / WATER_FRAMES, 0xD03F76E4);
            }
        } else {
            List<TextureAtlasSprite> eggs = new ArrayList<>();
            for (ItemStack egg : care.shownEggs(kind == CareBlock.Kind.NESTING_BOX ? NEST_SHOWN : INCUBATOR_SHOWN)) {
                eggs.add(sprite(Minecraft.getInstance().getItemRenderer().getModel(egg, care.getLevel(), null, 0)));
            }
            if (kind == CareBlock.Kind.NESTING_BOX) {
                // four rows of four on the straw, the middle filling first
                for (int i = 0; i < eggs.size(); i++) {
                    int[] at = NEST_SPOTS[i];
                    egg(pose, buffers, light, eggs.get(i), 4.25F + at[0] * 2.5F, 4.0F, 4.25F + at[1] * 2.5F, 2.1F);
                }
            } else {
                boolean few = eggs.size() <= 4;
                for (int i = 0; i < eggs.size(); i++) {
                    if (few) {
                        egg(pose, buffers, light, eggs.get(i), 5.5F + (i % 2) * 5.0F, 6.0F, 5.5F + (i / 2) * 5.0F, 3.0F);
                    } else {
                        egg(pose, buffers, light, eggs.get(i), 4.5F + (i % 3) * 3.5F, 6.0F, 4.5F + (i / 3) * 3.5F, 2.5F);
                    }
                }
            }
        }
    }

    private static final int[][] NEST_SPOTS = {{1, 1}, {2, 2}, {2, 1}, {1, 2}, {0, 1}, {3, 2}, {1, 0}, {2, 3}, {2, 0}, {1, 3},
            {3, 1}, {0, 2}, {0, 0}, {3, 3}, {3, 0}, {0, 3}};

    /** The top of what fills a trough; its sides are hidden by the trough's own walls. */
    private static void surface(PoseStack pose, VertexConsumer buffer, int light, float y, float v, float tall, int color) {
        PoseStack.Pose at = pose.last();
        float x0 = 2 * PIXEL;
        float x1 = 14 * PIXEL;
        float z0 = 5 * PIXEL;
        float z1 = 11 * PIXEL;
        float v0 = v + tall * z0;
        float v1 = v + tall * z1;
        vertex(buffer, at, x0, y, z0, x0, v0, color, light, 0, 1, 0);
        vertex(buffer, at, x0, y, z1, x0, v1, color, light, 0, 1, 0);
        vertex(buffer, at, x1, y, z1, x1, v1, color, light, 0, 1, 0);
        vertex(buffer, at, x1, y, z0, x1, v0, color, light, 0, 1, 0);
    }

    /** The boxes an egg is stacked from, bottom up: width and height, both as parts of the egg's width. */
    private static final float[][] SHELL = {{0.72F, 0.22F}, {1.0F, 0.66F}, {0.74F, 0.3F}, {0.42F, 0.17F}};

    /** An egg as a small stack of boxes, skinned from the middle of its item's picture. Sizes in pixels. */
    private static void egg(PoseStack pose, MultiBufferSource buffers, int light, TextureAtlasSprite sprite, float x, float bottom,
            float z, float width) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutout(sprite.atlasLocation()));
        float from = bottom * PIXEL;
        for (float[] tier : SHELL) {
            float to = from + tier[1] * width * PIXEL;
            box(buffer, pose.last(), x * PIXEL, z * PIXEL, tier[0] * width / 2 * PIXEL, from, to, sprite, light);
            from = to;
        }
    }

    /** The top and four sides of a box; nothing sees its underside. */
    private static void box(VertexConsumer buffer, PoseStack.Pose at, float x, float z, float half, float y0, float y1,
            TextureAtlasSprite sprite, int light) {
        float x0 = x - half;
        float x1 = x + half;
        float z0 = z - half;
        float z1 = z + half;
        float u0 = sprite.getU(16 * 0.38F);
        float u1 = sprite.getU(16 * 0.62F);
        float v0 = sprite.getV(16 * 0.38F);
        float v1 = sprite.getV(16 * 0.68F);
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
        buffer.vertex(at.pose(), x, y, z).color(color).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(at.normal(), nx, ny, nz).endVertex();
    }

    @SuppressWarnings("deprecation") // only Forge and NeoForge mark it; their replacement takes their own model data
    private static TextureAtlasSprite sprite(net.minecraft.client.resources.model.BakedModel model) {
        return model.getParticleIcon();
    }
}
