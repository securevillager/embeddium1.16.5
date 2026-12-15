package me.jellysquid.mods.sodium.client.compatibility.environment.probe;

import org.jetbrains.annotations.NotNull;

import java.util.Locale;

public enum GraphicsAdapterVendor {
    NVIDIA,
    AMD,
    INTEL,
    UNKNOWN;

    @NotNull
    static GraphicsAdapterVendor identifyVendorFromString(String vendor) {
        String normalized = vendor == null ? "" : vendor.toLowerCase(Locale.ROOT);

        if (normalized.contains("advanced micro devices") || normalized.contains("amd") ||
                normalized.contains("ati technologies") || normalized.contains("0x1002") || normalized.contains("ven_1002")) {
            return AMD;
        } else if (normalized.contains("nvidia") || normalized.contains("0x10de") || normalized.contains("ven_10de")) {
            return NVIDIA;
        } else if (normalized.contains("intel") || normalized.contains("0x8086") || normalized.contains("ven_8086")) {
            return INTEL;
        }

        return UNKNOWN;
    }
}
