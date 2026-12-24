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
import net.minecraft.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@PEIPlugin("extrautils2")
public class PluginExtraUtils2 extends APEIPlugin {
    private static final String[] CANDIDATE_REGISTRY_CLASSES = new String[]{
        "com.rwtema.extrautils2.api.resonator.ResonatorRecipes",
        "com.rwtema.extrautils2.tile.TileResonator",
        "com.rwtema.extrautils2.tiles.TileResonator",
        "com.rwtema.extrautils2.crafting.ResonatorRecipe"
    };

    private static final String[] CANDIDATE_RECIPE_FIELDS = new String[]{
        "resonatorRecipes",
        "RECIPES",
        "recipes",
        "recipeList"
    };

    private static final String[] CANDIDATE_RECIPE_METHODS = new String[]{
        "getRecipes",
        "getRecipeList",
        "getResonatorRecipes"
    };

    private static final String[] CANDIDATE_OUTPUT_METHODS = new String[]{"getOutput", "getResult", "output"};
    private static final String[] CANDIDATE_OUTPUT_FIELDS = new String[]{"output", "result"};
    private static final String[] CANDIDATE_INPUT_SINGLE_METHODS = new String[]{"getInput", "input"};
    private static final String[] CANDIDATE_INPUT_LIST_METHODS = new String[]{"getInputs", "getInputStacks"};
    private static final String[] CANDIDATE_INPUT_FIELDS = new String[]{"input", "inputs"};

    @Override
    public void setup() {
        addMapper(new ResonatorMapper());
    }

    private static class ResonatorMapper extends PEIMapper {
        public ResonatorMapper() {
            super(
                "Resonator",
                "Enable mapper for Extra Utilities 2 Resonator recipes (single input ItemStack -> single output ItemStack).",
                false
            );
        }

        private static Collection<?> toCollection(Object raw) {
            if (raw instanceof Collection) {
                return (Collection<?>) raw;
            }
            if (raw instanceof Map) {
                return ((Map<?, ?>) raw).values();
            }
            return null;
        }

        private static Collection<?> findRecipeCollection() {
            for (String className : CANDIDATE_REGISTRY_CLASSES) {
                Class<?> clazz;
                try {
                    clazz = Class.forName(className);
                } catch (ClassNotFoundException ignored) {
                    continue;
                } catch (Throwable t) {
                    PEIApi.LOGGER.warn("Error loading XU2 Resonator candidate class '{}': {}", className, t.toString());
                    continue;
                }

                for (String fieldName : CANDIDATE_RECIPE_FIELDS) {
                    try {
                        Field field = findField(clazz, fieldName);
                        if (field == null || !Modifier.isStatic(field.getModifiers())) {
                            continue;
                        }
                        field.setAccessible(true);
                        Collection<?> recipes = toCollection(field.get(null));
                        if (recipes != null) {
                            PEIApi.LOGGER.info("Loaded XU2 Resonator recipes from {}.{} ({} entries).", className, fieldName, recipes.size());
                            return recipes;
                        }
                    } catch (Throwable t) {
                        PEIApi.LOGGER.warn("Failed reading XU2 Resonator field '{}.{}': {}", className, fieldName, t.toString());
                    }
                }

                for (String methodName : CANDIDATE_RECIPE_METHODS) {
                    try {
                        Method method = clazz.getMethod(methodName);
                        if (!Modifier.isStatic(method.getModifiers())) {
                            continue;
                        }
                        Collection<?> recipes = toCollection(method.invoke(null));
                        if (recipes != null) {
                            PEIApi.LOGGER.info("Loaded XU2 Resonator recipes from {}#{}() ({} entries).", className, methodName, recipes.size());
                            return recipes;
                        }
                    } catch (NoSuchMethodException ignored) {
                        // Try next candidate method
                    } catch (Throwable t) {
                        PEIApi.LOGGER.warn("Failed invoking XU2 Resonator method '{}#{}()': {}", className, methodName, t.toString());
                    }
                }
            }

            PEIApi.LOGGER.warn(
                "Could not locate Extra Utilities 2 Resonator recipe registry. Tried classes={}, fields={}, methods={}.",
                Arrays.toString(CANDIDATE_REGISTRY_CLASSES),
                Arrays.toString(CANDIDATE_RECIPE_FIELDS),
                Arrays.toString(CANDIDATE_RECIPE_METHODS)
            );
            return null;
        }

