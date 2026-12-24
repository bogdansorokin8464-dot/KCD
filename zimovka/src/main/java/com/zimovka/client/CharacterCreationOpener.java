package com.zimovka.client;

import com.zimovka.client.screen.CharacterCreationScreen;
import net.minecraft.client.Minecraft;

/** Client-only endpoint invoked through DistExecutor by the common network packet. */
public final class CharacterCreationOpener {
    private CharacterCreationOpener() { }
    public static void open() {
        Minecraft.getInstance().setScreen(new CharacterCreationScreen());
    }
}
