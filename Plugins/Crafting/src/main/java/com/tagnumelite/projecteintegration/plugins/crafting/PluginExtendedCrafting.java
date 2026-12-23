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
package com.tagnumelite.projecteintegration.plugins.crafting;

import com.blakebr0.extendedcrafting.crafting.CombinationRecipe;
import com.blakebr0.extendedcrafting.crafting.CombinationRecipeManager;
import com.blakebr0.extendedcrafting.crafting.CompressorRecipe;
import com.blakebr0.extendedcrafting.crafting.CompressorRecipeManager;
import com.blakebr0.extendedcrafting.crafting.endercrafter.EnderCrafterRecipeManager;
import com.blakebr0.extendedcrafting.crafting.table.TableRecipeManager;
import com.tagnumelite.projecteintegration.api.PEIApi;
import com.tagnumelite.projecteintegration.api.mappers.PEIMapper;
import com.tagnumelite.projecteintegration.api.plugin.APEIPlugin;
import com.tagnumelite.projecteintegration.api.plugin.PEIPlugin;
import moze_intel.projecte.emc.IngredientMap;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

@PEIPlugin("extendedcrafting")
public class PluginExtendedCrafting extends APEIPlugin {
    private static Collection<?> getRecipesReflectively(Object manager) {
        if (manager == null) {
            return Collections.emptyList();
        }
        try {
            Method method = manager.getClass().getMethod("getRecipes");
            Object result = method.invoke(manager);
            if (result instanceof Collection) {
                return (Collection<?>) result;
            }
        } catch (Throwable t) {
            PEIApi.LOGGER.warn("Failed to read recipes reflectively from {}: {}", manager.getClass().getName(), t.toString());
        }
        return Collections.emptyList();
    }

    private static Object invokeNoArgReflectively(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName);
            return method.invoke(target);
        } catch (Throwable t) {
            PEIApi.LOGGER.warn("Failed to invoke {}() on {}: {}", methodName, target.getClass().getName(), t.toString());
            return null;
        }
    }

    @Override
    public void setup() {
        addMapper(new ECCompressorMapper());
        addMapper(new ECCombinationMapper());
        addMapper(new ECTableMapper());
        addMapper(new ECEnderTableMapper());
    }

    private static class ECCompressorMapper extends PEIMapper {
        public ECCompressorMapper() {
            super("Compressor");
        }

        @Override
        public void setup() {
            for (Object obj : getRecipesReflectively(CompressorRecipeManager.getInstance())) {
                if (!(obj instanceof CompressorRecipe)) {
                    continue;
                }
                CompressorRecipe recipe = (CompressorRecipe) obj;
                IngredientMap<Object> ingredients = new IngredientMap<>();
                Object input = invokeNoArgReflectively(recipe, "getInput");
                if (input == null) {
                    continue;
                }
                if (input instanceof List) {
                    ingredients.addIngredient(PEIApi.getList((List<?>) input), recipe.getInputCount());
                } else {
                    ingredients.addIngredient(input, recipe.getInputCount());
                }

                if (recipe.consumeCatalyst()) {
                    Object catalyst = invokeNoArgReflectively(recipe, "getCatalyst");
                    if (catalyst instanceof ItemStack) {
                        ItemStack stack = (ItemStack) catalyst;
                        if (!stack.isEmpty()) {
                            ingredients.addIngredient(stack, stack.getCount());
                        }
                    } else if (catalyst != null) {
                        ingredients.addIngredient(catalyst, 1);
                    }
                }

                addConversion(recipe.getOutput(), ingredients.getMap());
            }
        }
    }

    private static class ECCombinationMapper extends PEIMapper {
        public ECCombinationMapper() {
            super("Combination");
        }

        @Override
        public void setup() {
            for (Object obj : getRecipesReflectively(CombinationRecipeManager.getInstance())) {
                if (!(obj instanceof CombinationRecipe)) {
                    continue;
                }
                CombinationRecipe recipe = (CombinationRecipe) obj;
                addRecipe(recipe.getOutput(), recipe.getInput(), recipe.getPedestalItems().toArray());
            }
        }
    }

    private static class ECTableMapper extends PEIMapper {
        public ECTableMapper() {
            super("Table");
        }

        @Override
        public void setup() {
            for (Object recipe : getRecipesReflectively(TableRecipeManager.getInstance())) {
                if (recipe instanceof IRecipe) {
                    addRecipe((IRecipe) recipe);
                }
            }
        }
    }

    private static class ECEnderTableMapper extends PEIMapper {
        public ECEnderTableMapper() {
            super("Ender Table");
        }

        @Override
        public void setup() {
            for (Object recipe : getRecipesReflectively(EnderCrafterRecipeManager.getInstance())) {
                if (recipe instanceof IRecipe) {
                    addRecipe((IRecipe) recipe);
                }
            }
        }
    }
}
