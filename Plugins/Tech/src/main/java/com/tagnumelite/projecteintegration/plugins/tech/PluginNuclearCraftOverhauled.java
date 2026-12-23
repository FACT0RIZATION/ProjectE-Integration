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
import nc.recipe.ingredient.IFluidIngredient;
import nc.recipe.ingredient.IIngredient;
import nc.recipe.ingredient.IItemIngredient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

@PEIPlugin("nuclearcraft")
@OnlyIf(versionStartsWith = "2o.")
public class PluginNuclearCraftOverhauled extends APEIPlugin {
    private void addHandlerMapper(String fieldName, Supplier<AbstractRecipeHandler<? extends IRecipe>> supplier) {
        try {
            AbstractRecipeHandler<? extends IRecipe> handler = supplier.get();
            if (handler == null) {
                PEIApi.LOGGER.warn("NuclearCraft Overhauled recipe handler '{}' is null, skipping.", fieldName);
                return;
            }
            addMapper(new AbstractRecipeMapper(handler));
        } catch (Throwable t) {
            PEIApi.LOGGER.warn("Skipping NuclearCraft Overhauled recipe handler '{}': {}", fieldName, t.toString());
        }
    }

    @Override
    public void setup() {
        addHandlerMapper("manufactory", () -> NCRecipes.manufactory);
        addHandlerMapper("separator", () -> NCRecipes.separator);
        addHandlerMapper("decay_hastener", () -> NCRecipes.decay_hastener);
        addHandlerMapper("fuel_reprocessor", () -> NCRecipes.fuel_reprocessor);
        addHandlerMapper("alloy_furnace", () -> NCRecipes.alloy_furnace);
        addHandlerMapper("infuser", () -> NCRecipes.infuser);
        addHandlerMapper("melter", () -> NCRecipes.melter);
        addHandlerMapper("supercooler", () -> NCRecipes.supercooler);
        addHandlerMapper("electrolyzer", () -> NCRecipes.electrolyzer);
        addHandlerMapper("assembler", () -> NCRecipes.assembler);
        addHandlerMapper("ingot_former", () -> NCRecipes.ingot_former);
        addHandlerMapper("pressurizer", () -> NCRecipes.pressurizer);
        addHandlerMapper("chemical_reactor", () -> NCRecipes.chemical_reactor);
        addHandlerMapper("salt_mixer", () -> NCRecipes.salt_mixer);
        addHandlerMapper("crystallizer", () -> NCRecipes.crystallizer);
        addHandlerMapper("enricher", () -> NCRecipes.enricher);
        addHandlerMapper("extractor", () -> NCRecipes.extractor);
        addHandlerMapper("centrifuge", () -> NCRecipes.centrifuge);
        addHandlerMapper("rock_crusher", () -> NCRecipes.rock_crusher);
        addHandlerMapper("collector", () -> NCRecipes.collector);
        addHandlerMapper("decay_generator", () -> NCRecipes.decay_generator);
        addHandlerMapper("fission_moderator", () -> NCRecipes.fission_moderator);
        addHandlerMapper("fission_reflector", () -> NCRecipes.fission_reflector);
        addHandlerMapper("fission_irradiator", () -> NCRecipes.fission_irradiator);
        addHandlerMapper("pebble_fission", () -> NCRecipes.pebble_fission);
        addHandlerMapper("solid_fission", () -> NCRecipes.solid_fission);
        addHandlerMapper("fission_heating", () -> NCRecipes.fission_heating);
        addHandlerMapper("salt_fission", () -> NCRecipes.salt_fission);
        addHandlerMapper("fusion", () -> NCRecipes.fusion);
        addHandlerMapper("coolant_heater", () -> NCRecipes.coolant_heater);
        addHandlerMapper("heat_exchanger", () -> NCRecipes.heat_exchanger);
        addHandlerMapper("condenser", () -> NCRecipes.condenser);
        addHandlerMapper("turbine", () -> NCRecipes.turbine);
        addHandlerMapper("radiation_scrubber", () -> NCRecipes.radiation_scrubber);
        addHandlerMapper("radiation_block_mutation", () -> NCRecipes.radiation_block_mutation);
        addHandlerMapper("radiation_block_purification", () -> NCRecipes.radiation_block_purification);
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
                item_outputs.forEach(item -> {
                    output.addAll(item.getOutputStackList());
                });
                fluid_outputs.forEach(fluid -> {
                    output.addAll(fluid.getOutputStackList());
                });

                addConversion(output, ingredients.getMap());
            }
        }
    }
}
