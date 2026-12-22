package com.zimovka.client.hud;

import com.zimovka.config.ZimovkaClientConfig;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** The hotbar as a row of pockets sewn onto a leather strap; items behave as in vanilla. */
public final class HotbarOverlay implements IGuiOverlay {
    public static final HotbarOverlay INSTANCE = new HotbarOverlay();

    private static final ResourceLocation VANILLA_ICONS = new ResourceLocation("textures/gui/icons.png");

    private HotbarOverlay() {
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ZimovkaClientConfig.HOTBAR.get() || minecraft.options.hideGui || minecraft.gameMode == null
                || minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR
                || !(minecraft.getCameraEntity() instanceof Player player)) {
            return;
        }
        gui.setupOverlayRenderState(true, false);
        int center = width / 2;
        ItemStack offhand = player.getOffhandItem();
        HumanoidArm offArm = player.getMainArm().getOpposite();

        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, -90);
        Hud.image(graphics, Hud.HOTBAR, center - 91, height - 22, 182, 22);
        if (!offhand.isEmpty()) {
            if (offArm == HumanoidArm.LEFT) {
                Hud.image(graphics, Hud.OFFHAND_LEFT, center - 91 - 29, height - 23, 29, 23);
            } else {
                Hud.image(graphics, Hud.OFFHAND_RIGHT, center + 91, height - 23, 29, 23);
            }
        }
        Hud.image(graphics, Hud.SELECTION, center - 92 + player.getInventory().selected * 20, height - 23, 24, 23);
        graphics.pose().popPose();

        int seed = 1;
        for (int i = 0; i < 9; i++) {
            slot(graphics, center - 90 + i * 20 + 2, height - 19, partialTick, player, player.getInventory().items.get(i), seed++);
        }
        if (!offhand.isEmpty()) {
            int x = offArm == HumanoidArm.LEFT ? center - 91 - 26 : center + 91 + 10;
            slot(graphics, x, height - 19, partialTick, player, offhand, seed);
        }

        if (minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR && minecraft.player != null) {
            float strength = minecraft.player.getAttackStrengthScale(0);
            if (strength < 1) {
                int x = offArm == HumanoidArm.RIGHT ? center - 91 - 22 : center + 91 + 6;
                int y = height - 20;
                int filled = (int) (strength * 19);
                graphics.blit(VANILLA_ICONS, x, y, 0, 94, 18, 18);
                graphics.blit(VANILLA_ICONS, x, y + 18 - filled, 18, 112 - filled, 18, filled);
            }
        }
    }

    private static void slot(GuiGraphics graphics, int x, int y, float partialTick, Player player, ItemStack stack, int seed) {
        if (stack.isEmpty()) {
            return;
        }
        float pop = stack.getPopTime() - partialTick;
        if (pop > 0) {
            float squash = 1 + pop / 5;
            graphics.pose().pushPose();
            graphics.pose().translate(x + 8, y + 12, 0);
            graphics.pose().scale(1 / squash, (squash + 1) / 2, 1);
            graphics.pose().translate(-(x + 8), -(y + 12), 0);
        }
        graphics.renderItem(player, stack, x, y, seed);
        if (pop > 0) {
            graphics.pose().popPose();
        }
        graphics.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
    }
}
