package com.itmecasey.heirloompastures.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.Settings;
import com.itmecasey.heirloompastures.Species;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * What the animals give and drop, the incubator, the fishing net and trough manure, as pages every recipe viewer shows. Each
 * page is: the animal (its spawn egg) or block, what is used on it, what comes out, and a line saying how.
 */
public final class HusbandryPages {
    public static final ResourceLocation CATEGORY = com.itmecasey.heirloompastures.version.Ids.of(ModInfo.ID, "husbandry");
    public static final int WIDTH = 150;
    public static final int HEIGHT = 38;
    public static final int SOURCE_X = 2;
    public static final int TOOL_X = 22;
    public static final int ARROW_X = 42;
    public static final int OUTPUT_X = 68;
    public static final int SLOT_Y = 2;
    public static final int NOTE_Y = 26;

    public record Page(ResourceLocation id, ItemStack source, List<ItemStack> tool, List<ItemStack> outputs, Component note) {
    }

    private HusbandryPages() {
    }

    public static Component title() {
        return Component.translatable("gui.heirloompastures.husbandry");
    }

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(com.itmecasey.heirloompastures.version.Ids.of(id.contains(":") ? id : ModInfo.ID + ":" + id)));
    }

    private static ItemStack egg(Species species) {
        return stack(species.typeId() + "_spawn_egg");
    }

    private static Component days(String key, double days) {
        if (days == 1) {
            return Component.translatable("gui.heirloompastures." + key + "_one");
        }
        return Component.translatable("gui.heirloompastures." + key, new DecimalFormat("0.##").format(days));
    }

    private static JsonObject content() {
        String path = "/assets/" + ModInfo.ID + "/content.json";
        try (InputStream in = HusbandryPages.class.getResourceAsStream(path)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }

    private static void add(List<Page> pages, String id, ItemStack source, List<ItemStack> tool, List<ItemStack> outputs, Component note) {
        // four output slots fit a page
        for (int from = 0, part = 0; from < outputs.size(); from += 4, part++) {
            pages.add(new Page(com.itmecasey.heirloompastures.version.Ids.of(ModInfo.ID, "husbandry/" + id + (part == 0 ? "" : "_" + part)), source,
                    tool, outputs.subList(from, Math.min(from + 4, outputs.size())), note));
        }
    }

    public static List<Page> pages() {
        List<Page> pages = new ArrayList<>();
        JsonObject content = content();
        for (Species species : Species.values()) {
            for (Species.Produce produce : species.produce()) {
                List<String> ids = new ArrayList<>(produce.items().stream().filter(i -> !i.isEmpty()).distinct().toList());
                if (species == Species.BEE) {
                    for (String kind : new String[] {"clover", "lavender", "buckwheat", "orchard"}) {
                        ids.add(ModInfo.ID + ":" + kind + "_honey");
                    }
                }
                List<ItemStack> tool = switch (produce.tool()) {
                    case HAND -> List.of();
                    case SHEARS -> List.of(stack("minecraft:shears"));
                    case BRUSH -> List.of(stack("grooming_brush"));
                    case BOTTLE -> List.of(stack("minecraft:glass_bottle"));
                    case PAIL -> List.of(stack("empty_milk_pail"));
                };
                String kind = produce.kind().name().toLowerCase(Locale.ROOT);
                add(pages, species.id() + "_" + kind + "_" + produce.tool().name().toLowerCase(Locale.ROOT), egg(species), tool,
                        ids.stream().map(HusbandryPages::stack).toList(), days("every", Settings.refillDays(produce.kind())));
            }
            JsonElement drops = content.getAsJsonObject("drops").get(species.id());
            if (drops != null) {
                add(pages, species.id() + "_drops", egg(species), List.of(),
                        drops.getAsJsonArray().asList().stream().map(e -> stack(e.getAsString())).toList(),
                        Component.translatable("gui.heirloompastures.drops"));
            }
        }
        for (String id : new String[] {"minecraft:egg", "brown_egg", "speckled_egg", "blue_egg", "duck_egg", "goose_egg", "turkey_egg",
                "quail_egg"}) {
            String name = id.endsWith("_egg") && (id.startsWith("duck") || id.startsWith("goose") || id.startsWith("turkey")
                    || id.startsWith("quail")) ? id.substring(0, id.length() - 4) : "chicken";
            add(pages, "incubate_" + name + "_" + id.replace("minecraft:", ""), stack("incubator"), List.of(stack(id)),
                    List.of(egg(Species.byId(name))), days("incubate", Settings.incubateDays.get()));
        }
        add(pages, "fishing_net", stack("fishing_net"), List.of(stack("minecraft:water_bucket")),
                content.getAsJsonArray("catch").asList().stream().map(e -> stack(e.getAsString())).toList(),
                Component.translatable("gui.heirloompastures.net"));
        add(pages, "manure", stack("feed_trough"), List.of(stack("animal_feed"), stack("hay_bundle"), stack("minecraft:wheat")),
                List.of(stack("manure")), Component.translatable("gui.heirloompastures.manure"));
        return pages;
    }
}
