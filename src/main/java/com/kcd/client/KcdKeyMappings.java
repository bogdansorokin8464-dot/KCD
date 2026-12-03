package com.kcd.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/**
 * Key bindings of the mod.
 */
public final class KcdKeyMappings {
    public static final String CATEGORY = "key.categories.kcd";

    /** Opens the player statistics screen, like the Player tab of the original game. */
    public static final KeyMapping OPEN_STATS = new KeyMapping(
            "key.kcd.stats", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, CATEGORY);

    private KcdKeyMappings() {}
}
