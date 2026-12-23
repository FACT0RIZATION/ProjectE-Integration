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
import com.tagnumelite.projecteintegration.api.plugin.PEIPlugin;
import moze_intel.projecte.emc.IngredientMap;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

@PEIPlugin("qmd")
public class PluginQMD extends APEIPlugin {
    private static final String QMD_RECIPES_CLASS = "lach_01298.qmd.recipes.QMDRecipes";

    private void addQmdHandler(Class<?> qmdRecipesClass, String fieldName, boolean defaultEnabled) {
        try {
            Field field = qmdRecipesClass.getField(fieldName);
            Object handler = field.get(null);
            if (handler == null) {
                PEIApi.LOGGER.warn("QMD recipe handler '{}' is null, skipping.", fieldName);
                return;
            }
            addMapper(new QMDRecipeMapper(fieldName, handler, !defaultEnabled));
        } catch (Throwable t) {
            PEIApi.LOGGER.warn("Skipping QMD recipe handler '{}': {}", fieldName, t.toString());
        }
    }

    @Override
    public void setup() {
        Class<?> qmdRecipesClass;
        try {
            qmdRecipesClass = Class.forName(QMD_RECIPES_CLASS);
        } catch (Throwable t) {
            PEIApi.LOGGER.warn("Failed to load {}: {}", QMD_RECIPES_CLASS, t.toString());
            return;
        }

        // Conservative / default-enabled machines
        addQmdHandler(qmdRecipesClass, "cell_filling", true);
        addQmdHandler(qmdRecipesClass, "liquefier", true);
        addQmdHandler(qmdRecipesClass, "vacuum_chamber_heating", true);

        // Opt-in / default-disabled machines (particle, multi-output, or ore-multiplying)
        addQmdHandler(qmdRecipesClass, "irradiator", false);
        addQmdHandler(qmdRecipesClass, "target_chamber", false);
        addQmdHandler(qmdRecipesClass, "mass_spectrometer", false);
        addQmdHandler(qmdRecipesClass, "nucleosynthesis_chamber", false);
        addQmdHandler(qmdRecipesClass, "neutral_containment", false);
        addQmdHandler(qmdRecipesClass, "decay_chamber", false);
        addQmdHandler(qmdRecipesClass, "collision_chamber", false);
        addQmdHandler(qmdRecipesClass, "beam_dump", false);
        addQmdHandler(qmdRecipesClass, "ore_leacher", false);

        // Intentionally skipped non-recipe handlers:
        // accelerator_source, accelerator_cooling, liquefier_coolant, irradiator_fuel
    }

    private static class QMDRecipeMapper extends PEIMapper {
        private final Object handler;

        public QMDRecipeMapper(String name, Object handler, boolean disabledByDefault) {
            super(name, disabledByDefault);
            this.handler = handler;
        }

        private static List<?> invokeList(Object target, String methodName) {
            try {
                Method method = target.getClass().getMethod(methodName);
                Object result = method.invoke(target);
                if (result instanceof List) {
                    return (List<?>) result;
                }
            } catch (Throwable ignored) {
            }
            return null;
        }

        private static Object invokeNoArg(Object target, String methodName) {
            try {
                Method method = target.getClass().getMethod(methodName);
                return method.invoke(target);
            } catch (Throwable ignored) {
                return null;
            }
        }

        private static boolean isEmptyIngredient(Object ingredient) {
            if (ingredient == null) {
                return true;
            }
            Object empty = invokeNoArg(ingredient, "isEmpty");
            return empty instanceof Boolean && (Boolean) empty;
        }

        private static int getMaxStackSize(Object ingredient) {
            try {
                Method method = ingredient.getClass().getMethod("getMaxStackSize", int.class);
                Object res = method.invoke(ingredient, 0);
                if (res instanceof Number) {
                    return ((Number) res).intValue();
                }
            } catch (Throwable ignored) {
            }
            return 1;
        }

