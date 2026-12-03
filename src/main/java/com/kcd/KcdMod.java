package com.kcd;

import com.kcd.attachment.KcdAttachments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/**
 * Entry point of the mod.
 *
 * <p>All gameplay logic lives on the logical server (see {@code com.kcd.event}); the client only
 * renders the HUD and screens from the data that the server syncs to the owning player. This keeps
 * single-player and multiplayer behaviour identical.
 */
@Mod(KcdMod.MODID)
public final class KcdMod {
    public static final String MODID = "kcd";

    public KcdMod(IEventBus modEventBus, ModContainer modContainer) {
        KcdAttachments.ATTACHMENT_TYPES.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.SERVER, KcdConfig.SPEC);
    }
}
