/*
 * Copyright (c) 2019-2020 TagnumElite
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package com.tagnumelite.projecteintegration.plugins.tech;

import com.tagnumelite.projecteintegration.api.PEIApi;
import com.tagnumelite.projecteintegration.api.mappers.PEIMapper;
import com.tagnumelite.projecteintegration.api.plugin.APEIPlugin;
import com.tagnumelite.projecteintegration.api.plugin.OnlyIf;
import com.tagnumelite.projecteintegration.api.plugin.PEIPlugin;
import moze_intel.projecte.emc.IngredientMap;
import nc.recipe.AbstractRecipeHandler;
import nc.recipe.IRecipe;
import nc.recipe.NCRecipes;
import nc.recipe.ingredient.IChanceFluidIngredient;
import nc.recipe.ingredient.IChanceItemIngredient;
import nc.recipe.ingredient.IFluidIngredient;
import nc.recipe.ingredient.IIngredient;
import nc.recipe.ingredient.IItemIngredient;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

@PEIPlugin("nuclearcraft")
@OnlyIf(versionStartsWith = "2o.")
public class PluginNuclearCraftOverhauled extends APEIPlugin {
    @SuppressWarnings("unchecked")
    private void addHandlerMapper(String fieldName) {
        try {
            Field field = NCRecipes.class.getField(fieldName);
            Object value = field.get(null);
            if (value == null) {
                PEIApi.LOGGER.warn("NuclearCraft Overhauled recipe handler '{}' is null, skipping.", fieldName);
                return;
            }
            if (!(value instanceof AbstractRecipeHandler)) {
                PEIApi.LOGGER.warn("NuclearCraft Overhauled field '{}' is not an AbstractRecipeHandler ({}), skipping.",
                    fieldName, value.getClass().getName());
                return;
            }
            addMapper(new AbstractRecipeMapper((AbstractRecipeHandler<? extends IRecipe>) value));
        } catch (Throwable t) {
            PEIApi.LOGGER.warn("Skipping NuclearCraft Overhauled recipe handler '{}': {}", fieldName, t.toString());
        }
    }

    @Override
    public void setup() {
        addHandlerMapper("manufactory");
        addHandlerMapper("separator");
        addHandlerMapper("decay_hastener");
        addHandlerMapper("fuel_reprocessor");
        addHandlerMapper("alloy_furnace");
        addHandlerMapper("infuser");
        addHandlerMapper("melter");
        addHandlerMapper("supercooler");
        addHandlerMapper("electrolyzer");
        addHandlerMapper("assembler");
        addHandlerMapper("ingot_former");
        addHandlerMapper("pressurizer");
        addHandlerMapper("chemical_reactor");
        addHandlerMapper("salt_mixer");
        addHandlerMapper("crystallizer");
        addHandlerMapper("enricher");
        addHandlerMapper("extractor");
        addHandlerMapper("centrifuge");
        addHandlerMapper("rock_crusher");
        addHandlerMapper("collector");
        addHandlerMapper("decay_generator");
        addHandlerMapper("fission_moderator");
        addHandlerMapper("fission_reflector");
        addHandlerMapper("fission_irradiator");
        addHandlerMapper("pebble_fission");
        addHandlerMapper("solid_fission");
        addHandlerMapper("fission_heating");
        addHandlerMapper("salt_fission");
        addHandlerMapper("fusion");
        addHandlerMapper("coolant_heater");
        addHandlerMapper("heat_exchanger");
        addHandlerMapper("condenser");
        addHandlerMapper("turbine");
        addHandlerMapper("radiation_scrubber");
        addHandlerMapper("radiation_block_mutation");
        addHandlerMapper("radiation_block_purification");
    }

    private static class AbstractRecipeMapper extends PEIMapper {
        private final AbstractRecipeHandler<? extends IRecipe> handler;

        public AbstractRecipeMapper(AbstractRecipeHandler<? extends IRecipe> handler) {
            super(handler.getName());
            this.handler = handler;
        }

        private <S> Object getObjectFromIIngredient(IIngredient<S> ingredient) {
            Object obj = new Object();
            ingredient.getInputStackList().forEach(ing -> addRecipe(1, obj, ing));
            return obj;
        }

        @Override
        public void setup() {
            for (IRecipe recipe : handler.getRecipeList()) {

                List<IItemIngredient> item_inputs = recipe.getItemIngredients();
                List<IFluidIngredient> fluid_inputs = recipe.getFluidIngredients();

                List<IItemIngredient> item_outputs = recipe.getItemProducts();
                List<IFluidIngredient> fluid_outputs = recipe.getFluidProducts();

                if ((item_inputs.size() <= 0 && fluid_inputs.size() <= 0) || (item_outputs.size() <= 0 && fluid_outputs.size() <= 0)) {
                    PEIApi.LOGGER.warn("Invalid Recipe from `{}`", handler.getName());
                    continue;
                }

                IngredientMap<Object> ingredients = new IngredientMap<>();

                for (IItemIngredient input : item_inputs) {
                    ingredients.addIngredient(getObjectFromIIngredient(input), input.getMaxStackSize(0));
                }

                for (IFluidIngredient input : fluid_inputs) {
                    ingredients.addIngredient(getObjectFromIIngredient(input), input.getMaxStackSize(0));
                }

                ArrayList<Object> output = new ArrayList<>();
                boolean hasItemOutput = false;
                boolean hasFluidOutput = false;

                for (IItemIngredient item : item_outputs) {
                    if (item == null || item.isEmpty()) {
                        continue;
                    }
                    if (item instanceof IChanceItemIngredient && ((IChanceItemIngredient) item).getChancePercent() < 100) {
                        continue;
                    }
                    ItemStack stack = item.getStack();
                    if (stack != null && !stack.isEmpty()) {
                        output.add(stack.copy());
                        hasItemOutput = true;
                    }
                }

                for (IFluidIngredient fluid : fluid_outputs) {
                    if (fluid == null || fluid.isEmpty()) {
                        continue;
                    }
                    if (fluid instanceof IChanceFluidIngredient && ((IChanceFluidIngredient) fluid).getChancePercent() < 100) {
                        continue;
                    }
                    FluidStack fluidStack = fluid.getStack();
                    if (fluidStack != null && fluidStack.amount > 0) {
                        output.add(fluidStack.copy());
                        hasFluidOutput = true;
                    }
                }

                if (output.isEmpty()) {
                    continue;
                }

                // Skip mixed item+fluid multi-outputs where stack counts and mB are incommensurable
                if (hasItemOutput && hasFluidOutput) {
                    continue;
                }

                addConversion(output, ingredients.getMap());
            }
        }
    }
}
