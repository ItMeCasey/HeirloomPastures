package com.itmecasey.heirloompastures.neoforge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** What an egg carries: the species that hatches from it and its parent's breed and traits. */
public record Hatch(String species, int breed, Traits traits) {
    public static final Codec<Hatch> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("species").forGetter(Hatch::species),
            Codec.intRange(0, 3).fieldOf("breed").forGetter(Hatch::breed),
            Traits.CODEC.fieldOf("traits").forGetter(Hatch::traits)).apply(i, Hatch::new));
}
