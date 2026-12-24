package com.itmecasey.heirloompastures.compat;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The pages as JEI, REI and EMI draw them: one shape for the three, with no viewer classes here. */
public final class Cards {
    /** One category and the item that stands for it. */
    public record Kind(ResourceLocation id, Component title, ItemStack station) {
    }

    public record Card(ResourceLocation kind, ResourceLocation id, List<List<ItemStack>> inputs, List<ItemStack> outputs, Component note) {
    }

    private Cards() {
    }

    public static final int WIDTH = HusbandryPages.WIDTH;
    public static final int HEIGHT = HusbandryPages.HEIGHT;
    public static final int ARROW_X = HusbandryPages.ARROW_X;
    public static final int ARROW_Y = HusbandryPages.SLOT_Y;
    public static final int NOTE_Y = HusbandryPages.NOTE_Y;

    public static int inputX(int i) {
        return i == 0 ? HusbandryPages.SOURCE_X : HusbandryPages.TOOL_X;
    }

    public static int inputY(int i) {
        return HusbandryPages.SLOT_Y;
    }

    public static int outputX(int i) {
        return HusbandryPages.OUTPUT_X + i * 20;
    }

    public static int outputY(int i) {
        return HusbandryPages.SLOT_Y;
    }

    public static List<Kind> kinds() {
        return List.of(new Kind(HusbandryPages.CATEGORY, HusbandryPages.title(), new ItemStack(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.get(com.itmecasey.heirloompastures.version.Ids.of("heirloompastures:lineage_ledger")))));
    }

    public static List<Card> cards() {
        return HusbandryPages.pages().stream().map(page -> new Card(HusbandryPages.CATEGORY, page.id(),
                List.of(List.of(page.source()), page.tool()), page.outputs(), page.note())).toList();
    }
}
