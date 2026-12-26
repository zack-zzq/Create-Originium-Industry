package com.mealuet.create_originium_industry.compat.jei;

import com.mealuet.create_originium_industry.client.ViewerDrawing;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerCategory;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerLayout;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerPage;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.IdentityHashMap;
import java.util.Map;

/** JEI owns ingredient lookup, cycling and hover interaction. */
@SuppressWarnings("removal") // JEI 19.8 requires getBackground and the original slot callback.
final class ViewerRecipeCategory<T extends ViewerPage> implements IRecipeCategory<T> {
    private final RecipeType<T> type;
    private final Component title;
    private final IDrawable icon;
    private final IDrawable background;
    private final Map<T, ViewerLayout> layouts = new IdentityHashMap<>();

    ViewerRecipeCategory(IGuiHelper gui, RecipeType<T> type, ViewerCategory category) {
        this.type = type;
        this.title = category.title();
        this.icon = gui.createDrawableItemStack(category.icon());
        this.background = gui.createBlankDrawable(ViewerLayout.WIDTH, ViewerLayout.HEIGHT);
    }

    @Override public RecipeType<T> getRecipeType() { return type; }
    @Override public Component getTitle() { return title; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public IDrawable getBackground() { return background; }
    @Override public int getWidth() { return ViewerLayout.WIDTH; }
    @Override public int getHeight() { return ViewerLayout.HEIGHT; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, T page, IFocusGroup focuses) {
        for (var slot : layout(page).slots()) {
            RecipeIngredientRole role = switch (slot.role()) {
                case INPUT -> RecipeIngredientRole.INPUT;
                case OUTPUT -> RecipeIngredientRole.OUTPUT;
                case ATTACHMENT -> RecipeIngredientRole.CATALYST;
            };
            IIngredientAcceptor<?> acceptor = slot.visible()
                    ? builder.addSlot(role, slot.x(), slot.y())
                    : builder.addInvisibleIngredients(role);
            switch (slot.stack()) {
                case ViewerPage.ItemInput input -> acceptor.addIngredients(input.ingredient());
                case ViewerPage.FluidSlot fluid -> {
                    acceptor.addIngredients(NeoForgeTypes.FLUID_STACK, fluid.choices());
                    if (acceptor instanceof IRecipeSlotBuilder visible) {
                        visible.setFluidRenderer(fluid.choices().getFirst().getAmount(), false, 16, 16);
                    }
                }
                case ViewerPage.ItemOutput output -> {
                    acceptor.addItemStack(output.stack());
                    if (output.chance() < 1 && acceptor instanceof IRecipeSlotBuilder visible) {
                        visible.addTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable(
                                "jei.create_originium_industry.chance", ViewerDrawing.chance(output.chance()))));
                    }
                }
            }
        }
    }

    @Override
    public void draw(T page, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        ViewerDrawing.draw(graphics, page, layout(page));
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, T page, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (mouseY >= 0 && mouseY < ViewerLayout.HEADER) {
            tooltip.addAll(ViewerDrawing.tooltip(page, layout(page)));
        }
    }

    private ViewerLayout layout(T page) {
        return layouts.computeIfAbsent(page, ViewerLayout::of);
    }
}
