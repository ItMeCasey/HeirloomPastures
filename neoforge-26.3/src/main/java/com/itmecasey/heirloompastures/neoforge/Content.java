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
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** Registers everything listed in {@code content.json}, which scripts/gen_assets.py writes from the art. Looks only; no mechanics. */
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
            String type = entry.get("type").getAsString();
            int stages = entry.has("stages") ? entry.get("stages").getAsInt() : 1;
            Supplier<Block> block = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK, id,
                    name -> create(type, stages, BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, name))));
            BLOCKS.add(block);
            if (entry.get("item").getAsBoolean()) {
                item(id, properties -> new BlockItem(block.get(), properties.useBlockDescriptionPrefix()));
            }
        }
        for (JsonElement element : content.getAsJsonArray("items")) {
            item(element.getAsString(), Item::new);
        }
        BarelyCoreTabs.register(ModInfo.ID, "main", Component.translatable("itemGroup." + ModInfo.ID),
                () -> ITEMS.get(0).get(), output -> ITEMS.forEach(item -> output.accept(item.get())));
    }

    private static void item(String id, Function<Item.Properties, Item> factory) {
        ITEMS.add(BarelyCoreRegistrations.register(ModInfo.ID, Registries.ITEM, id,
                name -> factory.apply(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, name)))));
    }

    private static Block create(String type, int stages, BlockBehaviour.Properties base) {
        BlockBehaviour.Properties wood = base.strength(2.0F, 3.0F).sound(SoundType.WOOD);
        return switch (type) {
            case "cube" -> new Block(wood);
            case "pillar" -> new RotatedPillarBlock(wood);
            case "leaves" -> new UntintedParticleLeavesBlock(0.0F, ParticleTypes.CHERRY_LEAVES, AmbientLeavesBlockSoundPlayer.noAmbientSound(),
                    base.strength(0.2F).sound(SoundType.GRASS).randomTicks().noOcclusion());
            case "plant" -> new PlantBlock(base.noCollision().instabreak().sound(SoundType.GRASS).noOcclusion());
            case "stairs" -> new StairBlock(Blocks.OAK_PLANKS.defaultBlockState(), wood) { };
            case "slab" -> new SlabBlock(wood);
            case "fence" -> new FenceBlock(wood);
            case "fence_gate" -> new FenceGateBlock(WoodType.OAK, wood);
            case "button" -> new ButtonBlock(BlockSetType.OAK, 30, base.noCollision().strength(0.5F)) { };
            case "pressure_plate" -> new PressurePlateBlock(BlockSetType.OAK, wood.noCollision()) { };
            case "door" -> new DoorBlock(BlockSetType.OAK, wood.noOcclusion()) { };
            case "trapdoor" -> new TrapDoorBlock(BlockSetType.OAK, wood.noOcclusion()) { };
            case "staged" -> StagedBlock.of(stages, wood.noOcclusion());
            case "crop" -> StagedBlock.of(stages, base.noCollision().instabreak().sound(SoundType.GRASS).noOcclusion());
            default -> throw new IllegalStateException("content.json has an unknown block type: " + type);
        };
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
