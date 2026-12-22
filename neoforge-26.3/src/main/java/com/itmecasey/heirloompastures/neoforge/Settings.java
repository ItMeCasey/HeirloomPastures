package com.itmecasey.heirloompastures.neoforge;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.heirloompastures.ModInfo;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Every number in the mod, editable in the config screen. Times are in game days (24000 ticks). */
public final class Settings {
    public static Supplier<Double> growDays;
    public static Supplier<Double> breedRestDays;
    public static Supplier<Double> unfedDays;
    public static Supplier<Double> incubateDays;
    private static final Map<Species.Kind, Supplier<Double>> REFILL = new EnumMap<>(Species.Kind.class);

    public static Supplier<Double> rareSpawnChance;
    public static Supplier<Double> wildStarChance;
    public static Supplier<Double> rareBreedChance;
    public static Supplier<Double> starUpChance;
    public static Supplier<Double> starDownChance;
    public static Supplier<Double> fertilityRestCut;
    public static Supplier<Double> twinChancePerStar;
    public static Supplier<Integer> ledgerDepth;

    public static Supplier<Double> produceStarsPerExtra;
    public static Supplier<Double> meatPerSizeStar;
    public static Supplier<Integer> breedBonus;
    public static Supplier<Integer> happyThreshold;
    public static Supplier<Integer> happyGradeBonus;
    public static Supplier<Double> happyExtraChance;
    public static Supplier<Double> stoolExtraChance;
    public static Supplier<Double> manureChance;

    public static Supplier<Integer> baseHappiness;
    public static Supplier<Integer> comfortBonus;
    public static Supplier<Integer> temperamentBonus;
    public static Supplier<Integer> crowdPenalty;
    public static Supplier<Integer> crowdLimit;
    public static Supplier<Integer> comfortRange;
    public static Supplier<Double> groomDays;
    public static Supplier<Double> clipDays;

    public static Supplier<Integer> troughCapacity;
    public static Supplier<Integer> troughRange;
    public static Supplier<Double> waterDays;
    public static Supplier<Integer> nestCapacity;
    public static Supplier<Integer> incubatorCapacity;
    public static Supplier<Integer> careInterval;

    public static Supplier<Double> netCooldownSeconds;
    public static Supplier<Double> netCatchChance;
    public static Supplier<Integer> championStars;
    public static Supplier<Double> spawnRate;
    public static Supplier<Boolean> arcEffects;

    /** Food values are read while items are built, before any world, so they live in their own local file. */
    private static final Map<String, Supplier<Integer>> HUNGER = new LinkedHashMap<>();
    private static final Map<String, Supplier<Double>> SATURATION = new LinkedHashMap<>();

    private Settings() {
    }

