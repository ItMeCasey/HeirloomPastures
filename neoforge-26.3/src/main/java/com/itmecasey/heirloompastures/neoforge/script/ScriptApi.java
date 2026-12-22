package com.itmecasey.heirloompastures.neoforge.script;

import com.itmecasey.heirloompastures.neoforge.AnimalData;
import com.itmecasey.heirloompastures.neoforge.Husbandry;
import com.itmecasey.heirloompastures.neoforge.Species;
import com.itmecasey.heirloompastures.neoforge.Traits;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Logger;
import net.minecraft.world.entity.Entity;

/**
 * What scripts see as the {@code HeirloomPastures} global: reading and changing farm animals, and listening for what they give
 * and for births. Recipes and drop tables are datapack JSON, so scripts edit those through their own recipe and loot tools.
 */
public final class ScriptApi {
    private static final Logger LOG = Logger.getLogger("heirloompastures");

    private record Listener(String owner, String event, Consumer<Map<String, Object>> fn) {
    }

    private static final List<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private final String owner;

    ScriptApi(String owner) {
        this.owner = owner;
    }

    /** Drops the listeners a script type added before it reloads. */
    static void clear(String owner) {
        LISTENERS.removeIf(l -> l.owner().equals(owner));
    }

    public static void fire(String event, Map<String, Object> info) {
        for (Listener listener : LISTENERS) {
            if (listener.event().equals(event)) {
                try {
                    listener.fn().accept(info);
                } catch (RuntimeException | LinkageError e) {
                    LOG.warning("Heirloom Pastures: a script's " + event + " listener failed: " + e);
                }
            }
        }
    }

    /** Events: {@code collect} (species, kind, item, count, animal) and {@code born} (species, breed, animal). */
    public boolean on(String event, Consumer<Map<String, Object>> fn) {
        if (!event.equals("collect") && !event.equals("born")) {
            LOG.warning("Heirloom Pastures: there is no script event " + event);
            return false;
        }
        LISTENERS.add(new Listener(owner, event, fn));
        return true;
    }

    public String species(Entity animal) {
        Species species = Husbandry.species(animal);
        return species == null ? null : species.id();
    }

    public String breed(Entity animal) {
        AnimalData data = Husbandry.data(animal);
        return data == null ? null : Husbandry.species(animal).breed(data.breed());
    }

    public Map<String, Integer> traits(Entity animal) {
        AnimalData data = Husbandry.data(animal);
        if (data == null) {
            return null;
        }
        Traits t = data.traits();
        return Map.of("size", t.size(), "yield", t.yield(), "fertility", t.fertility(), "temperament", t.temperament());
    }

    public boolean hungry(Entity animal) {
        AnimalData data = Husbandry.data(animal);
        return data != null && Husbandry.hungry(animal, data);
    }

    /** 0 to 100; server side only. */
    public int happiness(Entity animal) {
        AnimalData data = Husbandry.data(animal);
        return data == null || animal.level().isClientSide() ? 0 : Husbandry.happiness(animal, data);
    }

    public boolean feed(Entity animal) {
        return Husbandry.change(animal, data -> data.withFed(animal.level().getGameTime()));
    }

    public boolean setBreed(Entity animal, String breed) {
        Species species = Husbandry.species(animal);
        int index = species == null ? -1 : species.breeds().indexOf(breed);
        return index >= 0 && Husbandry.change(animal, data -> data.withBreed(index));
    }

    public boolean setTraits(Entity animal, int size, int yield, int fertility, int temperament) {
        Traits traits = new Traits(star(size), star(yield), star(fertility), star(temperament));
        return Husbandry.change(animal, data -> data.withTraits(traits));
    }

    private static int star(int n) {
        return Math.clamp(n, 1, 5);
    }
}
