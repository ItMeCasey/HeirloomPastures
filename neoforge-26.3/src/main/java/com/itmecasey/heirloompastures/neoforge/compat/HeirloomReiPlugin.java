package com.itmecasey.heirloompastures.neoforge.compat;

import com.itmecasey.heirloompastures.ModInfo;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** REI: the husbandry pages. REI finds this class by its annotation, so only REI loads it. */
@REIPluginClient
public class HeirloomReiPlugin implements REIClientPlugin {
    private static final CategoryIdentifier<PageDisplay> ID = CategoryIdentifier.of(HusbandryPages.CATEGORY);

    /** For the dev check: opens the husbandry pages. */
    public static void show() {
        me.shedaniel.rei.api.client.view.ViewSearchBuilder.builder().addCategory(ID).open();
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new Category());
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (HusbandryPages.Page page : HusbandryPages.pages()) {
            registry.add(new PageDisplay(page));
        }
    }

    static final class PageDisplay extends BasicDisplay {
        /** These displays never travel, so the serializer only exists because REI asks every display for one. */
        private static final DisplaySerializer<PageDisplay> SERIALIZER = DisplaySerializer.of(
                MapCodec.unit(() -> {
                    throw new UnsupportedOperationException("Heirloom Pastures REI displays are client-side only");
                }),
                StreamCodec.of((buf, display) -> {
                    throw new UnsupportedOperationException("Heirloom Pastures REI displays are client-side only");
                }, buf -> {
                    throw new UnsupportedOperationException("Heirloom Pastures REI displays are client-side only");
                }),
                false);

        private final Component note;

        PageDisplay(HusbandryPages.Page page) {
            super(List.of(EntryIngredients.of(page.source()), EntryIngredients.ofItemStacks(page.tool())),
                    page.outputs().stream().map(EntryIngredients::of).toList(), Optional.of(page.id()));
            this.note = page.note();
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return ID;
        }

        @Override
        public DisplaySerializer<? extends PageDisplay> getSerializer() {
            return SERIALIZER;
        }
    }

    private static final class Category implements DisplayCategory<PageDisplay> {
        @Override
        public CategoryIdentifier<? extends PageDisplay> getCategoryIdentifier() {
            return ID;
        }

        @Override
        public Component getTitle() {
            return HusbandryPages.title();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(new ItemStack(BuiltInRegistries.ITEM.getValue(
                    Identifier.fromNamespaceAndPath(ModInfo.ID, "lineage_ledger"))));
        }

        @Override
        public int getDisplayHeight() {
            return HusbandryPages.HEIGHT + 8;
        }

        @Override
        public int getDisplayWidth(PageDisplay display) {
            return HusbandryPages.WIDTH + 8;
        }

        @Override
        public List<Widget> setupDisplay(PageDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int ox = bounds.x + 4;
            int oy = bounds.y + 4;
            widgets.add(Widgets.createSlot(new Point(ox + HusbandryPages.SOURCE_X + 1, oy + HusbandryPages.SLOT_Y + 1))
                    .entries(display.getInputEntries().get(0)).markInput());
            if (!display.getInputEntries().get(1).isEmpty()) {
                widgets.add(Widgets.createSlot(new Point(ox + HusbandryPages.TOOL_X + 1, oy + HusbandryPages.SLOT_Y + 1))
                        .entries(display.getInputEntries().get(1)).markInput());
            }
            widgets.add(Widgets.createArrow(new Point(ox + HusbandryPages.ARROW_X, oy + HusbandryPages.SLOT_Y)));
            for (int i = 0; i < display.getOutputEntries().size(); i++) {
                widgets.add(Widgets.createSlot(new Point(ox + HusbandryPages.OUTPUT_X + 20 * i + 1, oy + HusbandryPages.SLOT_Y + 1))
                        .entries(display.getOutputEntries().get(i)).markOutput());
            }
            widgets.add(Widgets.createLabel(new Point(ox + 2, oy + HusbandryPages.NOTE_Y), display.note).leftAligned().noShadow()
                    .color(0xFF404040, 0xFFBBBBBB));
            return widgets;
        }
    }
}
