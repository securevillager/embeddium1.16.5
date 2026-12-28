package org.embeddedt.embeddium.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.embeddedt.embeddium.api.EmbeddiumConstants;
import org.embeddedt.embeddium.gui.EmbeddiumVideoOptionsScreen;
import me.jellysquid.mods.sodium.client.SodiumClientMod;

/**
 * Replaces the vanilla video settings screen with Embeddium's screen.
 *
 * <p>This used to be done by injecting into a lambda of {@code OptionsScreen} using its SRG name, which
 * silently failed whenever the lambda name did not match. Using Forge's {@link GuiOpenEvent} does not depend on
 * any obfuscated or compiler-generated names.
 */
@Mod.EventBusSubscriber(modid = EmbeddiumConstants.MODID, value = Dist.CLIENT)
public class VideoSettingsScreenReplacer {
    @SubscribeEvent
    public static void onGuiOpen(GuiOpenEvent event) {
        if (!(event.getGui() instanceof VideoSettingsScreen)) {
            return;
        }

        Screen current = Minecraft.getInstance().screen;

        // Embeddium's own screen has a button that deliberately opens the vanilla screen; let that through.
        if (current instanceof EmbeddiumVideoOptionsScreen) {
            return;
        }

        try {
            // The screen that is open right now (normally the options menu) becomes the parent screen.
            event.setGui(new EmbeddiumVideoOptionsScreen(current));
        } catch (Throwable t) {
            SodiumClientMod.logger().error("Failed to open the Embeddium video settings screen, falling back to vanilla", t);
        }
    }
}
