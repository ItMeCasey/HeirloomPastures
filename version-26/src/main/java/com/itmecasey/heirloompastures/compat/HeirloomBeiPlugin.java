package com.itmecasey.heirloompastures.compat;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.bei.api.BeiPlugin;
import com.itmecasey.bei.api.CardPainter;
import com.itmecasey.bei.api.CustomRecipe;
import com.itmecasey.bei.api.IBeiPlugin;
import com.itmecasey.bei.api.ICategoryRegistration;
import com.itmecasey.bei.api.IRecipeRegistration;
import com.itmecasey.bei.api.RecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** Barely Enough Items: the husbandry pages. BEI finds this class by its annotation, so only BEI loads it. */
@BeiPlugin
public class HeirloomBeiPlugin implements IBeiPlugin {
    private RecipeCategory category;

    @Override
    public void registerCategories(ICategoryRegistration registration) {
        category = RecipeCategory.builder(HusbandryPages.CATEGORY).title(HusbandryPages.title())
                .station(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath(ModInfo.ID, "lineage_ledger"))))
                .size(HusbandryPages.WIDTH, HusbandryPages.HEIGHT)
                .input(HusbandryPages.SOURCE_X, HusbandryPages.SLOT_Y).input(HusbandryPages.TOOL_X, HusbandryPages.SLOT_Y)
                .output(HusbandryPages.OUTPUT_X, HusbandryPages.SLOT_Y).output(HusbandryPages.OUTPUT_X + 20, HusbandryPages.SLOT_Y)
                .output(HusbandryPages.OUTPUT_X + 40, HusbandryPages.SLOT_Y).output(HusbandryPages.OUTPUT_X + 60, HusbandryPages.SLOT_Y)
                .painter(new Note()).build();
        registration.register(category);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (HusbandryPages.Page page : HusbandryPages.pages()) {
            CustomRecipe.Builder builder = CustomRecipe.builder().id(page.id().toString()).input(page.source()).input(page.tool());
            page.outputs().forEach(builder::output);
            registration.add(category, builder.data(page).build());
        }
    }

    private static final class Note implements CardPainter {
        @Override
        public void paint(GuiGraphicsExtractor g, CustomRecipe recipe, int mouseX, int mouseY) {
            if (recipe.data() instanceof HusbandryPages.Page page) {
                g.text(Minecraft.getInstance().font, page.note(), 2, HusbandryPages.NOTE_Y, 0xFF909090, false);
            }
        }
    }
}
