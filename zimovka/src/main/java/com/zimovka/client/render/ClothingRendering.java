package com.zimovka.client.render;

import com.zimovka.ZimovkaMod;
import com.zimovka.clothing.BodyPart;
import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.Garment;
import com.zimovka.clothing.Wardrobe;
import com.zimovka.item.ClothingItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Puts the clothes onto the players' models, and the sleeve onto the arm of the first person view. */
@Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClothingRendering {
    private static final Map<String, HumanoidModel<AbstractClientPlayer>> SLEEVES = new HashMap<>();

    private ClothingRendering() {
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new ClothingRenderLayer(renderer, skin.equals("slim")));
            }
        }
        SLEEVES.clear();
    }

    /** The arm seen from the eyes: the sleeves of what covers the chest, over the skin that follows. */
    @Mod.EventBusSubscriber(modid = ZimovkaMod.MOD_ID, value = Dist.CLIENT)
    public static final class Arm {
        private Arm() {
        }

        @SubscribeEvent
        public static void render(RenderArmEvent event) {
            AbstractClientPlayer player = event.getPlayer();
            Wardrobe wardrobe = ClothingCapability.of(player);
            if (wardrobe == null) {
                return;
            }
            for (Garment slot : Garment.SLOTS) {
                ItemStack stack = wardrobe.get(slot.layer(), slot.part());
                // The sleeves of what covers the chest, and the gloves over the hands.
                if ((slot.part() == BodyPart.CHEST || slot.part() == BodyPart.HANDS) && !stack.isEmpty()) {
                    sleeve(event, player, slot, stack);
                }
            }
        }
    }

    private static void sleeve(RenderArmEvent event, AbstractClientPlayer player, Garment slot, ItemStack stack) {
        boolean garment = stack.getItem() instanceof ClothingItem;
        if (!garment && !(stack.getItem() instanceof ArmorItem)) {
            return;
        }
        PlayerRenderer renderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        boolean slim = player.getModelName().equals("slim");
        String worn = stack.getItem() instanceof ClothingItem clothing ? clothing.garment().id() : slot.id();
        HumanoidModel<AbstractClientPlayer> model = SLEEVES.computeIfAbsent(worn + slim + garment,
                key -> garment ? ClothingModels.<AbstractClientPlayer>garment(
                                ((ClothingItem) stack.getItem()).garment(), slim)
                        : ClothingModels.<AbstractClientPlayer>armor(slot));
        // Pose the skin's arm as the game is about to, and lay the sleeve on it.
        PlayerModel<AbstractClientPlayer> skin = renderer.getModel();
        skin.attackTime = 0;
        skin.crouching = false;
        skin.swimAmount = 0;
        skin.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        skin.rightArmPose = HumanoidModel.ArmPose.EMPTY;
        skin.setupAnim(player, 0, 0, 0, 0, 0);
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        ModelPart sleeve = right ? model.rightArm : model.leftArm;
        sleeve.copyFrom(right ? skin.rightArm : skin.leftArm);
        sleeve.xRot = 0;
        sleeve.visible = true;
        if (stack.getItem() instanceof ClothingItem clothing) {
            sleeve.render(event.getPoseStack(), event.getMultiBufferSource()
                            .getBuffer(RenderType.armorCutoutNoCull(ClothingModels.texture(clothing.garment()))),
                    event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        } else {
            ArmorPieces.draw(player, stack, (ArmorItem) stack.getItem(), EquipmentSlot.CHEST, event.getPoseStack(),
                    event.getMultiBufferSource(), event.getPackedLight(), sleeve);
        }
    }
}
