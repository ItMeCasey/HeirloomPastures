package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloompastures.ModInfo;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

/** The mod's sound events. sounds.json, from scripts/gen_assets.py, plays each one as a pitched vanilla sound. */
public final class Sounds {
    public enum Voice { AMBIENT, HURT, DEATH, STEP }

    /** Every event by the path of its id. */
    public static final Map<String, Supplier<SoundEvent>> ALL = new LinkedHashMap<>();
    public static Supplier<SoundEvent> HOOF_CLIP;

    private Sounds() {
    }

    static void register() {
        for (Species species : Species.values()) {
            if (species.isOurs()) {
                for (Voice voice : Voice.values()) {
                    event(path(species, voice));
                }
            }
        }
        HOOF_CLIP = event("item.hoof_clippers.clip");
    }

    public static String path(Species species, Voice voice) {
        return "entity." + species.id() + "." + voice.name().toLowerCase(Locale.ROOT);
    }

    static SoundEvent of(Species species, Voice voice) {
        return ALL.get(path(species, voice)).get();
    }

    private static Supplier<SoundEvent> event(String path) {
        Supplier<SoundEvent> event = BarelyCoreRegistrations.register(ModInfo.ID, Registries.SOUND_EVENT, path,
                SoundEvent::createVariableRangeEvent);
        ALL.put(path, event);
        return event;
    }
}
