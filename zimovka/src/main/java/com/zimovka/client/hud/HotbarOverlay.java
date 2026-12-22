package com.zimovka.client.hud;

import com.zimovka.config.ZimovkaClientConfig;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** The hotbar as a row of dark tiles; items behave as in vanilla. */
public final class HotbarOverlay implements IGuiOverlay {
    public static final HotbarOverlay INSTANCE = new HotbarOverlay();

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
        // The textures reach past their boxes with soft edges.
        Hud.image(graphics, Hud.HOTBAR, center - 97, height - 28, 194, 34);
        if (!offhand.isEmpty()) {
            int x = offArm == HumanoidArm.LEFT ? center - 120 : center + 98;
            Hud.image(graphics, Hud.OFFHAND, x - 6, height - 28, 34, 34);
        }
        Hud.image(graphics, Hud.SELECTION, center - 96 + player.getInventory().selected * 20, height - 27, 32, 32);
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
                int x = offArm == HumanoidArm.RIGHT ? center - 91 - 14 : center + 91 + 14;
                int y = height - 11;
                Hud.disc(graphics, x, y, 16, 0xA8101113);
                Hud.arc(graphics, Hud.RING, x, y, 16, strength, Hud.WHITE);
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
