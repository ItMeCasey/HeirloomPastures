package com.itmecasey.heirloompastures.neoforge;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

/**
 * Every kind of farm animal the mod knows, vanilla or our own. Each has three common breeds and a rare coat (index 3), and
 * the things it gives by hand.
 */
public enum Species {
    CATTLE("minecraft:cow", "cattle", breeds("holstein", "hereford", "highland", "blue_roan"), Trait.HOOFED),
    SHEEP("minecraft:sheep", "sheep", breeds("merino", "suffolk", "jacob", "golden"), Trait.HOOFED),
    PIG("minecraft:pig", "pig", breeds("berkshire", "tamworth", "saddleback", "golden_truffler"), Trait.HOOFED),
    CHICKEN("minecraft:chicken", "chicken", breeds("leghorn", "rhode_red", "barred_rock", "silver_crest"), Trait.BIRD),
    RABBIT("minecraft:rabbit", "rabbit", breeds("flemish", "rex", "angora", "harlequin")),
    GOAT("minecraft:goat", "goat", breeds("saanen", "toggenburg", "nubian", "moonlit"), Trait.HOOFED),
    HORSE("minecraft:horse", "horse", breeds("draft", "appaloosa", "palomino", "pearl"), Trait.HOOFED),
    BEE("minecraft:bee", "bee", breeds("italian", "carniolan", "buckfast", "frost"), Trait.FORAGES),
    CARP("minecraft:salmon", "carp", breeds("common_carp", "mirror_carp", "grass_carp", "koi"), Trait.FORAGES, Trait.FISH),
    TROUT("minecraft:cod", "trout", breeds("brook", "rainbow", "brown", "golden_trout"), Trait.FORAGES, Trait.FISH),
    MOOSHROOM("minecraft:mooshroom", "mooshroom", breeds("crimson", "chanterelle", "morel", "glowcap"), Trait.HOOFED),
    DUCK("duck", breeds("pekin", "khaki", "rouen", "mandarin"), new Body(0.5F, 0.6F, 6, 0.25), Trait.BIRD),
    GOOSE("goose", breeds("embden", "toulouse", "sebastopol", "golden_goose"), new Body(0.7F, 1.0F, 8, 0.22), Trait.BIRD),
    TURKEY("turkey", breeds("bronze", "bourbon_red", "narragansett", "royal_palm"), new Body(0.7F, 1.0F, 10, 0.22), Trait.BIRD),
    QUAIL("quail", breeds("coturnix", "bobwhite", "button", "snowy"), new Body(0.4F, 0.45F, 4, 0.25), Trait.BIRD),
    WATER_BUFFALO("water_buffalo", breeds("murrah", "swamp", "carabao", "white_buffalo"), new Body(1.1F, 1.4F, 24, 0.19), Trait.HOOFED),
    ALPACA("alpaca", breeds("huacaya", "fawn", "black_alpaca", "rose_grey"), new Body(0.8F, 1.5F, 14, 0.22), Trait.HOOFED),
    DEER("deer", breeds("red_deer", "fallow", "sika", "white_hart"), new Body(0.8F, 1.4F, 14, 0.28), Trait.HOOFED),
    SNAIL("snail", breeds("garden", "roman", "grove", "opal"), new Body(0.45F, 0.5F, 3, 0.08)),
    CRAYFISH("crayfish", breeds("signal", "marron", "yabby", "blue_crayfish"), new Body(0.6F, 0.35F, 4, 0.14), Trait.AQUATIC),
    SILKWORM("silkworm", breeds("white_silkworm", "zebra", "tiger_silkworm", "jade"), new Body(0.45F, 0.3F, 3, 0.07));

    /** What a thing given by hand is, which also picks its refill time. */
    public enum Kind { MILK, EGG, FIBER, FEATHER, SILK, ANTLER, HONEY }

    /** What the player holds to collect it. */
    public enum Tool { HAND, SHEARS, BRUSH, BOTTLE, PAIL }

    public enum Trait { HOOFED, BIRD, FORAGES, FISH, AQUATIC }

    /** Size, health and speed of an animal of our own. */
    public record Body(float width, float height, int health, double speed) {}

    /** One thing this species gives. {@code items} has one id for each breed; an empty id means that breed gives none. */
    public record Produce(Kind kind, Tool tool, List<String> items) {
        public String item(int breed) {
            return items.get(breed);
        }
    }

    private final String typeId;
    private final String id;
    private final List<String> breeds;
    private final Body body;
    private final int traits;

