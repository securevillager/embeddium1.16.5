package me.jellysquid.mods.sodium.client.compatibility.environment.probe;

import com.sun.jna.Native;
import com.sun.jna.Structure;
import com.sun.jna.WString;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;
import me.jellysquid.mods.sodium.client.compatibility.environment.OSInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import oshi.util.ExecutingCommand;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import static me.jellysquid.mods.sodium.client.SodiumClientMod.MODNAME;

public class GraphicsAdapterProbe {
    private static final Logger LOGGER = LogManager.getLogger(MODNAME + "-GraphicsAdapterProbe");

    private static List<GraphicsAdapterInfo> ADAPTERS;

    public static void findAdapters() {
        LOGGER.info("Searching for graphics cards...");

        // We rely on separate detection logic for Linux because Oshi fails to find GPUs without
        // display outputs, and we can also retrieve the driver version for NVIDIA GPUs this way.
        var results = OSInfo.getOS() == OSInfo.OS.LINUX
                ? findAdaptersLinux()
                : findAdaptersCrossPlatform();

        if (results.isEmpty()) {
            LOGGER.warn("No graphics cards were found. Either you have no hardware devices supporting 3D acceleration, or " +
                    "something has gone terribly wrong!");
        }

        ADAPTERS = results;
    }

    public static List<GraphicsAdapterInfo> findAdaptersCrossPlatform() {
        var results = new ArrayList<GraphicsAdapterInfo>();

        if (OSInfo.getOS() == OSInfo.OS.WINDOWS) {
            return findAdaptersWindows();
        }

        // The OSHI version bundled with Minecraft 1.16.5 does not expose GPU information.
        // Keep this method empty on other non-Linux platforms until a supported API is available.

        return results;
    }

    private static List<GraphicsAdapterInfo> findAdaptersWindows() {
        var results = new ArrayList<GraphicsAdapterInfo>();

        try {
            for (int deviceIndex = 0; ; deviceIndex++) {
                var displayDevice = new DisplayDevice();
                if (!WindowsUser32.INSTANCE.EnumDisplayDevices(null, deviceIndex, displayDevice, 0)) {
                    break;
                }

                displayDevice.read();
                if ((displayDevice.StateFlags & DISPLAY_DEVICE_MIRRORING_DRIVER) != 0) {
                    continue;
                }

                String name = Native.toString(displayDevice.DeviceString).trim();
                if (name.isEmpty() || name.equalsIgnoreCase("Microsoft Basic Render Driver")) {
                    continue;
                }

                // DeviceID is not populated for adapter enumeration (lpDevice == null).
                // Use the adapter name; Windows includes the vendor in the common display names.
                GraphicsAdapterVendor vendor = GraphicsAdapterVendor.identifyVendorFromString(name);
                var info = new GraphicsAdapterInfo(vendor, name, "unknown");
                if (!results.contains(info)) {
                    results.add(info);
                    LOGGER.info("Found graphics card: {}", info);
                }
            }
        } catch (LinkageError | RuntimeException e) {
            LOGGER.warn("Failed to enumerate graphics cards using the Windows display-device API", e);
        }

        return results;
    }

    private static List<GraphicsAdapterInfo> findAdaptersLinux() {
        var results = new ArrayList<GraphicsAdapterInfo>();

        try (var devices = Files.list(Path.of("/sys/bus/pci/devices/"))) {
            Iterable<Path> devicesIter = devices::iterator;

            for (var devicePath : devicesIter) {
                // 0x030000 = VGA compatible controller
                // 0x030200 = 3D controller (GPUs with no inputs attached, e.g. hybrid graphics laptops)
                var deviceClass = Files.readString(devicePath.resolve("class")).trim();
                if (!deviceClass.equals("0x030000") && !deviceClass.equals("0x030200")) {
                    continue;
                }

                var deviceVendor = Files.readString(devicePath.resolve("vendor")).trim();
                GraphicsAdapterVendor vendor = GraphicsAdapterVendor.identifyVendorFromString(deviceVendor);

                // The Linux kernel doesn't provide a way to get the device name, so we need to use lspci,
                // since it comes with a list of known device names mapped to device IDs.
                var deviceId = Files.readString(devicePath.resolve("device")).trim();
                var name = ExecutingCommand // See `man lspci` for more information
                        .runNative("lspci -vmm -d " + deviceVendor.substring(2) + ":" + deviceId.substring(2))
                        .stream()
                        .filter(line -> line.startsWith("Device:"))
                        .map(line -> line.substring("Device:".length()).trim())
                        .findFirst()
                        .orElse("unknown");

                // This works for the NVIDIA driver, not for i915/amdgpu/etc. though (for obvious reasons).
                var versionInfo = "unknown";
                try {
                    versionInfo = Files.readString(devicePath.resolve("driver/module/version")).trim();
                } catch (IOException ignored) {}

                var info = new GraphicsAdapterInfo(vendor, name, versionInfo);
                results.add(info);

                LOGGER.info("Found graphics card: {}", info);
            }
        } catch (IOException ignored) {}

        return results;
    }

    public static Collection<GraphicsAdapterInfo> getAdapters() {
        if (ADAPTERS == null) {
            throw new RuntimeException("Graphics adapters not probed yet");
        }

        return ADAPTERS;
    }

    private static final int DISPLAY_DEVICE_MIRRORING_DRIVER = 0x00000008;

    private interface WindowsUser32 extends StdCallLibrary {
        WindowsUser32 INSTANCE = Native.loadLibrary("user32", WindowsUser32.class, W32APIOptions.UNICODE_OPTIONS);

        boolean EnumDisplayDevices(WString device, int deviceIndex, DisplayDevice displayDevice, int flags);
    }

    // JNA reflects over these fields from its own package, so the structure class must be public.
    public static class DisplayDevice extends Structure {
        public int cb;
        public char[] DeviceName = new char[32];
        public char[] DeviceString = new char[128];
        public int StateFlags;
        public char[] DeviceID = new char[128];
        public char[] DeviceKey = new char[128];

        private DisplayDevice() {
            this.cb = this.size();
        }

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList("cb", "DeviceName", "DeviceString", "StateFlags", "DeviceID", "DeviceKey");
        }
    }
}
