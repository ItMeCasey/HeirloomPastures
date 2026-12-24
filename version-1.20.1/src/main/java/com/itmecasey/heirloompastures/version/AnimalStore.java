package com.itmecasey.heirloompastures.version;

import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.heirloompastures.AnimalData;
import com.itmecasey.heirloompastures.ModInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** What the mod knows about an animal, saved with it and told to everyone who can see it. */
public final class AnimalStore {
    /** The field the entity mixin adds. */
    public interface Holder {
        AnimalData heirloompastures$data();

        void heirloompastures$data(AnimalData data);

        /** For the animal drawn inside a crate, which is in no world to find water in. */
        void heirloompastures$upright();
    }

    private record Sync(int entity, AnimalData data) implements BarelyCorePayload {
        static final PayloadType<Sync> TYPE = new PayloadType<>(com.itmecasey.heirloompastures.version.Ids.of(ModInfo.ID, "animal"));
        static final PayloadCodec<Sync> CODEC = PayloadCodec.of((buf, sync) -> {
            buf.writeVarInt(sync.entity());
            CompoundTag tag = new CompoundTag();
            AnimalData.CODEC.encodeStart(NbtOps.INSTANCE, sync.data()).result().ifPresent(made -> tag.put("data", made));
            buf.writeNbt(tag);
        }, buf -> new Sync(buf.readVarInt(),
                AnimalData.CODEC.parse(NbtOps.INSTANCE, buf.readNbt().get("data")).result().orElse(null)));

        @Override
        public PayloadType<Sync> type() {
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
        if (entity.level() instanceof ServerLevel level && level.getEntity(entity.getId()) == entity) {
            BarelyCorePayloads.sendToTracking(level, entity.blockPosition(), new Sync(entity.getId(), data));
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
