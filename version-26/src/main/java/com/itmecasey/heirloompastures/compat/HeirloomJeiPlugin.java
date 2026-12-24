package com.itmecasey.heirloompastures.compat;

import com.itmecasey.heirloompastures.ModInfo;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

/** JEI: the husbandry pages. JEI finds this class by its annotation, so only JEI loads it. */
@JeiPlugin
public class HeirloomJeiPlugin implements IModPlugin {
    private static final IRecipeType<HusbandryPages.Page> TYPE = IRecipeType.create(HusbandryPages.CATEGORY, HusbandryPages.Page.class);

    private static IJeiRuntime runtime;

    /** BEI runs JEI plugins too; it has our own BEI plugin, so this one stays out of its way. */
    private static boolean bei() {
        return BarelyCoreMods.isLoaded("bei");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    /** For the dev check: opens the husbandry pages. */
    @SuppressWarnings("removal") // JEI for 26.1.2 and 26.2 does not have the replacement, and this class is shared
    public static void show() {
        runtime.getRecipesGui().showTypes(java.util.List.of(TYPE));
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(ModInfo.ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (bei()) {
            return;
        }
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (!bei()) {
            registration.addRecipes(TYPE, HusbandryPages.pages());
        }
    }

    private static final class Category implements IRecipeCategory<HusbandryPages.Page> {
        private final IDrawable icon;

        Category(IGuiHelper gui) {
            Item ledger = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(ModInfo.ID, "lineage_ledger"));
            this.icon = gui.createDrawableItemLike(ledger);
        }

        @Override
        public IRecipeType<HusbandryPages.Page> getRecipeType() {
            return TYPE;
        }

        @Override
        public Component getTitle() {
            return HusbandryPages.title();
        }

        @Override
        public int getWidth() {
            return HusbandryPages.WIDTH;
        }

        @Override
        public int getHeight() {
            return HusbandryPages.HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, HusbandryPages.Page page, IFocusGroup focuses) {
            builder.addInputSlot(HusbandryPages.SOURCE_X + 1, HusbandryPages.SLOT_Y + 1).setStandardSlotBackground().add(page.source());
            if (!page.tool().isEmpty()) {
                builder.addInputSlot(HusbandryPages.TOOL_X + 1, HusbandryPages.SLOT_Y + 1).setStandardSlotBackground()
                        .addItemStacks(page.tool());
            }
            for (int i = 0; i < page.outputs().size(); i++) {
                builder.addOutputSlot(HusbandryPages.OUTPUT_X + 20 * i + 1, HusbandryPages.SLOT_Y + 1).setStandardSlotBackground()
                        .add(page.outputs().get(i));
            }
        }

        @Override
        public void draw(HusbandryPages.Page page, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
            g.text(Minecraft.getInstance().font, page.note(), 2, HusbandryPages.NOTE_Y, 0xFF404040, false);
        }

        @Override
        public Identifier getIdentifier(HusbandryPages.Page page) {
            return page.id();
        }
    }
}