        private static boolean isLowChanceIngredient(Object ingredient) {
            try {
                Method method = ingredient.getClass().getMethod("getChancePercent");
                Object res = method.invoke(ingredient);
                if (res instanceof Number && ((Number) res).intValue() < 100) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
            return false;
        }

        private Object buildInputChoiceObject(Object ingredient) {
            List<?> stacks = invokeList(ingredient, "getInputStackList");
            if (stacks == null || stacks.isEmpty()) {
                return null;
            }
            Object obj = new Object();
            int added = 0;
            for (Object entry : stacks) {
                if (entry instanceof ItemStack) {
                    ItemStack stack = (ItemStack) entry;
                    if (!stack.isEmpty()) {
                        addRecipe(1, obj, stack.copy());
                        added++;
                    }
                } else if (entry instanceof FluidStack) {
                    FluidStack fluid = (FluidStack) entry;
                    if (fluid.amount > 0) {
                        addRecipe(1, obj, fluid.copy());
                        added++;
                    }
                }
            }
            return added > 0 ? obj : null;
        }

        @Override
        public void setup() {
            List<?> recipes = invokeList(handler, "getRecipeList");
            if (recipes == null || recipes.isEmpty()) {
                return;
            }

            for (Object recipe : recipes) {
                if (recipe == null) {
                    continue;
                }
                try {
                    List<?> itemInputs = invokeList(recipe, "getItemIngredients");
                    List<?> fluidInputs = invokeList(recipe, "getFluidIngredients");
                    List<?> itemOutputs = invokeList(recipe, "getItemProducts");
                    List<?> fluidOutputs = invokeList(recipe, "getFluidProducts");

                    IngredientMap<Object> ingredients = new IngredientMap<>();
                    int validInputCount = 0;

                    if (itemInputs != null) {
                        for (Object ing : itemInputs) {
                            if (isEmptyIngredient(ing)) {
                                continue;
                            }
                            Object choice = buildInputChoiceObject(ing);
                            int amount = getMaxStackSize(ing);
                            if (choice != null && amount > 0) {
                                ingredients.addIngredient(choice, amount);
                                validInputCount++;
                            }
                        }
                    }

                    if (fluidInputs != null) {
                        for (Object ing : fluidInputs) {
                            if (isEmptyIngredient(ing)) {
                                continue;
                            }
                            Object choice = buildInputChoiceObject(ing);
                            int amount = getMaxStackSize(ing);
                            if (choice != null && amount > 0) {
                                ingredients.addIngredient(choice, amount);
                                validInputCount++;
                            }
                        }
                    }

                    // Strict guard: skip recipes without real item/fluid inputs (prevents 0-EMC particle recipes)
                    if (validInputCount <= 0) {
                        continue;
                    }

                    List<Object> outputs = new ArrayList<>();
                    boolean hasItemOutput = false;
                    boolean hasFluidOutput = false;

                    if (itemOutputs != null) {
                        for (Object prod : itemOutputs) {
                            if (isEmptyIngredient(prod) || isLowChanceIngredient(prod)) {
                                continue;
                            }
                            Object stackObj = invokeNoArg(prod, "getStack");
                            if (stackObj instanceof ItemStack) {
                                ItemStack stack = (ItemStack) stackObj;
                                if (!stack.isEmpty()) {
                                    outputs.add(stack.copy());
                                    hasItemOutput = true;
                                }
                            }
                        }
                    }

                    if (fluidOutputs != null) {
                        for (Object prod : fluidOutputs) {
                            if (isEmptyIngredient(prod) || isLowChanceIngredient(prod)) {
                                continue;
                            }
                            Object stackObj = invokeNoArg(prod, "getStack");
                            if (stackObj instanceof FluidStack) {
                                FluidStack fluid = (FluidStack) stackObj;
                                if (fluid.amount > 0) {
                                    outputs.add(fluid.copy());
                                    hasFluidOutput = true;
                                }
                            }
                        }
                    }

                    if (outputs.isEmpty()) {
                        continue;
                    }

                    // Skip mixed item+fluid multi-outputs (incommensurable units)
                    if (hasItemOutput && hasFluidOutput) {
                        continue;
                    }

                    addConversion(outputs, ingredients.getMap());
                } catch (Throwable t) {
                    PEIApi.LOGGER.warn("Skipping QMD '{}' recipe due to error: {}", name, t.toString());
                }
            }
        }
    }
}
