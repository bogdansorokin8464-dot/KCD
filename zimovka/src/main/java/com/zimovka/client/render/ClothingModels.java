package com.zimovka.client.render;

import com.zimovka.ZimovkaMod;
import com.zimovka.clothing.Garment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import java.util.EnumMap;
import java.util.Map;

/**
 * The shapes worn under the armor: humanoid models a little larger than the skin and its second
 * layer, each slot of the wardrobe a bit larger than what it covers and all of them smaller than the
 * armor. A slot is named by its usual garment, whatever is worn in it.
 */
final class ClothingModels {
    private static final Map<Garment, ResourceLocation> TEXTURES = new EnumMap<>(Garment.class);

    private ClothingModels() {
    }

    static ResourceLocation texture(Garment garment) {
        return TEXTURES.computeIfAbsent(garment,
                key -> new ResourceLocation(ZimovkaMod.MOD_ID, "textures/models/clothing/" + key.id() + ".png"));
    }

    /** How far out from the body, in pixels of the model. */
    private static float thickness(Garment slot) {
        return switch (slot) {
            // Under the leggings of armor, which stand 0.4 out from the legs.
            case LONG_JOHNS -> 0.27F;
            case WOOL_SOCKS -> 0.3F;
            case PADDED_TROUSERS -> 0.34F;
            case FELT_BOOTS -> 0.38F;
            case STRIPED_SHIRT -> 0.31F;
            case SWEATER -> 0.42F;
            // Above the second layer of the skin, under a helmet.
            case BALACLAVA -> 0.55F;
            case USHANKA -> 0.7F;
        };
    }

    /** For the textures of this mod's garments, with their own narrower sleeves on slim arms. */
    static <T extends LivingEntity> HumanoidModel<T> garment(Garment slot, boolean slim) {
        CubeDeformation deformation = new CubeDeformation(thickness(slot));
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        PartDefinition root = mesh.getRoot();
        if (slim) {
            // Not the sleeve of the wide arm: the end of a narrower box would take pixels of the
            // shoulder from it and close over the hand. The slim sleeve lies where the hat would.
            root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(32, 0)
                    .addBox(-2, -2, -2, 3, 12, 4, deformation), PartPose.offset(-5, 2.5F, 0));
            root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 0).mirror()
                    .addBox(-1, -2, -2, 3, 12, 4, deformation), PartPose.offset(5, 2.5F, 0));
        }
        return bake(mesh);
    }

    /** For textures of armor, laid out as the vanilla ones: wide arms, and a hat close to the head. */
    static <T extends LivingEntity> HumanoidModel<T> armor(Garment slot) {
        CubeDeformation deformation = new CubeDeformation(thickness(slot));
        MeshDefinition mesh = HumanoidModel.createMesh(deformation, 0);
        mesh.getRoot().addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-4, -8, -4, 8, 8, 8, deformation.extend(0.1F)), PartPose.ZERO);
        return bake(mesh);
    }

    private static <T extends LivingEntity> HumanoidModel<T> bake(MeshDefinition mesh) {
        return new HumanoidModel<>(LayerDefinition.create(mesh, 64, 32).bakeRoot(), RenderType::armorCutoutNoCull);
    }

    /** Shows the parts of the model that something worn there covers. */
    static void show(HumanoidModel<?> model, EquipmentSlot part) {
        model.setAllVisible(false);
        switch (part) {
            case HEAD -> model.head.visible = true;
            case CHEST -> {
                model.body.visible = true;
                model.rightArm.visible = true;
                model.leftArm.visible = true;
            }
            case LEGS -> {
                model.body.visible = true;
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
            default -> {
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
        }
    }
}
