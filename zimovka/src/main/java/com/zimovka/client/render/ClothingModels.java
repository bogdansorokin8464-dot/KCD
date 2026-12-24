package com.zimovka.client.render;

import com.zimovka.ZimovkaMod;
import com.zimovka.clothing.BodyPart;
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
            // Thickness of every garment; the eight usual garments of the cells set the scale,
            // the rest vary a little around their cell.
            case BALACLAVA -> 0.55F;
            case STRIPED_SHIRT -> 0.31F;
            case LONG_JOHNS -> 0.27F;
            case WOOL_SOCKS -> 0.30F;
            case USHANKA -> 0.70F;
            case SWEATER -> 0.42F;
            case PADDED_TROUSERS -> 0.34F;
            case FELT_BOOTS -> 0.38F;
            case SUN_GLASS -> 0.02F;
            case FILTER_MASK -> 0.05F;
            case WATERPROOF_CLOAK -> 0.05F;
            case KNIT_CAP -> 0.58F;
            case FLANNEL_SHIRT -> 0.33F;
            case FUR_HOOD -> 0.66F;
            case WINTER_COAT -> 0.46F;
            case SNOW_PANTS -> 0.36F;
            case WINTER_BOOTS -> 0.40F;
            case NIGHTCAP -> 0.53F;
            case FISHERMAN_BEANIE -> 0.60F;
            case TRAIN_CONDUCTOR_CAP -> 0.58F;
            case COSSACK_HAT -> 0.56F;
            case SAILOR_CAP -> 0.54F;
            case BAKLAVA_LIGHT -> 0.61F;
            case FUR_TRAPPER_HAT -> 0.59F;
            case WOOL_HELMET_LINER -> 0.57F;
            case SKI_MASK_KNIT -> 0.55F;
            case PILOT_CAP -> 0.53F;
            case FLAT_CAP_WARM -> 0.60F;
            case BANDANA_WINTER -> 0.58F;
            case THERMAL_UNDERSHIRT -> 0.29F;
            case HENLEY_SHIRT -> 0.36F;
            case WOOL_VEST -> 0.34F;
            case BATHROBE -> 0.32F;
            case TOWEL_ROBE -> 0.30F;
            case FLANNEL_VEST -> 0.37F;
            case QUILTED_VEST_LINER -> 0.35F;
            case COTTON_TURTLENECK -> 0.33F;
            case SUMMER_UNDERSHIRT -> 0.31F;
            case FISHNET_THERMAL -> 0.29F;
            case LONG_SLEEVE_TEE -> 0.36F;
            case WOOL_CARDIGAN_LIGHT -> 0.34F;
            case THERMAL_LEGGINGS -> 0.25F;
            case FLEECE_PANTS_LINER -> 0.32F;
            case SILK_LONG_JOHNS -> 0.30F;
            case WOOL_TIGHTS -> 0.28F;
            case BICYCLE_SHORTS_THERMAL -> 0.26F;
            case LONG_EVENING_PANTS -> 0.33F;
            case FISHERMAN_WADERS_LINER -> 0.31F;
            case KNITTED_LEGGINGS -> 0.29F;
            case WINTER_PAJAMA_PANTS -> 0.27F;
            case SHEPHERD_WRAP_LEGS -> 0.25F;
            case OVERSIZED_SWEATPANTS -> 0.32F;
            case HUNTING_THERMAL_PANTS -> 0.30F;
            case WOOL_SOCKS_LONG -> 0.28F;
            case SILK_SOCKS -> 0.35F;
            case THICK_SOCKS_LINER -> 0.33F;
            case SHEEP_WOOL_STOCKINGS -> 0.31F;
            case KNITTED_SOCKS_PINK -> 0.29F;
            case FELT_INSOLES_SOCKS -> 0.36F;
            case TERRY_SOCKS -> 0.34F;
            case TIGHT_SOCKS -> 0.32F;
            case WARM_SLIPPERS -> 0.30F;
            case THERMAL_BOOT_COVERS -> 0.28F;
            case CANADIAN_HAT -> 0.68F;
            case DEER_FUR_HAT -> 0.75F;
            case MOUNTAINEER_HELMET_LINER -> 0.73F;
            case SIBERIAN_FUR_HAT -> 0.71F;
            case LEATHER_FLIGHT_HELMET -> 0.69F;
            case ARCTIC_SHAPKA -> 0.76F;
            case WOLF_FUR_USHANKA -> 0.74F;
            case DUCK_HUNTER_CAP -> 0.72F;
            case WINTER_SPORTS_HELMET -> 0.70F;
            case HARE_FUR_EARFLAPS -> 0.68F;
            case GOAT_WOOL_HAT -> 0.75F;
            case SHEEP_FUR_BALACLAVA -> 0.73F;
            case PARKA -> 0.40F;
            case DOWN_JACKET -> 0.47F;
            case LEATHER_COAT -> 0.45F;
            case SHEEPSKIN_COAT -> 0.43F;
            case QUILTED_JACKET -> 0.41F;
            case FUR_COAT -> 0.48F;
            case WOOL_GREATCOAT -> 0.46F;
            case MOUNTAIN_JACKET -> 0.44F;
            case FISHERMAN_JACKET -> 0.42F;
            case HUNTING_JACKET -> 0.40F;
            case SWEDISH_PARKA -> 0.47F;
            case ARCTIC_SHELL_JACKET -> 0.45F;
            case FUR_TROUSERS -> 0.32F;
            case LEATHER_TROUSERS -> 0.39F;
            case WINTER_JEANS_LINED -> 0.37F;
            case MOUNTAIN_PANTS -> 0.35F;
            case FISHERMAN_WADERS -> 0.33F;
            case SKI_PANTS -> 0.40F;
            case SAILOR_TROUSERS_WARM -> 0.38F;
            case HUNTER_LEATHER_PANTS -> 0.36F;
            case SHEPHERD_FELT_PANTS -> 0.34F;
            case ARCTIC_BIB_OVERALLS -> 0.32F;
            case ARCTIC_BOOTS -> 0.36F;
            case DEER_LEATHER_BOOTS -> 0.43F;
            case RUBBER_WINTER_BOOTS -> 0.41F;
            case MOUNTAIN_BOOTS -> 0.39F;
            case FISHERMAN_BOOTS -> 0.37F;
            case SKI_BOOTS -> 0.44F;
            case FUR_BOOTS -> 0.42F;
            case HUNTING_BOOTS_WARM -> 0.40F;
            case SHEEPSKIN_BOOTS -> 0.38F;
            case WINTER_SNEAKERS -> 0.36F;
            case KNITTED_MITTENS -> 0.30F;
            case WOOL_GLOVES -> 0.28F;
            case FLEECE_GLOVES -> 0.29F;
            case THERMAL_GLOVES -> 0.31F;
            case SILK_GLOVES -> 0.24F;
            case COTTON_GLOVES -> 0.25F;
            case LEATHER_GLOVES -> 0.33F;
            case WINTER_GLOVES -> 0.34F;
            case SKI_GLOVES -> 0.32F;
            case FUR_MITTENS -> 0.38F;
            case SHEPHERD_MITTENS -> 0.37F;
            case HUNTER_GLOVES -> 0.36F;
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
    static void show(HumanoidModel<?> model, BodyPart part) {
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
            case HANDS -> {
                // Only the hands are painted on the arm texture; the rest stays see-through.
                model.rightArm.visible = true;
                model.leftArm.visible = true;
            }
            case FEET -> {
                model.rightLeg.visible = true;
                model.leftLeg.visible = true;
            }
        }
    }
}
