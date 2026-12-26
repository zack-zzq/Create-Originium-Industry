package com.mealuet.create_originium_industry.compat.emi;

import com.mealuet.create_originium_industry.client.ViewerDrawing;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerLayout;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerPage;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/** A reference for an existing process. Create owns the actual craft and recipe tree. */
final class ViewerEmiRecipe implements EmiRecipe {
    private final EmiRecipeCategory category;
    private final ViewerPage page;
    private final ViewerLayout layout;
    private final ResourceLocation id;
    private final List<BoundSlot> slots;
    private final List<EmiIngredient> inputs;
    private final List<EmiIngredient> catalysts;
    private final List<EmiStack> outputs;

    private record BoundSlot(ViewerLayout.Slot slot, EmiIngredient ingredient) {}

    ViewerEmiRecipe(EmiRecipeCategory category, ViewerPage page) {
        this.category = category;
        this.page = page;
        layout = ViewerLayout.of(page);
        id = page.viewerId(category.getId());
        slots = layout.slots().stream().map(slot -> new BoundSlot(slot, ingredient(slot.stack()))).toList();
        List<EmiIngredient> inputs = new ArrayList<>();
        List<EmiIngredient> catalysts = new ArrayList<>();
        List<EmiStack> outputs = new ArrayList<>();
        for (BoundSlot bound : slots) {
            switch (bound.slot().role()) {
                case INPUT -> inputs.add(bound.ingredient());
                case ATTACHMENT -> catalysts.add(bound.ingredient());
                case OUTPUT -> outputs.addAll(bound.ingredient().getEmiStacks());
            }
        }
        this.inputs = List.copyOf(inputs);
        this.catalysts = List.copyOf(catalysts);
        this.outputs = List.copyOf(outputs);
    }

    private static EmiIngredient ingredient(ViewerPage.Stack stack) {
        return switch (stack) {
            case ViewerPage.ItemInput input -> EmiIngredient.of(input.ingredient());
            case ViewerPage.ItemOutput product -> EmiStack.of(product.stack()).setChance(product.chance());
            case ViewerPage.FluidSlot fluid -> EmiIngredient.of(
                    fluid.choices().stream().map(ViewerEmiRecipe::fluid).toList());
        };
    }

    private static EmiStack fluid(FluidStack stack) {
        return EmiStack.of(stack.getFluid(), stack.getComponentsPatch(), stack.getAmount());
    }

    @Override public EmiRecipeCategory getCategory() { return category; }
    @Override public ResourceLocation getId() { return id; }
    @Override public int getDisplayWidth() { return ViewerLayout.WIDTH; }
    @Override public int getDisplayHeight() { return ViewerLayout.HEIGHT; }
    @Override public boolean supportsRecipeTree() { return false; }
    @Override public boolean hideCraftable() { return true; }

    @Override public List<EmiIngredient> getInputs() { return inputs; }
    @Override public List<EmiIngredient> getCatalysts() { return catalysts; }
    @Override public List<EmiStack> getOutputs() { return outputs; }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addDrawable(0, 0, getDisplayWidth(), getDisplayHeight(),
                (graphics, x, y, delta) -> ViewerDrawing.draw(graphics, page, layout));
        widgets.addTooltipText(ViewerDrawing.tooltip(page, layout), 0, 0, getDisplayWidth(), ViewerLayout.HEADER);
        for (BoundSlot bound : slots) {
            var slot = bound.slot();
            if (!slot.visible()) continue;
            var widget = widgets.addSlot(bound.ingredient(), slot.x() - 1, slot.y() - 1).drawBack(false);
            if (slot.role() == ViewerLayout.Role.OUTPUT) widget.recipeContext(this);
            if (slot.role() == ViewerLayout.Role.ATTACHMENT) widget.catalyst(true);
        }
    }
}
