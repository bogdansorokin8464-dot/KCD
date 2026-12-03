package com.kcd.attachment;

import com.kcd.KcdMod;
import com.kcd.rpg.KcdPlayerData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Data attachments owned by the mod.
 */
public final class KcdAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, KcdMod.MODID);

    /**
     * Per-player RPG data: stats, skills, vitals and perk points.
     *
     * <p>It is persisted with the player, kept on death and synced only to the owning client, so
     * other players never receive it.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<KcdPlayerData>> PLAYER_DATA =
            ATTACHMENT_TYPES.register("player_data", () -> AttachmentType.builder(KcdPlayerData::new)
                    .serialize(new IAttachmentSerializer<CompoundTag, KcdPlayerData>() {
                        @Override
                        public KcdPlayerData read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
                            return KcdPlayerData.load(tag);
                        }

                        @Override
                        public CompoundTag write(KcdPlayerData data, HolderLookup.Provider provider) {
                            return data.save();
                        }
                    })
                    .copyOnDeath()
                    .sync((holder, to) -> holder == to, KcdPlayerData.STREAM_CODEC)
                    .build());

    private KcdAttachments() {}
}
