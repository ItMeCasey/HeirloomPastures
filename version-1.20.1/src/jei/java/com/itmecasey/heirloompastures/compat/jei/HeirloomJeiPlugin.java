package com.itmecasey.heirloompastures.compat.jei;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.compat.Cards;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** JEI. With BEI, which runs JEI plugins too, nothing is added here: BEI's own plugin has the pages. */
@JeiPlugin
public class HeirloomJeiPlugin implements IModPlugin {
    private final Map<ResourceLocation, RecipeType<Cards.Card>> types = new HashMap<>();

    private static boolean own() {
        return !BarelyCoreMods.isLoaded("bei");
    }

    private RecipeType<Cards.Card> type(ResourceLocation kind) {
        return types.computeIfAbsent(kind, id -> new RecipeType<>(id, Cards.Card.class));
    }

    @Override
    public ResourceLocation getPluginUid() {
        return com.itmecasey.heirloompastures.version.Ids.of(ModInfo.ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (!own()) {
            return;
        }
        for (Cards.Kind kind : Cards.kinds()) {
            registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper(), kind, type(kind.id())));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (!own()) {
            return;
        }
        List<Cards.Card> cards = Cards.cards();
        for (Cards.Kind kind : Cards.kinds()) {
            registration.addRecipes(type(kind.id()), cards.stream().filter(card -> card.kind().equals(kind.id())).toList());
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!own()) {
            return;
        }
        for (Cards.Kind kind : Cards.kinds()) {
            registration.addRecipeCatalyst(kind.station(), type(kind.id()));
        }
    }

    private static final class Category implements IRecipeCategory<Cards.Card> {
        private final Cards.Kind kind;
        private final RecipeType<Cards.Card> type;
        private final IDrawable icon;
        private final IDrawable background;
        private final IDrawable slot;

        Category(IGuiHelper gui, Cards.Kind kind, RecipeType<Cards.Card> type) {
            this.kind = kind;
            this.type = type;
            this.icon = gui.createDrawableItemStack(kind.station());
            this.background = gui.createBlankDrawable(Cards.WIDTH, Cards.HEIGHT);
            this.slot = gui.getSlotDrawable();
        }

        @Override
        public RecipeType<Cards.Card> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return kind.title();
        }

        @Override
        @SuppressWarnings({"deprecation", "removal"})
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Cards.Card card, IFocusGroup focuses) {
            for (int i = 0; i < card.inputs().size(); i++) {
                if (!card.inputs().get(i).isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.INPUT, Cards.inputX(i) + 1, Cards.inputY(i) + 1)
                            .addItemStacks(card.inputs().get(i));
                }
            }
            for (int i = 0; i < card.outputs().size(); i++) {
                builder.addSlot(RecipeIngredientRole.OUTPUT, Cards.outputX(i) + 1, Cards.outputY(i) + 1)
                        .addItemStack(card.outputs().get(i));
            }
        }

        @Override
        public void draw(Cards.Card card, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            for (int i = 0; i < card.inputs().size(); i++) {
                if (!card.inputs().get(i).isEmpty()) {
                    slot.draw(g, Cards.inputX(i), Cards.inputY(i));
                }
            }
            for (int i = 0; i < card.outputs().size(); i++) {
                slot.draw(g, Cards.outputX(i), Cards.outputY(i));
            }
            g.drawString(Minecraft.getInstance().font, "\u2192", Cards.ARROW_X + 4, Cards.ARROW_Y + 5, 0xFF606060, false);
            g.drawString(Minecraft.getInstance().font, card.note(), 2, Cards.NOTE_Y, 0xFF606060, false);
        }

        @Override
        public ResourceLocation getRegistryName(Cards.Card card) {
            return card.id();
        }
    }
}
