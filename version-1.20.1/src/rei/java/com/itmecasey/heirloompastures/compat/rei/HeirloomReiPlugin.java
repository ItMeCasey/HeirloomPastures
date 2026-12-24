package com.itmecasey.heirloompastures.compat.rei;

import com.itmecasey.heirloompastures.compat.Cards;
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
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** REI: the mod's pages. */
public class HeirloomReiPlugin implements REIClientPlugin {
    private static CategoryIdentifier<CardDisplay> id(ResourceLocation kind) {
        return CategoryIdentifier.of(kind);
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        for (Cards.Kind kind : Cards.kinds()) {
            registry.add(new Category(kind));
            registry.addWorkstations(id(kind.id()), EntryStacks.of(kind.station()));
        }
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        Cards.cards().forEach(card -> registry.add(new CardDisplay(card)));
    }

    static final class CardDisplay extends BasicDisplay {
        final Cards.Card card;

        CardDisplay(Cards.Card card) {
            super(card.inputs().stream().map(EntryIngredients::ofItemStacks).toList(),
                    card.outputs().stream().map(EntryIngredients::of).toList(), Optional.of(card.id()));
            this.card = card;
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return id(card.kind());
        }
    }

    private static final class Category implements DisplayCategory<CardDisplay> {
        private final Cards.Kind kind;

        Category(Cards.Kind kind) {
            this.kind = kind;
        }

        @Override
        public CategoryIdentifier<? extends CardDisplay> getCategoryIdentifier() {
            return id(kind.id());
        }

        @Override
        public Component getTitle() {
            return kind.title();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(kind.station());
        }

        @Override
        public int getDisplayHeight() {
            return Cards.HEIGHT + 8;
        }

        @Override
        public int getDisplayWidth(CardDisplay display) {
            return Cards.WIDTH + 8;
        }

        @Override
        public List<Widget> setupDisplay(CardDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int ox = bounds.x + 4;
            int oy = bounds.y + 4;
            List<EntryIngredient> inputs = display.getInputEntries();
            for (int i = 0; i < inputs.size(); i++) {
                if (!inputs.get(i).isEmpty()) {
                    widgets.add(Widgets.createSlot(new Point(ox + Cards.inputX(i) + 1, oy + Cards.inputY(i) + 1))
                            .entries(inputs.get(i)).markInput());
                }
            }
            widgets.add(Widgets.createArrow(new Point(ox + Cards.ARROW_X, oy + Cards.ARROW_Y)));
            List<EntryIngredient> outputs = display.getOutputEntries();
            for (int i = 0; i < outputs.size(); i++) {
                widgets.add(Widgets.createSlot(new Point(ox + Cards.outputX(i) + 1, oy + Cards.outputY(i) + 1))
                        .entries(outputs.get(i)).markOutput());
            }
            widgets.add(Widgets.createLabel(new Point(ox + 2, oy + Cards.NOTE_Y), display.card.note()).leftAligned().noShadow());
            return widgets;
        }
    }
}
