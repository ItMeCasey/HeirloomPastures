package com.itmecasey.heirloompastures.compat;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.CareBlock;
import com.itmecasey.heirloompastures.CareBlockEntity;
import java.util.List;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.StreamServerDataProvider;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.JadeUI;
import snownee.jade.api.view.ProgressView;

/** Jade finds this by its annotation, so nothing here loads without it. The server sends the finished lines. */
@WailaPlugin
public class HeirloomJadePlugin implements IWailaPlugin {
    private static final ResourceLocation ANIMAL = ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "animal");
    private static final ResourceLocation CARE = ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "care_block");

    /** The server half: works the lines out for what is looked at. */
    private record Data<T extends Accessor<?>>(ResourceLocation getUid, Function<T, List<LookAt.Row>> rows)
            implements StreamServerDataProvider<T, List<LookAt.Row>> {
        @Override
        public List<LookAt.Row> streamData(T accessor) {
            return rows.apply(accessor);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, List<LookAt.Row>> streamCodec() {
            return LookAt.Row.LIST_CODEC;
        }
    }

    /** The client half: draws the lines the server sent. */
    private record Lines<T extends Accessor<?>>(Data<T> data) implements IComponentProvider<T> {
        @Override
        public void appendTooltip(ITooltip tooltip, T accessor, IPluginConfig config) {
            for (LookAt.Row row : data.decodeFromData(accessor).orElse(List.of())) {
                if (row.bar()) {
                    tooltip.add(JadeUI.progress(new ProgressView(ProgressView.Part.of(row.fraction(), 0xFF000000 | row.color()),
                            row.text().copy().withStyle(ChatFormatting.WHITE),
                            JadeUI.progressStyle(), BoxStyle.nestedBox())));
                } else {
                    tooltip.add(row.text());
                }
            }
        }

        @Override
        public ResourceLocation getUid() {
            return data.getUid();
        }
    }

    private static final Data<EntityAccessor> ANIMALS = new Data<>(ANIMAL, accessor -> LookAt.animal(accessor.getEntity()));
    private static final Data<BlockAccessor> BLOCKS = new Data<>(CARE, accessor ->
            accessor.getBlockEntity() instanceof CareBlockEntity care ? LookAt.block(care, accessor.showDetails()) : List.of());

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(ANIMALS, Entity.class);
        registration.registerBlockDataProvider(BLOCKS, CareBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(new Lines<>(ANIMALS), Entity.class);
        registration.registerBlockComponent(new Lines<>(BLOCKS), CareBlock.class);
    }
}
