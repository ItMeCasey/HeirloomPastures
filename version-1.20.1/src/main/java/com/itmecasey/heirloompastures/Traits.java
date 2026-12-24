package com.itmecasey.heirloompastures;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;

/** An animal's four traits, 1 to 5 stars. */
public record Traits(int size, int yield, int fertility, int temperament) {
    public static final Traits WILD = new Traits(1, 1, 1, 1);
    public static final Codec<Traits> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 5).fieldOf("size").forGetter(Traits::size),
            Codec.intRange(1, 5).fieldOf("yield").forGetter(Traits::yield),
            Codec.intRange(1, 5).fieldOf("fertility").forGetter(Traits::fertility),
            Codec.intRange(1, 5).fieldOf("temperament").forGetter(Traits::temperament)).apply(i, Traits::new));

    /** Each trait from one of the parents, sometimes a star better or worse. */
    public Traits cross(Traits other, RandomSource random) {
        return new Traits(inherit(size, other.size, random), inherit(yield, other.yield, random),
                inherit(fertility, other.fertility, random), inherit(temperament, other.temperament, random));
    }

    private static int inherit(int a, int b, RandomSource random) {
        int stars = random.nextBoolean() ? a : b;
        double roll = random.nextDouble();
        double up = Settings.starUpChance.get();
        if (roll < up) {
            stars++;
        } else if (roll < up + Settings.starDownChance.get()) {
            stars--;
        }
        return com.itmecasey.heirloompastures.Clamp.of(stars, 1, 5);
    }

    public int total() {
        return size + yield + fertility + temperament;
    }

    public static String stars(int n) {
        return "\u2605".repeat(n) + "\u2606".repeat(5 - n);
    }
}
