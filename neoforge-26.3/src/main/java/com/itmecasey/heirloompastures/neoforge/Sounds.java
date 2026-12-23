package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloompastures.ModInfo;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

/** The mod's sound events. sounds.json, from scripts/gen_assets.py, gives each its own clips; footsteps are pitched vanilla ones. */
public final class Sounds {
    public enum Voice { AMBIENT, HURT, DEATH, STEP }

    /** Every event by the path of its id. */
    public static final Map<String, Supplier<SoundEvent>> ALL = new LinkedHashMap<>();
    /** The voices the small creatures do without. */
    public static final Set<String> SILENT = Set.of("entity.snail.ambient", "entity.snail.step", "entity.crayfish.step",
            "entity.silkworm.ambient", "entity.silkworm.step");
    public static Supplier<SoundEvent> HOOF_CLIP;

    private Sounds() {
    }

    static void register() {
        for (Species species : Species.values()) {
            if (species.isOurs()) {
                for (Voice voice : Voice.values()) {
                    if (!SILENT.contains(path(species, voice))) {
                        event(path(species, voice));
                    }
                }
            }
        }
        HOOF_CLIP = event("item.hoof_clippers.clip");
    }

    public static String path(Species species, Voice voice) {
        return "entity." + species.id() + "." + voice.name().toLowerCase(Locale.ROOT);
    }

    /** Null where the animal is silent. */
    static SoundEvent of(Species species, Voice voice) {
        Supplier<SoundEvent> event = ALL.get(path(species, voice));
        return event == null ? null : event.get();
    }

    private static Supplier<SoundEvent> event(String path) {
        Supplier<SoundEvent> event = BarelyCoreRegistrations.register(ModInfo.ID, Registries.SOUND_EVENT, path,
                SoundEvent::createVariableRangeEvent);
        ALL.put(path, event);
        return event;
    }
}
