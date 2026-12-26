package com.itmecasey.heirloompastures;

import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.heirloompastures.ModInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** The lineage ledger: what an animal is and where it comes from. */
public final class Ledger {
    public record Page(Component title, List<Component> lines) implements BarelyCorePayload {
        public static final PayloadType<Page> TYPE = new PayloadType<>(com.itmecasey.heirloompastures.version.Ids.of(ModInfo.ID, "ledger"));
        public static final PayloadCodec<Page> STREAM_CODEC = PayloadCodec.of((buf, page) -> {
            buf.writeComponent(page.title());
            buf.writeCollection(page.lines(), (b, line) -> b.writeComponent(line));
        }, buf -> {
            Component title = buf.readComponent();
            int size = Math.min(buf.readVarInt(), 256);
            List<Component> lines = new ArrayList<>(Math.max(0, size));
            for (int i = 0; i < size; i++) {
                lines.add(buf.readComponent());
            }
            return new Page(title, lines);
        });

        @Override
        public PayloadType<Page> type() {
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
