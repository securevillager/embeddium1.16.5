package me.jellysquid.mods.sodium.mixin;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Source-level consistency checks that do not need Minecraft on the classpath.
 *
 * <p>They guard against the regression where {@link SodiumMixinPlugin} only scanned some of the mixin packages
 * (leaving dozens of mixins silently unapplied), and against mixin packages that have no {@link MixinConfig} rule.
 */
class MixinPackageConsistencyTest {
    private static final Path MIXIN_ROOT = Paths.get("src/main/java/me/jellysquid/mods/sodium/mixin");

    private static String read(String file) throws IOException {
        return new String(Files.readAllBytes(MIXIN_ROOT.resolve(file)), StandardCharsets.UTF_8);
    }

    /** Dotted sub-packages (relative to the mixin root) that directly contain at least one .java file. */
    private static Set<String> mixinPackages() throws IOException {
        Set<String> packages = new HashSet<>();
        try (Stream<Path> stream = Files.walk(MIXIN_ROOT)) {
            for (Path p : stream.filter(x -> x.toString().endsWith(".java")).collect(Collectors.toList())) {
                Path parent = MIXIN_ROOT.relativize(p).getParent();
                if (parent != null) {
                    packages.add(parent.toString().replace('/', '.').replace('\\', '.'));
                }
            }
        }
        return packages;
    }

    @Test
    void pluginScansEveryTopLevelMixinPackage() throws IOException {
        Matcher array = Pattern.compile("new String\\[\\]\\s*\\{([^}]*)}").matcher(read("SodiumMixinPlugin.java"));
        assertTrue(array.find(), "Could not find the scanned package list in SodiumMixinPlugin");

        Set<String> scanned = new HashSet<>();
        Matcher name = Pattern.compile("\"(\\w+)\"").matcher(array.group(1));
        while (name.find()) {
            scanned.add(name.group(1));
        }

        List<String> unscanned = new ArrayList<>();
        for (String pkg : mixinPackages()) {
            String top = pkg.split("\\.")[0];
            if (!scanned.contains(top) && !unscanned.contains(pkg)) {
                unscanned.add(pkg);
            }
        }

        assertEquals(new ArrayList<String>(), unscanned,
                "These mixin packages exist but are never scanned by SodiumMixinPlugin, so they would never be applied");
    }

    @Test
    void everyMixinPackageHasAConfigRule() throws IOException {
        Set<String> rules = new HashSet<>();
        Matcher rule = Pattern.compile("addMixinRule\\(\"([^\"]+)\"").matcher(read("MixinConfig.java"));
        while (rule.find()) {
            rules.add(rule.group(1));
        }

        List<String> missing = new ArrayList<>();
        for (String pkg : mixinPackages()) {
            if (pkg.startsWith("modcompat")) {
                continue; // modcompat rules are generated at runtime from the loaded mod list
            }
            String[] parts = pkg.split("\\.");
            boolean covered = false;
            for (int i = parts.length; i >= 1 && !covered; i--) {
                covered = rules.contains(String.join(".", java.util.Arrays.copyOf(parts, i)));
            }
            if (!covered) {
                missing.add(pkg);
            }
        }

        assertEquals(new ArrayList<String>(), missing,
                "These mixin packages have no MixinConfig rule (and no parent rule), so they would be disabled");
    }
}
