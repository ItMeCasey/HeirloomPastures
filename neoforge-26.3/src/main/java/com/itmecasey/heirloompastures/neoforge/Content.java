package com.itmecasey.heirloompastures.neoforge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import com.itmecasey.heirloompastures.ModInfo;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Registers everything listed in {@code content.json}, which scripts/gen_assets.py writes from the art. */
public final class Content {
    public static final List<Supplier<Block>> BLOCKS = new ArrayList<>();
    public static final List<Supplier<Item>> ITEMS = new ArrayList<>();

    private Content() {
    }

    public static void register() {
        JsonObject content = read();
        for (JsonElement element : content.getAsJsonArray("blocks")) {
            JsonObject entry = element.getAsJsonObject();
            String id = entry.get("id").getAsString();
            CareBlock.Kind kind = CareBlock.Kind.valueOf(id.toUpperCase(Locale.ROOT));
            Supplier<Block> block = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK, id,
                    name -> new CareBlock(kind, BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, name))
                            .strength(2.0F, 3.0F).sound(SoundType.WOOD).noOcclusion()));
            BLOCKS.add(block);
            item(id, properties -> kind == CareBlock.Kind.ANIMAL_CRATE
                    ? new CrateItem(block.get(), properties.useBlockDescriptionPrefix())
                    : new BlockItem(block.get(), properties.useBlockDescriptionPrefix()));
        }
        // first, so the full pail can name it as what is left after crafting
        Supplier<Item> pail = item("empty_milk_pail", properties -> new Item(properties.stacksTo(16)));
        for (JsonElement element : content.getAsJsonArray("items")) {
            String id = element.getAsString();
            if (id.equals("empty_milk_pail")) {
                continue;
            }
            item(id, properties -> create(id, properties, pail));
        }
        BarelyCoreTabs.register(ModInfo.ID, "main", Component.translatable("itemGroup." + ModInfo.ID),
                () -> ITEMS.get(0).get(), output -> ITEMS.forEach(item -> output.accept(item.get())));
    }

    private static Item create(String id, Item.Properties properties, Supplier<Item> pail) {
        if (id.equals("fishing_net")) {
            return new FishingNetItem(properties.stacksTo(1));
        }
        if (id.equals("milk_pail")) {
            return new Item(properties.stacksTo(1).craftRemainder(pail.get()));
        }
        if (id.equals("lineage_ledger") || id.equals("grooming_brush") || id.equals("hoof_clippers")) {
            return new Item(properties.stacksTo(1));
        }
        if (id.endsWith("_milk_bottle")) {
            return new Item(food(properties.stacksTo(16), "milk").component(DataComponents.CONSUMABLE, Consumables.DEFAULT_DRINK)
                    .usingConvertsTo(Items.GLASS_BOTTLE).craftRemainder(Items.GLASS_BOTTLE));
        }
        if (id.endsWith("_honey")) {
            return new Item(food(properties.stacksTo(16), "honey").component(DataComponents.CONSUMABLE, Consumables.HONEY_BOTTLE)
                    .usingConvertsTo(Items.GLASS_BOTTLE).craftRemainder(Items.GLASS_BOTTLE));
        }
        String food = switch (id) {
            case "raw_carp", "raw_catfish", "raw_perch", "raw_tilapia", "raw_trout", "raw_crayfish" -> "rawFish";
            case "raw_buffalo", "raw_duck", "raw_goat", "raw_goose", "raw_quail", "raw_turkey", "raw_venison" -> "rawMeat";
            case "snail" -> "snail";
            default -> null;
        };
        if (food != null) {
            food(properties, food).component(DataComponents.CONSUMABLE, Consumables.DEFAULT_FOOD);
        }
        return new Item(properties);
    }

    /** Food values come from the config, read when the item's components are built. */
    private static Item.Properties food(Item.Properties properties, String name) {
        return properties.delayedComponent(DataComponents.FOOD,
                context -> new FoodProperties(Settings.hunger(name), Settings.saturation(name), false));
    }

    private static Supplier<Item> item(String id, Function<Item.Properties, Item> factory) {
        Supplier<Item> item = BarelyCoreRegistrations.register(ModInfo.ID, Registries.ITEM, id,
                name -> factory.apply(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, name))));
        ITEMS.add(item);
        return item;
    }

    private static JsonObject read() {
        String path = "/assets/" + ModInfo.ID + "/content.json";
        try (InputStream in = Content.class.getResourceAsStream(path);
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