        private static Field findField(Class<?> clazz, String name) {
            try {
                return clazz.getField(name);
            } catch (NoSuchFieldException ignored) {
            }
            try {
                return clazz.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                return null;
            }
        }

        private static Object invokeNoArg(Object target, String[] methodNames) {
            for (String methodName : methodNames) {
                try {
                    Method method = target.getClass().getMethod(methodName);
                    return method.invoke(target);
                } catch (NoSuchMethodException ignored) {
                } catch (Throwable t) {
                    PEIApi.LOGGER.debug("Error invoking {}#{}(): {}", target.getClass().getName(), methodName, t.toString());
                }
            }
            return null;
        }

        private static Object readField(Object target, String[] fieldNames) {
            for (String fieldName : fieldNames) {
                Field field = findField(target.getClass(), fieldName);
                if (field == null) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    return field.get(target);
                } catch (Throwable t) {
                    PEIApi.LOGGER.debug("Error reading field {}.{}: {}", target.getClass().getName(), fieldName, t.toString());
                }
            }
            return null;
        }

        private static ItemStack extractOutput(Object recipe) {
            Object raw = invokeNoArg(recipe, CANDIDATE_OUTPUT_METHODS);
            if (raw == null) {
                raw = readField(recipe, CANDIDATE_OUTPUT_FIELDS);
            }
            if (raw instanceof ItemStack) {
                ItemStack stack = (ItemStack) raw;
                if (!stack.isEmpty() && stack.getCount() > 0) {
                    return stack.copy();
                }
            }
            return ItemStack.EMPTY;
        }

        private static List<ItemStack> extractInputs(Object recipe) {
            List<ItemStack> result = new ArrayList<>();
            Object raw = invokeNoArg(recipe, CANDIDATE_INPUT_SINGLE_METHODS);
            if (raw == null) {
                raw = invokeNoArg(recipe, CANDIDATE_INPUT_LIST_METHODS);
            }
            if (raw == null) {
                raw = readField(recipe, CANDIDATE_INPUT_FIELDS);
            }

            if (raw instanceof ItemStack) {
                ItemStack stack = (ItemStack) raw;
                if (!stack.isEmpty() && stack.getCount() > 0) {
                    result.add(stack.copy());
                }
            } else if (raw instanceof Collection) {
                for (Object entry : (Collection<?>) raw) {
                    if (entry instanceof ItemStack) {
                        ItemStack stack = (ItemStack) entry;
                        if (!stack.isEmpty() && stack.getCount() > 0) {
                            result.add(stack.copy());
                        }
                    }
                }
            }
            return result;
        }

        @Override
        public void setup() {
            Collection<?> recipes = findRecipeCollection();
            if (recipes == null || recipes.isEmpty()) {
                return;
            }

            int mapped = 0;
            for (Object recipe : recipes) {
                if (recipe == null) {
                    continue;
                }
                try {
                    ItemStack output = extractOutput(recipe);
                    if (output.isEmpty()) {
                        continue;
                    }

                    List<ItemStack> inputs = extractInputs(recipe);
                    if (inputs.isEmpty()) {
                        continue;
                    }

                    for (ItemStack input : inputs) {
                        addRecipe(output.copy(), input.copy());
                        mapped++;
                    }
                } catch (Throwable t) {
                    PEIApi.LOGGER.warn("Skipping XU2 Resonator recipe '{}' due to error: {}", recipe, t.toString());
                }
            }
            PEIApi.LOGGER.info("Mapped {} Extra Utilities 2 Resonator conversions.", mapped);
        }
    }
}
