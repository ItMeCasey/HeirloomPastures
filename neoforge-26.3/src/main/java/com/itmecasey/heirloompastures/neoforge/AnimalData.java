package com.itmecasey.heirloompastures.neoforge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What the mod knows about one animal: its breed and traits, when it was last fed, groomed and trimmed, when it last gave each
 * thing, and its ancestors. Game times are in ticks; -1 means never.
 * {@code left} counts the bottles of milk or honey still waiting for an empty bottle.
 */
public record AnimalData(int breed, Traits traits, long fed, long groomed, long clipped, Map<String, Long> given,
        List<Ancestor> line, boolean champion, int left) {
    /** A forebear. {@code path} is one letter per generation back: "a" or "b" for the first or second parent. */
    public record Ancestor(String path, int breed, Traits traits) {
        static final Codec<Ancestor> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("path").forGetter(Ancestor::path),
                Codec.INT.fieldOf("breed").forGetter(Ancestor::breed),
                Traits.CODEC.fieldOf("traits").forGetter(Ancestor::traits)).apply(i, Ancestor::new));
    }

    public static final Codec<AnimalData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, 3).fieldOf("breed").forGetter(AnimalData::breed),
            Traits.CODEC.fieldOf("traits").forGetter(AnimalData::traits),
            Codec.LONG.optionalFieldOf("fed", -1L).forGetter(AnimalData::fed),
            Codec.LONG.optionalFieldOf("groomed", -1L).forGetter(AnimalData::groomed),
            Codec.LONG.optionalFieldOf("clipped", -1L).forGetter(AnimalData::clipped),
            Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("given", Map.of()).forGetter(AnimalData::given),
            Ancestor.CODEC.listOf().optionalFieldOf("line", List.of()).forGetter(AnimalData::line),
            Codec.BOOL.optionalFieldOf("champion", false).forGetter(AnimalData::champion),
            Codec.INT.optionalFieldOf("left", 0).forGetter(AnimalData::left)).apply(i, AnimalData::new));
    public static final StreamCodec<ByteBuf, AnimalData> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public static AnimalData of(int breed, Traits traits) {
        return new AnimalData(breed, traits, -1, -1, -1, Map.of(), List.of(), false, 0);
    }

    public AnimalData withFed(long time) {
        return new AnimalData(breed, traits, time, groomed, clipped, given, line, champion, left);
    }

    public AnimalData withGroomed(long time) {
        return new AnimalData(breed, traits, fed, time, clipped, given, line, champion, left);
    }

    public AnimalData withClipped(long time) {
        return new AnimalData(breed, traits, fed, groomed, time, given, line, champion, left);
    }

    public AnimalData withGiven(Species.Kind kind, long time) {
        Map<String, Long> map = new HashMap<>(given);
        map.put(kind.name(), time);
        return new AnimalData(breed, traits, fed, groomed, clipped, map, line, champion, left);
    }

    public AnimalData withBreed(int index) {
        return new AnimalData(index, traits, fed, groomed, clipped, given, line, champion, left);
    }

    public AnimalData withTraits(Traits stars) {
        return new AnimalData(breed, stars, fed, groomed, clipped, given, line, champion, left);
    }

    public AnimalData asChampion() {
        return new AnimalData(breed, traits, fed, groomed, clipped, given, line, true, left);
    }

    public AnimalData withLeft(int bottles) {
        return new AnimalData(breed, traits, fed, groomed, clipped, given, line, champion, bottles);
    }

    public long given(Species.Kind kind) {
        return given.getOrDefault(kind.name(), -1L);
    }

    /** The child of two animals: a parent's breed (or, rarely, the rare coat), crossed traits, and their ancestry. */
    public static AnimalData child(AnimalData a, AnimalData b, int breed, Traits traits, int depth) {
        List<Ancestor> line = new ArrayList<>();
        addParent(line, "a", a, depth);
        addParent(line, "b", b, depth);
        return new AnimalData(breed, traits, -1, -1, -1, Map.of(), line, false, 0);
    }

    private static void addParent(List<Ancestor> line, String path, AnimalData parent, int depth) {
        if (depth < 1) {
            return;
        }
        line.add(new Ancestor(path, parent.breed, parent.traits));
        for (Ancestor ancestor : parent.line) {
            if (ancestor.path().length() < depth) {
                line.add(new Ancestor(path + ancestor.path(), ancestor.breed(), ancestor.traits()));
            }
        }
    }
}