    Species(String vanillaType, String id, List<String> breeds, Trait... traits) {
        this.typeId = vanillaType;
        this.id = id;
        this.breeds = breeds;
        this.body = null;
        this.traits = mask(traits);
    }

    Species(String id, List<String> breeds, Body body, Trait... traits) {
        this.typeId = "heirloompastures:" + id;
        this.id = id;
        this.breeds = breeds;
        this.body = body;
        this.traits = mask(traits);
    }

    private static int mask(Trait[] traits) {
        int mask = 0;
        for (Trait trait : traits) {
            mask |= 1 << trait.ordinal();
        }
        return mask;
    }

    private static List<String> breeds(String... names) {
        return List.of(names);
    }

    public String id() {
        return id;
    }

    public String typeId() {
        return typeId;
    }

    public List<String> breeds() {
        return breeds;
    }

    public Body body() {
        return body;
    }

    public boolean isOurs() {
        return body != null;
    }

    public boolean is(Trait trait) {
        return (traits & 1 << trait.ordinal()) != 0;
    }

    public String breed(int index) {
        return breeds.get(Math.clamp(index, 0, 3));
    }

    private static Map<String, Species> byType;

    /** The species of an entity type, or null when it is not a farm animal. */
    public static Species of(EntityType<?> type) {
        if (byType == null) {
            Map<String, Species> map = new HashMap<>();
            for (Species species : values()) {
                map.put(species.typeId, species);
            }
            byType = map;
        }
        return byType.get(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
    }

    public static Species byId(String id) {
        for (Species species : values()) {
            if (species.id.equals(id)) {
                return species;
            }
        }
        return null;
    }

    private static Produce give(Kind kind, Tool tool, String... items) {
        List<String> list = items.length == 1 ? List.of(items[0], items[0], items[0], items[0]) : List.of(items);
        return new Produce(kind, tool, list);
    }

    private static List<Produce> milk(String bottle) {
        return List.of(give(Kind.MILK, Tool.BOTTLE, "heirloompastures:" + bottle),
                give(Kind.MILK, Tool.PAIL, "heirloompastures:milk_pail"));
    }

    private static final String P = "heirloompastures:";

    public List<Produce> produce() {
        return switch (this) {
            case CATTLE, MOOSHROOM -> milk("cow_milk_bottle");
            case GOAT -> milk("goat_milk_bottle");
            case WATER_BUFFALO -> milk("buffalo_milk_bottle");
            case SHEEP -> List.of(give(Kind.MILK, Tool.BOTTLE, P + "sheep_milk_bottle"), give(Kind.MILK, Tool.PAIL, P + "milk_pail"),
                    give(Kind.FIBER, Tool.SHEARS, P + "fine_wool", P + "long_fleece", P + "long_fleece", P + "fine_wool"));
            case CHICKEN -> List.of(give(Kind.EGG, Tool.HAND, "minecraft:egg", P + "brown_egg", P + "speckled_egg", P + "blue_egg"),
                    give(Kind.FEATHER, Tool.BRUSH, "minecraft:feather"));
            case DUCK -> List.of(give(Kind.EGG, Tool.HAND, P + "duck_egg"), give(Kind.FEATHER, Tool.BRUSH, P + "duck_feather"));
            case GOOSE -> List.of(give(Kind.EGG, Tool.HAND, P + "goose_egg"), give(Kind.FEATHER, Tool.BRUSH, P + "down"));
            case TURKEY -> List.of(give(Kind.EGG, Tool.HAND, P + "turkey_egg"), give(Kind.FEATHER, Tool.BRUSH, P + "turkey_feather"));
            case QUAIL -> List.of(give(Kind.EGG, Tool.HAND, P + "quail_egg"), give(Kind.FEATHER, Tool.BRUSH, "minecraft:feather"));
            case RABBIT -> List.of(give(Kind.FIBER, Tool.SHEARS, "", "", P + "long_fleece", ""));
            case ALPACA -> List.of(give(Kind.FIBER, Tool.SHEARS, P + "alpaca_fleece"));
            case SILKWORM -> List.of(give(Kind.SILK, Tool.HAND, P + "silk_cocoons"));
            case DEER -> List.of(give(Kind.ANTLER, Tool.HAND, P + "antlers"));
            case BEE -> List.of(give(Kind.HONEY, Tool.BOTTLE, P + "wildflower_honey"));
            default -> List.of();
        };
    }
}