    static void register() {
        var b = BarelyCoreConfigs.builder(ModInfo.ID, BarelyCoreConfigs.Side.SYNCED, ModInfo.ID + "-server.toml");
        b.push("time");
        growDays = b.comment("Days a young animal takes to grow up").define("growDays", 2.0, 0.01, 100.0);
        breedRestDays = b.comment("Days parents rest before breeding again").define("breedRestDays", 1.0, 0.01, 100.0);
        unfedDays = b.comment("Days after a feed before an animal stops producing").define("unfedDays", 1.0, 0.01, 100.0);
        incubateDays = b.comment("Days an egg takes to hatch in the incubator").define("incubateDays", 1.0, 0.01, 100.0);
        refill(b, Species.Kind.MILK, "milkDays", 1.0, "Days until an animal can be milked again");
        refill(b, Species.Kind.EGG, "eggDays", 1.0, "Days between eggs");
        refill(b, Species.Kind.FIBER, "fiberDays", 3.0, "Days until wool and fleece regrow");
        refill(b, Species.Kind.FEATHER, "featherDays", 2.0, "Days until a bird has loose feathers again");
        refill(b, Species.Kind.SILK, "silkDays", 1.0, "Days between silkworm cocoons");
        refill(b, Species.Kind.ANTLER, "antlerDays", 5.0, "Days until a deer sheds antlers again");
        refill(b, Species.Kind.HONEY, "honeyDays", 1.0, "Days until a bee has honey again");
        b.pop();
        b.push("breeding");
        rareSpawnChance = b.comment("Chance an animal in the wild has the rare coat").define("rareSpawnChance", 0.02, 0.0, 1.0);
        wildStarChance = b.comment("Chance each trait of a wild animal has a second star").define("wildStarChance", 0.15, 0.0, 1.0);
        rareBreedChance = b.comment("Chance a young animal is born with the rare coat").define("rareBreedChance", 0.03, 0.0, 1.0);
        starUpChance = b.comment("Chance an inherited trait is a star better").define("starUpChance", 0.15, 0.0, 1.0);
        starDownChance = b.comment("Chance an inherited trait is a star worse").define("starDownChance", 0.1, 0.0, 1.0);
        fertilityRestCut = b.comment("Share of the breeding rest each fertility star above the first removes").define("fertilityRestCut", 0.1, 0.0, 0.24);
        twinChancePerStar = b.comment("Chance of twins for each fertility star above the first").define("twinChancePerStar", 0.05, 0.0, 0.25);
        ledgerDepth = b.comment("Generations of ancestors an animal remembers").define("ledgerDepth", 3, 0, 6);
        b.pop();
        b.push("produce");
        produceStarsPerExtra = b.comment("Extra items for each yield star above the first, rounded down").define("extraPerYieldStar", 0.5, 0.0, 8.0);
        meatPerSizeStar = b.comment("Extra meat for each size star above the first, rounded down").define("meatPerSizeStar", 0.5, 0.0, 8.0);
        breedBonus = b.comment("Extra items from a breed known for them").define("breedBonus", 1, 0, 16);
        happyThreshold = b.comment("Happiness from which an animal counts as happy").define("happyThreshold", 70, 0, 100);
        happyGradeBonus = b.comment("Extra stars on what a happy animal gives").define("happyGradeBonus", 1, 0, 4);
        happyExtraChance = b.comment("Chance a happy animal gives one more").define("happyExtraChance", 0.25, 0.0, 1.0);
        stoolExtraChance = b.comment("Chance of one more when milking beside a milking stool").define("stoolExtraChance", 0.25, 0.0, 1.0);
        manureChance = b.comment("Chance a feed from a trough leaves manure").define("manureChance", 0.25, 0.0, 1.0);
        b.pop();
        b.push("care");
        baseHappiness = b.comment("Happiness of any fed animal").define("baseHappiness", 40, 0, 100);
        comfortBonus = b.comment("Happiness from each comfort: shelter, a companion, water, salt, grooming, trimmed hooves").define("comfortBonus", 10, 0, 100);
        temperamentBonus = b.comment("Happiness for each temperament star above the first").define("temperamentBonus", 5, 0, 25);
        crowdPenalty = b.comment("Happiness lost when crowded").define("crowdPenalty", 20, 0, 100);
        crowdLimit = b.comment("Animals of a kind within four blocks before it feels crowded").define("crowdLimit", 8, 1, 200);
        comfortRange = b.comment("How near water, salt and companions count, in blocks").define("comfortRange", 8, 1, 16);
        groomDays = b.comment("Days a brushing lasts").define("groomDays", 1.0, 0.01, 100.0);
        clipDays = b.comment("Days trimmed hooves last").define("clipDays", 7.0, 0.01, 100.0);
        b.pop();
        b.push("blocks");
        arcEffects = b.comment("Use Arc Effects for particles when it is installed").define("arcEffects", true);
        troughCapacity = b.comment("Feeds a trough holds").define("troughCapacity", 16, 1, 64);
        troughRange = b.comment("How far a trough and nesting box reach, in blocks").define("troughRange", 6, 1, 16);
        waterDays = b.comment("Days a filled water trough lasts").define("waterDays", 3.0, 0.01, 100.0);
        nestCapacity = b.comment("Eggs a nesting box holds").define("nestCapacity", 16, 1, 64);
        incubatorCapacity = b.comment("Eggs an incubator holds").define("incubatorCapacity", 4, 1, 64);
        careInterval = b.comment("Ticks between checks by troughs, nesting boxes and incubators").define("careInterval", 100, 1, 24000);
        b.pop();
        b.push("tools");
        netCooldownSeconds = b.comment("Seconds between casts of the fishing net").define("netCooldownSeconds", 5.0, 0.0, 600.0);
        netCatchChance = b.comment("Chance a cast into water catches something").define("netCatchChance", 0.5, 0.0, 1.0);
        championStars = b.comment("Trait stars in total an animal needs to take a prize ribbon").define("championStars", 14, 4, 20);
        b.pop();
        b.push("spawning");
        spawnRate = b.comment("Share of natural spawns of the new animals that happen").define("spawnRate", 1.0, 0.0, 1.0);
        b.pop();
        b.register();

        var food = BarelyCoreConfigs.builder(ModInfo.ID, BarelyCoreConfigs.Side.LOCAL, ModInfo.ID + "-food.toml");
        food.push("food");
        food(food, "rawMeat", 3, 1.8);
        food(food, "rawFish", 2, 0.4);
        food(food, "snail", 2, 1.0);
        food(food, "milk", 2, 2.0);
        food(food, "honey", 6, 1.2);
        food.pop();
        food.register();
    }

    private static void refill(BarelyCoreConfigs.Builder b, Species.Kind kind, String name, double days, String comment) {
        REFILL.put(kind, b.comment(comment).define(name, days, 0.01, 100.0));
    }

    private static void food(BarelyCoreConfigs.Builder b, String name, int hunger, double saturation) {
        HUNGER.put(name, b.comment("Hunger restored, in half drumsticks").define(name + "Hunger", hunger, 0, 20));
        SATURATION.put(name, b.comment("Saturation restored").define(name + "Saturation", saturation, 0.0, 20.0));
    }

    static int hunger(String food) {
        return HUNGER.get(food).get();
    }

    static float saturation(String food) {
        return SATURATION.get(food).get().floatValue();
    }

    public static long ticks(double days) {
        return Math.max(1, Math.round(days * 24000));
    }

    public static long refillTicks(Species.Kind kind) {
        return ticks(REFILL.get(kind).get());
    }

    public static double refillDays(Species.Kind kind) {
        return REFILL.get(kind).get();
    }
}
