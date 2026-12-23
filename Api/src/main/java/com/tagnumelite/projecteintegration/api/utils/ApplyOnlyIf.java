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
package com.tagnumelite.projecteintegration.api.utils;

import com.tagnumelite.projecteintegration.api.PEIApi;
import com.tagnumelite.projecteintegration.api.plugin.OnlyIf;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.versioning.InvalidVersionSpecificationException;
import net.minecraftforge.fml.common.versioning.VersionRange;

/**
 * The class that contains the logic for {@link OnlyIf}
 *
 * @see OnlyIf
 */
public final class ApplyOnlyIf {
    /**
     * Check if the {@link ModContainer} is to the specification of {@link OnlyIf}
     *
     * @param onlyIf       Used to compare against the mod
     * @param modContainer Mod container to compare against
     * @return A boolean that denotes whether modContainer is to specification of onlyIf
     */
    public static boolean apply(OnlyIf onlyIf, ModContainer modContainer) {
        if (onlyIf == null || modContainer == null) {
            return true;
        }

        String modVersion = modContainer.getVersion();
        if (modVersion == null) {
            return false;
        }

        String startsWith = onlyIf.versionStartsWith();
        if (startsWith != null && !startsWith.isEmpty()) {
            boolean invert = startsWith.startsWith("!");
            String prefix = invert ? startsWith.substring(1) : startsWith;
            boolean matches = modVersion.startsWith(prefix);
            if (invert == matches) {
                return false;
            }
        }

        String endsWith = onlyIf.versionEndsWith();
        if (endsWith != null && !endsWith.isEmpty()) {
            boolean invert = endsWith.startsWith("!");
            String suffix = invert ? endsWith.substring(1) : endsWith;
            boolean matches = modVersion.endsWith(suffix);
            if (invert == matches) {
                return false;
            }
        }

        String versionSpec = onlyIf.version();
        if (versionSpec != null && !versionSpec.isEmpty()) {
            String normalized = normalizeVersionSpec(versionSpec);
            try {
                VersionRange range = VersionRange.createFromVersionSpec(normalized);
                if (!range.containsVersion(modContainer.getProcessedVersion())) {
                    return false;
                }
            } catch (InvalidVersionSpecificationException e) {
                PEIApi.LOGGER.warn("Invalid @OnlyIf version range '{}' (normalized '{}') for mod '{}': {}",
                    versionSpec, normalized, modContainer.getModId(), e.getMessage());
                return false;
            }
        }

        return true;
    }

    private static String normalizeVersionSpec(String spec) {
        String trimmed = spec.trim();
        if ((trimmed.startsWith("[") || trimmed.startsWith("("))
            && !(trimmed.endsWith("]") || trimmed.endsWith(")"))) {
            if (!trimmed.contains(",")) {
                return trimmed + ",)";
            }
            return trimmed + ")";
        }
        return trimmed;
    }
}
