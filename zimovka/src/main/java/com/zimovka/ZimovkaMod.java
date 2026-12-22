package com.zimovka;

import com.momosoftworks.coldsweat.api.util.Temperature;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.fml.common.Mod;

@Mod(ZimovkaMod.MOD_ID)
public class ZimovkaMod {
    public static final String MOD_ID = "zimovka";

    public static double probe(LivingEntity entity) {
        return Temperature.get(entity, Temperature.Trait.BODY);
    }
}
