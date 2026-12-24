package com.zimovka.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zimovka.clothing.BodyPart;
import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.Garment;
import com.zimovka.clothing.Wardrobe;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.item.ClothingItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;

import java.util.EnumMap;
import java.util.Map;

/**
 * What a player wears under the armor. All of it is drawn, each slot outside the ones it covers, so
 * only the outermost shows; armor lies outside them all.
 */
class ClothingRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final Map<Garment, HumanoidModel<AbstractClientPlayer>> garments = new EnumMap<>(Garment.class);
    private final Map<Garment, HumanoidModel<AbstractClientPlayer>> armors = new EnumMap<>(Garment.class);

    ClothingRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, boolean slim) {
        super(parent);
        // Garments are baked by the thing worn; armor shapes are per wardrobe cell.
        for (Garment garment : Garment.values()) {
            garments.put(garment, ClothingModels.garment(garment, slim));
        }
        for (Garment slot : Garment.SLOTS) {
            armors.put(slot, ClothingModels.armor(slot));
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float headYaw,
                       float headPitch) {
        Wardrobe wardrobe = ClothingCapability.of(player);
        if (wardrobe == null || player.isSpectator()) {
            return;
        }
        for (Garment slot : Garment.SLOTS) {
            ItemStack stack = wardrobe.get(slot.layer(), slot.part());
            if (stack.getItem() instanceof ClothingItem clothing) {
                HumanoidModel<AbstractClientPlayer> model = pose(garments.get(clothing.garment()), slot.part());
                model.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(
                        ClothingModels.texture(clothing.garment()))), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            } else if (stack.getItem() instanceof ArmorItem armor) {
                armor(pose, buffers, light, player, stack, armor, slot);
            }
        }
    }

    private void armor(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, ItemStack stack,
                       ArmorItem armor, Garment slot) {
        EquipmentSlot part = slot.part().slot();
        if (part == null) {
            return;
        }
        HumanoidModel<AbstractClientPlayer> base = pose(armors.get(slot), slot.part());
        base.hat.visible = part == EquipmentSlot.HEAD;
        // Other mods may shape their armor; the hook copies the pose onto their models.
        Model model = ColdSweatBridge.hidesArmorModel(stack) ? base
                : ForgeHooksClient.getArmorModel(player, stack, part, base);
        // Such shapes would show through the armor over them.
        if (model != base && !player.getItemBySlot(part).isEmpty()) {
            return;
        }
        ArmorPieces.draw(player, stack, armor, part, pose, buffers, light, model);
    }

    private HumanoidModel<AbstractClientPlayer> pose(HumanoidModel<AbstractClientPlayer> model, BodyPart part) {
        getParentModel().copyPropertiesTo(model);
        ClothingModels.show(model, part);
        return model;
    }
}
