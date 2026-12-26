package com.itmecasey.heirloompastures.compat.emi;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.heirloompastures.compat.Cards;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** EMI: the mod's pages. */
@EmiEntrypoint
public class HeirloomEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        Map<ResourceLocation, EmiRecipeCategory> categories = new HashMap<>();
        for (Cards.Kind kind : Cards.kinds()) {
            EmiStack station = EmiStack.of(kind.station());
            EmiRecipeCategory category = new EmiRecipeCategory(kind.id(), station) {
                @Override
                public Component getName() {
                    return kind.title();
                }
            };
            categories.put(kind.id(), category);
            registry.addCategory(category);
            registry.addWorkstation(category, station);
        }
        for (Cards.Card card : Cards.cards()) {
            registry.addRecipe(new CardRecipe(categories.get(card.kind()), card));
        }
    }

    private static final class CardRecipe extends BasicEmiRecipe {
        private final Cards.Card card;

        CardRecipe(EmiRecipeCategory category, Cards.Card card) {
            super(category, com.itmecasey.heirloompastures.version.Ids.of(ModInfo.ID, "/" + card.id().getPath()), Cards.WIDTH, Cards.HEIGHT);
            this.card = card;
            card.inputs().forEach(slot -> inputs.add(EmiIngredient.of(slot.stream().map(EmiStack::of).toList())));
            card.outputs().forEach(stack -> outputs.add(EmiStack.of(stack)));
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            for (int i = 0; i < inputs.size(); i++) {
                if (!inputs.get(i).isEmpty()) {
                    widgets.addSlot(inputs.get(i), Cards.inputX(i), Cards.inputY(i));
                }
            }
            widgets.addTexture(EmiTexture.EMPTY_ARROW, Cards.ARROW_X, Cards.ARROW_Y);
            for (int i = 0; i < outputs.size(); i++) {
                widgets.addSlot(outputs.get(i), Cards.outputX(i), Cards.outputY(i)).recipeContext(this);
            }
            widgets.addText(card.note(), 2, Cards.NOTE_Y, 0xFF606060, false);
        }
    }
}
