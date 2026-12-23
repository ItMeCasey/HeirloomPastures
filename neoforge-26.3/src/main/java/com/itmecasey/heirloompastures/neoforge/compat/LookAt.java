package com.itmecasey.heirloompastures.neoforge.compat;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.neoforge.AnimalData;
import com.itmecasey.heirloompastures.neoforge.CareBlock;
import com.itmecasey.heirloompastures.neoforge.CareBlockEntity;
import com.itmecasey.heirloompastures.neoforge.Husbandry;
import com.itmecasey.heirloompastures.neoforge.Ledger;
import com.itmecasey.heirloompastures.neoforge.Settings;
import com.itmecasey.heirloompastures.neoforge.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;

/**
 * What an info overlay says about farm animals and care blocks, worked out on the server and shared by Show Me What This Is
 * and Jade. Both already show growing up, the rest after breeding, the eggs a block holds and a tank's level.
 */
public final class LookAt {
    private static final int FEED = 0xD9A93B;
    private static final int WATER = 0x3F76E4;
    private static final int EGG = 0xC98F4A;
    /** Eggs of an incubator listed one by one, unless the long form is asked for. */
    private static final int EGGS_SHORT = 4;

    /** One line; {@code fraction} is how full its bar is, or below 0 for a line without a bar. */
    public record Row(Component text, float fraction, int color) {
        public static final StreamCodec<RegistryFriendlyByteBuf, List<Row>> LIST_CODEC = StreamCodec.composite(
                ComponentSerialization.STREAM_CODEC, Row::text, ByteBufCodecs.FLOAT, Row::fraction, ByteBufCodecs.INT, Row::color,
                Row::new).apply(ByteBufCodecs.list());

        public boolean bar() {
            return fraction >= 0;
        }
    }

    private LookAt() {
    }

    private static Component key(String key, Object... args) {
        return Component.translatable("look." + ModInfo.ID + "." + key, args);
    }

    /** Lines for a farm animal; empty for any other entity. */
    public static List<Row> animal(Entity entity) {
        AnimalData data = Husbandry.data(entity);
        Species species = Husbandry.species(entity);
        if (data == null || species == null) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        if (entity.hasCustomName()) {
            // otherwise the entity's name is its breed
            lines.add(Ledger.breedLine(species, data));
        }
        lines.addAll(Ledger.traits(data.traits()));
        lines.addAll(Ledger.state(entity, data));
        if (entity instanceof Animal animal && animal.getAge() == 0 && !(animal instanceof AbstractHorse horse && !horse.isTamed())) {
            // a hungry animal eats what would bring it to breed
            lines.add(Ledger.readiness(key("breeding"), !Husbandry.hungry(entity, data)));
        } else if (species.is(Species.Trait.FISH)) {
            lines.add(Ledger.readiness(key("breeding"), data.clipped() <= entity.level().getGameTime()));
        }
        return lines.stream().map(line -> new Row(line, -1, 0)).toList();
    }

    /** Lines for a trough, nesting box or incubator. */
    public static List<Row> block(CareBlockEntity care, boolean detailed) {
        if (!(care.getBlockState().getBlock() instanceof CareBlock block)) {
            return List.of();
        }
        return switch (block.kind()) {
            case FEED_TROUGH -> List.of(count("feed", care.feed(), Settings.troughCapacity.get(), FEED));
            case WATER_TROUGH -> care.waterLeft() < 0 ? List.of() : List.of(new Row(key("water_left",
                    String.format(Locale.ROOT, "%.1f", care.waterLeft() * Settings.waterDays.get())), (float) care.waterLeft(), WATER));
            case NESTING_BOX -> List.of(count("eggs", care.eggs(), Settings.nestCapacity.get(), EGG));
            case INCUBATOR -> {
                List<Row> rows = new ArrayList<>();
                rows.add(count("eggs", care.eggs(), Settings.incubatorCapacity.get(), EGG));
                care.warming().stream().limit(detailed ? Integer.MAX_VALUE : EGGS_SHORT).forEach(egg -> rows.add(new Row(
                        key("egg", egg.egg().getHoverName(), (int) (egg.done() * 100)), (float) egg.done(), EGG)));
                yield rows;
            }
            default -> List.of();
        };
    }

    private static Row count(String key, int held, int most, int color) {
        return new Row(key(key, held, most), Math.min(1.0F, held / (float) most), color);
    }
}
