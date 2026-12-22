package com.zimovka.devtest;

import com.mojang.blaze3d.platform.Window;
import com.momosoftworks.coldsweat.api.util.Temperature;
import com.zimovka.client.ClientHealth;
import com.zimovka.client.hud.ThoughtOverlay;
import com.zimovka.client.screen.JournalScreen;
import com.zimovka.health.Disease;
import com.zimovka.health.HealthCapability;
import com.zimovka.health.Medicine;
import com.zimovka.health.PlayerHealth;
import com.zimovka.registry.ModItems;
import com.zimovka.voice.Thought;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

/** Drives a fresh flat world through the states worth looking at. */
public final class ScreenshotTour {
    private static final Logger LOG = LoggerFactory.getLogger("zimovka-tour");
    private static final String WORLD = "zimovka_tour";

    private record Step(int delay, String name, Runnable action) {
    }

    private final Deque<Step> steps = new ArrayDeque<>();
    private boolean worldRequested;
    private boolean planned;
    private int settle;
    private int wait;

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null) {
            return;
        }
        if (!worldRequested) {
            if (mc.screen != null) {
                worldRequested = true;
                createWorld(mc);
            }
            return;
        }
        if (!planned) {
            if (mc.player == null || mc.level == null || mc.screen != null || mc.getSingleplayerServer() == null) {
                return;
            }
            if (++settle < 100) {
                return;
            }
            planned = true;
            plan(mc);
            wait = 0;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        Step step = steps.poll();
        if (step == null) {
            LOG.info("zimovka tour finished");
            mc.stop();
            return;
        }
        try {
            step.action.run();
            LOG.info("zimovka tour step '{}' body={} around={} health={}", step.name, ClientHealth.bodyTemp(),
                    ClientHealth.surroundings(), ClientHealth.health().save());
        } catch (Exception exception) {
            LOG.error("zimovka tour step '{}' failed", step.name, exception);
        }
        wait = step.delay;
    }

    private static void createWorld(Minecraft mc) {
        LOG.info("zimovka tour creating the world from screen {}", mc.screen.getClass().getSimpleName());
        mc.options.pauseOnLostFocus = false;
        LevelSettings settings = new LevelSettings(WORLD, GameType.SURVIVAL, false, Difficulty.NORMAL, true,
                new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261222L, false, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT)
                        .value().createWorldDimensions());
    }

    private void step(int wait, String name, Runnable action) {
        steps.add(new Step(wait, name, action));
    }

    private void shot(String name) {
        step(10, "shot " + name, () -> {
            Minecraft mc = Minecraft.getInstance();
            Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                    message -> LOG.info("zimovka tour {}", message.getString()));
        });
    }

    private void server(int wait, String name, Consumer<ServerPlayer> action) {
        step(wait, name, () -> {
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            server.execute(() -> action.accept(server.getPlayerList().getPlayers().get(0)));
        });
    }

    private void command(String command) {
        server(5, "command " + command, player -> {
            MinecraftServer server = player.server;
            server.getCommands().performPrefixedCommand(
                    player.createCommandSourceStack().withPermission(4).withSuppressedOutput(), command);
        });
    }

    private void think(Thought thought, int line) {
        step(35, "think " + thought, () -> ThoughtOverlay.show(thought, line));
    }

    private void inventory(Minecraft mc, String name) {
        step(15, "open inventory", () -> mc.setScreen(new InventoryScreen(mc.player)));
        // A new screen centres the pointer, which would hover whatever lies there.
        step(10, "point away", () -> pointAt(mc, 2, 2));
        shot(name);
        step(10, "close", () -> mc.setScreen(null));
    }

    /** Puts the pointer at a point of the GUI. GLFW ignores a window without focus, as under Xvfb. */
    private static void pointAt(Minecraft mc, double x, double y) {
        Window window = mc.getWindow();
        try {
            Field xpos = MouseHandler.class.getDeclaredField("xpos");
            Field ypos = MouseHandler.class.getDeclaredField("ypos");
            xpos.setAccessible(true);
            ypos.setAccessible(true);
            xpos.setDouble(mc.mouseHandler, x * window.getScreenWidth() / window.getGuiScaledWidth());
            ypos.setDouble(mc.mouseHandler, y * window.getScreenHeight() / window.getGuiScaledHeight());
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void plan(Minecraft mc) {
        command("gamerule doDaylightCycle false");
        command("gamerule doWeatherCycle false");
        command("gamerule doMobSpawning false");
        command("gamerule commandModificationBlockLimit 2000000");
        command("time set noon");
        server(40, "equip", player -> {
            MobEffect grace = ForgeRegistries.MOB_EFFECTS.getValue(new ResourceLocation("cold_sweat", "grace"));
            if (grace != null) {
                player.removeEffect(grace);
            }
            player.getInventory().clearContent();
            Item[] hotbar = {Items.IRON_SWORD, ModItems.of(Medicine.HERBAL_TEA), ModItems.of(Medicine.BANDAGE),
                    ModItems.of(Medicine.ANTISEPTIC), ModItems.of(Medicine.FEVER_PILLS), ModItems.of(Medicine.ANTIBIOTICS),
                    ModItems.of(Medicine.ACTIVATED_CHARCOAL), ModItems.of(Medicine.FROSTBITE_SALVE),
                    ForgeRegistries.ITEMS.getValue(new ResourceLocation("cold_sweat", "thermometer"))};
            for (int i = 0; i < hotbar.length; i++) {
                player.getInventory().setItem(i, new ItemStack(hotbar[i], i == 0 || i == 8 ? 1 : 3 + i));
            }
            player.getInventory().setItem(20, new ItemStack(Items.BREAD, 12));
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TORCH, 24));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.CHAINMAIL_LEGGINGS));
            player.giveExperienceLevels(7);
            player.setYRot(0);
            player.setXRot(12);
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0, 12);
        });
        server(20, "wound", player -> {
            player.setHealth(15);
            player.getFoodData().setFoodLevel(15);
            player.getFoodData().setSaturation(4);
        });
        shot("01_healthy");
        inventory(mc, "02_inventory_healthy");

        command("fill ~-24 ~ ~-24 ~24 ~ ~40 minecraft:snow[layers=1]");
        command("fillbiome ~-48 ~-4 ~-48 ~48 ~20 ~60 minecraft:snowy_plains");
        command("setblock ~2 ~ ~5 minecraft:spruce_log");
        command("setblock ~2 ~1 ~5 minecraft:spruce_leaves[persistent=true]");
        command("setblock ~-3 ~ ~6 minecraft:campfire[lit=true]");
        server(40, "freeze", player -> {
            Temperature.set(player, Temperature.Trait.CORE, -85);
            PlayerHealth health = HealthCapability.of(player);
            health.setSeverity(Disease.COLD, 50);
            health.setSeverity(Disease.FROSTBITE, 72);
            health.setChill(65);
            health.setFrost(80);
            health.setWetness(0.6F);
            health.setImmunity(35);
        });
        think(Thought.FREEZING, 0);
        shot("03_freezing");
        inventory(mc, "04_inventory_freezing");
        step(15, "open inventory", () -> mc.setScreen(new InventoryScreen(mc.player)));
        // Over the first ailment of the panel beside the inventory.
        step(10, "hover", () -> pointAt(mc, (mc.getWindow().getGuiScaledWidth() - 176) / 2.0 - 80,
                (mc.getWindow().getGuiScaledHeight() - 166) / 2.0 + 127));
        shot("04b_inventory_tooltip");
        step(10, "close", () -> mc.setScreen(null));

        server(40, "fever", player -> {
            Temperature.set(player, Temperature.Trait.CORE, 40);
            PlayerHealth health = HealthCapability.of(player);
            health.cureAll();
            health.setWetness(0);
            health.setSeverity(Disease.FLU, 80);
            health.setSeverity(Disease.POISONING, 45);
            health.setSeverity(Disease.INFECTION, 20);
            health.setImmunity(70);
            player.setHealth(5);
        });
        think(Thought.ILL_INFECTION, 0);
        shot("05_fever_and_wound");
        think(Thought.OVERHEATED, 0);
        shot("06_thought_heat");
        inventory(mc, "07_inventory_fever");

        step(10, "open journal", () -> mc.setScreen(new JournalScreen()));
        shot("08_journal_status");
        step(5, "open guide", () -> click((mc.screen.width - JournalScreen.WIDTH) / 2 + 186 + 30,
                (mc.screen.height - JournalScreen.HEIGHT) / 2 + 10 + 7));
        step(10, "guide flu", () -> click((mc.screen.width - JournalScreen.WIDTH) / 2 + 12 + 11,
                (mc.screen.height - JournalScreen.HEIGHT) / 2 + 36 + 25 * Disease.FLU.ordinal() + 11));
        shot("09_journal_guide");
        step(10, "close", () -> mc.setScreen(null));

        server(20, "heal before tea", player -> {
            Temperature.set(player, Temperature.Trait.CORE, -45);
            PlayerHealth health = HealthCapability.of(player);
            health.cureAll();
            health.setSeverity(Disease.COLD, 40);
            player.setHealth(18);
        });
        step(5, "select tea", () -> mc.player.getInventory().selected = 1);
        step(14, "start drinking", () -> mc.options.keyUse.setDown(true));
        shot("10_drinking_tea");
        step(40, "finish drinking", () -> {
        });
        step(30, "stop drinking", () -> mc.options.keyUse.setDown(false));
        think(Thought.WARMED, 0);
        shot("11_after_tea");

        step(20, "gui scale 2", () -> {
            mc.options.guiScale().set(2);
            mc.resizeDisplay();
        });
        think(Thought.HURT, 3);
        shot("12_gui_scale_2");
        step(5, "open recipe book", () -> mc.player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, true));
        inventory(mc, "13_inventory_recipe_book");
        step(20, "done", () -> mc.player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, false));
    }

    private static void click(double x, double y) {
        Minecraft.getInstance().screen.mouseClicked(x, y, 0);
    }
}
