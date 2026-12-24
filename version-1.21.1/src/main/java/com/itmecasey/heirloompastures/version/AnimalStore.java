package com.itmecasey.heirloompastures.version;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.heirloompastures.AnimalData;
import com.itmecasey.heirloompastures.ModInfo;
import io.netty.buffer.ByteBuf;
// core-bypass: the payload type is vanilla's interface; BarelyCorePayloads registers and sends it
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** What the mod knows about an animal, saved with it and told to everyone who can see it. Core keeps this on 26.x only. */
public final class AnimalStore {
    /** The field the entity mixin adds. */
    public interface Holder {
        AnimalData heirloompastures$data();

        void heirloompastures$data(AnimalData data);

        /** For the animal drawn inside a crate, which is in no world to find water in. */
        void heirloompastures$upright();
    }

    // core-bypass: see the import
    private record Sync(int entity, AnimalData data) implements CustomPacketPayload {
        // core-bypass: see the import
        static final CustomPacketPayload.Type<Sync> TYPE = new CustomPacketPayload.Type<>(
                ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "animal"));
        static final StreamCodec<ByteBuf, Sync> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Sync::entity, AnimalData.STREAM_CODEC, Sync::data, Sync::new);

        @Override
        // core-bypass: see the import
        public CustomPacketPayload.Type<Sync> type() {
            return TYPE;
        }
    }

    private AnimalStore() {
    }

    public static void register() {
        BarelyCorePayloads.playToClient(Sync.TYPE, Sync.CODEC, (sync, player) -> {
            Entity entity = player.level().getEntity(sync.entity());
            if (entity instanceof Holder holder) {
                holder.heirloompastures$data(sync.data());
            }
        });
    }

    public static AnimalData get(Entity entity) {
        return ((Holder) entity).heirloompastures$data();
    }

    public static void set(Entity entity, AnimalData data) {
        ((Holder) entity).heirloompastures$data(data);
        if (entity.level() instanceof net.minecraft.server.level.ServerLevel level && level.getEntity(entity.getId()) == entity) {
            BarelyCorePayloads.sendToTracking(level, entity.blockPosition(),
                    new Sync(entity.getId(), data));
        }
    }

    /** A player began to see the entity. */
    public static void show(Entity entity, ServerPlayer player) {
        AnimalData data = get(entity);
        if (data != null) {
            BarelyCorePayloads.sendToPlayer(player, new Sync(entity.getId(), data));
        }
    }
}
