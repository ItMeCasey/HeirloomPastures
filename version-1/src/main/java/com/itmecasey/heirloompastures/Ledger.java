package com.itmecasey.heirloompastures;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.heirloompastures.ModInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
// core-bypass: CustomPacketPayload is the type BarelyCorePayloads sends
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** The lineage ledger: what an animal is and where it comes from. */
public final class Ledger {
    // core-bypass: CustomPacketPayload is the type BarelyCorePayloads sends
    public record Page(Component title, List<Component> lines) implements CustomPacketPayload {
        public static final Type<Page> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "ledger"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Page> STREAM_CODEC = StreamCodec.composite(
                ComponentSerialization.STREAM_CODEC, Page::title,
                ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(256)), Page::lines, Page::new);

        @Override
        public Type<Page> type() {
            return TYPE;
        }
    }

    /** Set by the client; opens the screen. */
    public static Consumer<Page> show = page -> {
    };

    private Ledger() {
    }

    static void register() {
        BarelyCorePayloads.playToClient(Page.TYPE, Page.STREAM_CODEC, (page, player) -> show.accept(page));
    }

    static void open(ServerPlayer player, Entity animal, AnimalData data) {
        BarelyCorePayloads.sendToPlayer(player, page(animal, data));
    }

    private static Component breed(Species species, int breed) {
        return Component.translatable("breed.heirloompastures." + species.breed(breed));
    }

    private static String short4(Traits traits) {
        return traits.size() + " " + traits.yield() + " " + traits.fertility() + " " + traits.temperament();
    }

    private static Component stars(String trait, int n) {
        return Component.translatable("trait.heirloompastures." + trait, Traits.stars(n));
    }

    private static Component key(String key, Object... args) {
        return Component.translatable("ledger.heirloompastures." + key, args);
    }

    public static Page page(Entity animal, AnimalData data) {
        Species species = Husbandry.species(animal);
        List<Component> lines = new ArrayList<>();
        lines.add(breedLine(species, data));
        lines.addAll(traits(data.traits()));
        if (young(animal)) {
            lines.add(key("young"));
        }
        lines.addAll(state(animal, data));
        if (!data.line().isEmpty()) {
            lines.add(key("ancestry"));
            data.line().stream().sorted(java.util.Comparator.comparing(AnimalData.Ancestor::path)).forEach(ancestor ->
                    lines.add(Component.literal("  ".repeat(ancestor.path().length()) + ancestor.path() + "  ")
                            .append(breed(species, ancestor.breed())).append("  " + short4(ancestor.traits()))));
        }
        return new Page(animal.getDisplayName(), lines);
    }

    private static boolean young(Entity animal) {
        return animal instanceof LivingEntity living && living.isBaby();
    }

    public static Component breedLine(Species species, AnimalData data) {
        return key(data.champion() ? "champion" : "breed", breed(species, data.breed()));
    }

    public static List<Component> traits(Traits traits) {
        return List.of(stars("size", traits.size()), stars("yield", traits.yield()), stars("fertility", traits.fertility()),
                stars("temperament", traits.temperament()));
    }

    /** Hunger or happiness, and whether each thing the animal gives is ready. */
    public static List<Component> state(Entity animal, AnimalData data) {
        Species species = Husbandry.species(animal);
        List<Component> lines = new ArrayList<>();
        if (Husbandry.hungry(animal, data)) {
            lines.add(key("hungry"));
        } else {
            lines.add(key("happiness", Husbandry.happiness(animal, data)));
        }
        if (!young(animal)) {
            for (Species.Produce produce : species.produce()) {
                Component name = key("kind." + produce.kind().name().toLowerCase(java.util.Locale.ROOT));
                if (produce.item(data.breed()).isEmpty() || lines.stream().anyMatch(c -> c.getString().startsWith(name.getString() + ":"))) {
                    continue;
                }
                boolean ready = Husbandry.ready(animal, data, produce.kind());
                lines.add(readiness(name, ready));
            }
        }
        return lines;
    }

    public static Component readiness(Component name, boolean ready) {
        return Component.empty().append(name).append(": ").append(key(ready ? "ready" : "waiting"));
    }
}
