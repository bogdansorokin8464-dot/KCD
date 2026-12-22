package com.zimovka.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraftforge.client.ForgeHooksClient;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/** A piece of armor drawn the way the vanilla armor layer draws it: its colors, trim and glint. */
final class ArmorPieces {
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    private ArmorPieces() {
    }

    /** Draws every pass of the armor with the given model or part of a model. */
    static void draw(Entity wearer, ItemStack stack, ArmorItem armor, EquipmentSlot part, PoseStack pose,
                     MultiBufferSource buffers, int light, Model model) {
        render(wearer, stack, armor, part, buffers, (buffer, color) -> model.renderToBuffer(pose, buffer, light,
                OverlayTexture.NO_OVERLAY, color[0], color[1], color[2], 1));
    }

    static void draw(Entity wearer, ItemStack stack, ArmorItem armor, EquipmentSlot part, PoseStack pose,
                     MultiBufferSource buffers, int light, ModelPart piece) {
        render(wearer, stack, armor, part, buffers, (buffer, color) -> piece.render(pose, buffer, light,
                OverlayTexture.NO_OVERLAY, color[0], color[1], color[2], 1));
    }

    private static void render(Entity wearer, ItemStack stack, ArmorItem armor, EquipmentSlot part,
                               MultiBufferSource buffers, BiConsumer<VertexConsumer, float[]> draw) {
        float[] white = {1, 1, 1};
        if (armor instanceof DyeableLeatherItem dyeable) {
            int color = dyeable.getColor(stack);
            float[] dye = {(color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F};
            draw.accept(buffer(buffers, texture(wearer, stack, armor, part, null)), dye);
            draw.accept(buffer(buffers, texture(wearer, stack, armor, part, "overlay")), white);
        } else {
            draw.accept(buffer(buffers, texture(wearer, stack, armor, part, null)), white);
        }
        ArmorTrim.getTrim(wearer.level().registryAccess(), stack).ifPresent(trim -> {
            TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getAtlas(Sheets.ARMOR_TRIMS_SHEET)
                    .getSprite(part == EquipmentSlot.LEGS ? trim.innerTexture(armor.getMaterial())
                            : trim.outerTexture(armor.getMaterial()));
            draw.accept(sprite.wrap(buffers.getBuffer(Sheets.armorTrimsSheet())), white);
        });
        if (stack.hasFoil()) {
            draw.accept(buffers.getBuffer(RenderType.armorEntityGlint()), white);
        }
    }

    private static VertexConsumer buffer(MultiBufferSource buffers, ResourceLocation texture) {
        return buffers.getBuffer(RenderType.armorCutoutNoCull(texture));
    }

    /** As the vanilla armor layer finds it, with the hook for other mods. */
    private static ResourceLocation texture(Entity wearer, ItemStack stack, ArmorItem armor, EquipmentSlot part,
                                            @Nullable String type) {
        String name = armor.getMaterial().getName();
        String domain = "minecraft";
        int colon = name.indexOf(':');
        if (colon >= 0) {
            domain = name.substring(0, colon);
            name = name.substring(colon + 1);
        }
        String path = domain + ":textures/models/armor/" + name + "_layer_" + (part == EquipmentSlot.LEGS ? 2 : 1)
                + (type == null ? "" : "_" + type) + ".png";
        return TEXTURES.computeIfAbsent(ForgeHooksClient.getArmorTexture(wearer, stack, path, part, type),
                ResourceLocation::new);
    }
}
