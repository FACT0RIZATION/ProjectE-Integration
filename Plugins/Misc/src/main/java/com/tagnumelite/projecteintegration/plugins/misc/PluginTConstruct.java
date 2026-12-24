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
package com.tagnumelite.projecteintegration.plugins.misc;

import com.tagnumelite.projecteintegration.api.internal.lists.InputList;
import com.tagnumelite.projecteintegration.api.mappers.PEIMapper;
import com.tagnumelite.projecteintegration.api.plugin.APEIPlugin;
import com.tagnumelite.projecteintegration.api.plugin.PEIPlugin;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.smeltery.CastingRecipe;
import slimeknights.tconstruct.library.smeltery.ICastingRecipe;

import java.util.List;

@PEIPlugin("tconstruct")
public class PluginTConstruct extends APEIPlugin {
    @Override
    public void setup() {
        addMapper(new AlloyMapper());
        addMapper(new CastingMapper(CastingMapper.CastingType.BASIN));
        addMapper(new DryingMapper());
        addMapper(new MeltingMapper());
        addMapper(new CastingMapper(CastingMapper.CastingType.TABLE));
    }

    private static class AlloyMapper extends PEIMapper {
        public AlloyMapper() {
            super(
                "Alloy",
                "Tinkers Smelter Alloying recipe support. Disabled by default to prevent exponential EMC collapse in expert packs such as E2E-E.",
                true
            );
        }

        @Override
        public void setup() {
            TinkerRegistry.getAlloys().forEach(r -> addRecipe(r.getResult(), r.getFluids()));
        }
    }

    private static class CastingMapper extends PEIMapper {
        private final CastingType castingType;

        public CastingMapper(CastingType castingType) {
            super(
                castingType == CastingType.BASIN ? "Basin" : "Table",
                "Enable mapper for " + (castingType == CastingType.BASIN ? "Basin" : "Table") + "? Disabled by default to prevent exponential EMC collapse in expert packs such as E2E-E.",
                true
            );
            this.castingType = castingType;
        }

        @Override
        public void setup() {
            List<ICastingRecipe> recipes;
            switch (castingType) {
                case BASIN:
                    recipes = TinkerRegistry.getAllBasinCastingRecipes();
                    break;
                case TABLE:
                    recipes = TinkerRegistry.getAllTableCastingRecipes();
                    break;
                default:
                    throw new IllegalStateException("Unexpected value: " + castingType);
            }
            for (ICastingRecipe iRecipe : recipes) {
                if (iRecipe instanceof CastingRecipe) {
                    CastingRecipe recipe = (CastingRecipe) iRecipe;
                    if (recipe.getResult() == null || recipe.getResult().isEmpty() || recipe.getFluid() == null || recipe.getFluid().amount <= 0) {
                        continue;
                    }
                    if (recipe.consumesCast() && recipe.cast != null && recipe.cast.getInputs() != null && !recipe.cast.getInputs().isEmpty()) {
                        addRecipe(recipe.getResult(), recipe.getFluid(), new InputList<>(recipe.cast.getInputs()));
                    } else {
                        addRecipe(recipe.getResult(), recipe.getFluid());
                    }
                }
            }
        }

        public enum CastingType {
            BASIN,
            TABLE
        }
    }

    private static class DryingMapper extends PEIMapper {
        public DryingMapper() {
            super("Drying", "");
        }

        @Override
        public void setup() {
            TinkerRegistry.getAllDryingRecipes().forEach(r -> addRecipe(r.getResult(), new InputList<>(r.input.getInputs())));
        }
    }

    private static class MeltingMapper extends PEIMapper {
        public MeltingMapper() {
            super(
                "Melting",
                "Enable mapper for Melting? Disabled by default to prevent exponential EMC collapse in expert packs such as E2E-E.",
                true
            );
        }

        @Override
        public void setup() {
            TinkerRegistry.getAllMeltingRecipies().forEach(r -> {
                if (r == null || r.getResult() == null || r.getResult().amount <= 0 || r.input == null || r.input.getInputs() == null || r.input.getInputs().isEmpty()) {
                    return;
                }
                addRecipe(r.getResult(), new InputList<>(r.input.getInputs()));
            });
        }
    }
}
