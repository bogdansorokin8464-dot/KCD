package com.zimovka.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.Garment;
import com.zimovka.clothing.Wardrobe;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

import java.util.EnumMap;
import java.util.Map;

/**
 * Underwear and clothing on a player. All that is worn is drawn, and each garment lies outside the
 * ones it covers, so only the outermost layer shows; armor lies outside them all.
 */
class ClothingRenderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final Map<Garment, HumanoidModel<AbstractClientPlayer>> models = new EnumMap<>(Garment.class);

    ClothingRenderLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, boolean slim) {
        super(parent);
        for (Garment garment : Garment.values()) {
            models.put(garment, ClothingModels.bake(garment, slim));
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
        for (Garment garment : Garment.values()) {
            if (wardrobe.get(garment.layer(), garment.part()).isEmpty()) {
                continue;
            }
            HumanoidModel<AbstractClientPlayer> model = models.get(garment);
            getParentModel().copyPropertiesTo(model);
            ClothingModels.show(model, garment.part());
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(ClothingModels.texture(garment))),
                    light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        }
    }
}
