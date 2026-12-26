package com.itmecasey.heirloompastures.compat.jade;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.compat.LookAt;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade finds this by its annotation, so nothing here loads without it. The server sends the finished lines. */
@WailaPlugin
public class HeirloomJadePlugin implements IWailaPlugin {
    private static final ResourceLocation BLOCK_UID = ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "block");
    private static final ResourceLocation ANIMAL_UID = ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "animal");
    private static final String KEY = ModInfo.ID;

    private static List<Component> block(BlockAccessor accessor) {
        return accessor.getBlockEntity() instanceof com.itmecasey.heirloompastures.CareBlockEntity care
                ? LookAt.block(care, false).stream().map(row -> line(row.text(), row.fraction())).toList() : List.of();
    }

    private static List<Component> animal(EntityAccessor accessor) {
        return LookAt.animal(accessor.getEntity()).stream().map(row -> line(row.text(), row.fraction())).toList();
    }

    /** The line as Jade shows it: the text, with how full its bar is where it has one. */
    private static Component line(Component text, float fraction) {
        return fraction < 0 ? text : Component.empty().append(text).append(" " + Math.round(fraction * 100) + "%");
    }

    private static void send(CompoundTag data, Level level, List<Component> lines) {
        ListTag list = new ListTag();
        lines.forEach(line -> list.add(StringTag.valueOf(Component.Serializer.toJson(line, level.registryAccess()))));
        data.put(KEY, list);
    }

    private static void show(ITooltip tooltip, CompoundTag data, Level level) {
        for (Tag line : data.getList(KEY, Tag.TAG_STRING)) {
            tooltip.add(Component.Serializer.fromJson(line.getAsString(), level.registryAccess()));
        }
    }

    private enum Data implements IServerDataProvider<BlockAccessor> {
        BLOCK;

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            send(data, accessor.getLevel(), block(accessor));
        }

        @Override
        public ResourceLocation getUid() {
            return BLOCK_UID;
        }
    }

    private enum Lines implements IBlockComponentProvider {
        BLOCK;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            show(tooltip, accessor.getServerData(), accessor.getLevel());
        }

        @Override
        public ResourceLocation getUid() {
            return BLOCK_UID;
        }
    }

    private enum Animals implements IServerDataProvider<EntityAccessor> {
        DATA;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            send(data, accessor.getLevel(), animal(accessor));
        }

        @Override
        public ResourceLocation getUid() {
            return ANIMAL_UID;
        }
    }

    private enum AnimalLines implements IEntityComponentProvider {
        ANIMAL;

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            show(tooltip, accessor.getServerData(), accessor.getLevel());
        }

        @Override
        public ResourceLocation getUid() {
            return ANIMAL_UID;
        }
    }

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Data.BLOCK, com.itmecasey.heirloompastures.CareBlockEntity.class);
        registration.registerEntityDataProvider(Animals.DATA, net.minecraft.world.entity.LivingEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Lines.BLOCK, net.minecraft.world.level.block.Block.class);
        registration.registerEntityComponent(AnimalLines.ANIMAL, net.minecraft.world.entity.LivingEntity.class);
    }
}
