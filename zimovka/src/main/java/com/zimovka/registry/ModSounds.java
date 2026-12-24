package com.zimovka.registry;

import com.zimovka.ZimovkaMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ZimovkaMod.MOD_ID);

    public static final RegistryObject<SoundEvent> COUGH = SOUNDS.register("cough",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ZimovkaMod.MOD_ID, "cough")));

    private ModSounds() {
    }
}
