package com.zimovka.devtest;

import com.mojang.blaze3d.platform.Window;
import com.momosoftworks.coldsweat.api.util.Temperature;
import com.zimovka.client.ClientHealth;
import com.zimovka.client.hud.ThoughtOverlay;
import com.zimovka.client.screen.JournalScreen;
import com.zimovka.clothing.BodyPart;
import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.ClothingLayer;
import com.zimovka.clothing.ClothingMenu;
import com.zimovka.clothing.Garment;
import com.zimovka.clothing.Wardrobe;
import com.zimovka.disassembly.DisassemblyMenu;
import com.zimovka.health.Disease;
import com.zimovka.health.HealthCapability;
import com.zimovka.health.Medicine;
import com.zimovka.health.PlayerHealth;
import com.zimovka.registry.ModItems;
import com.zimovka.voice.Thought;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.DyeableLeatherItem;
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
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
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
        step(10, "hover", () -> pointAt(mc, left(mc) - 63, top(mc) + 100));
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
            // Vanilla effects in both rows, above which the mod's own marks have to make room.
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 12));
            player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 20 * 12));
        });
        think(Thought.ILL_INFECTION, 0);
        shot("05_fever_and_wound");
        think(Thought.OVERHEATED, 0);
        shot("06_thought_heat");
        inventory(mc, "07_inventory_fever");

        step(10, "open journal", () -> mc.setScreen(new JournalScreen()));
        shot("08_journal_status");
        step(5, "open guide", () -> click((mc.screen.width - JournalScreen.WIDTH) / 2 + 176 + 36,
                (mc.screen.height - JournalScreen.HEIGHT) / 2 + 4 + 9));
        step(10, "guide flu", () -> click((mc.screen.width - JournalScreen.WIDTH) / 2 + 9 + 11,
                (mc.screen.height - JournalScreen.HEIGHT) / 2 + 25 + 25 * Disease.FLU.ordinal() + 11));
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

        disassembly(mc);
        clothing(mc);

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

    /** The disassembly tab, reached and left with real clicks on the tabs above the inventory. */
    private void disassembly(Minecraft mc) {
        server(10, "parts for disassembly", player -> {
            player.getInventory().setItem(21, new ItemStack(Items.IRON_PICKAXE));
            player.getInventory().setItem(22, new ItemStack(Items.PISTON, 2));
        });
        step(15, "open inventory", () -> mc.setScreen(new InventoryScreen(mc.player)));
        step(10, "point at the disassembly tab", () -> pointAtTab(mc, "tab.zimovka.disassembly"));
        shot("14_inventory_tab");
        step(30, "click the tab", () -> press(mc));
        server(20, "fill the disassembly", player -> {
            LOG.info("zimovka tour disassembly menu: {}", player.containerMenu.getClass().getSimpleName());
            if (player.containerMenu instanceof DisassemblyMenu menu) {
                menu.getSlot(DisassemblyMenu.TOOL).set(player.getInventory().removeItemNoUpdate(21));
                menu.getSlot(DisassemblyMenu.INPUT).set(player.getInventory().removeItemNoUpdate(22));
            }
        });
        step(10, "point away", () -> pointAt(mc, 2, 2));
        shot("15_disassembly");
        // Over the first of the parts to come.
        step(10, "hover a part", () -> pointAt(mc, left(mc) + 124, top(mc) + 26));
        shot("15b_disassembly_tooltip");
        step(5, "point at the button", () -> pointAt(mc, left(mc) + 75, top(mc) + 65));
        step(80, "start", () -> press(mc));
        shot("16_disassembling");
        step(170, "wait for the parts", () -> pointAt(mc, 2, 2));
        shot("17_disassembled");
        step(10, "point at the inventory tab", () -> pointAtTab(mc, "tab.zimovka.inventory"));
        step(20, "click back", () -> press(mc));
        step(10, "point away", () -> pointAt(mc, 2, 2));
        shot("18_back_in_inventory");
        step(10, "close", () -> mc.player.closeContainer());
    }

    /** The clothing tab, then the clothes on the character: seen from outside and from the eyes. */
    private void clothing(Minecraft mc) {
        Garment[] dressed = {Garment.STRIPED_SHIRT, Garment.LONG_JOHNS, Garment.WOOL_SOCKS, Garment.SWEATER,
                Garment.PADDED_TROUSERS, Garment.FELT_BOOTS, Garment.USHANKA};
        server(10, "dress", player -> {
            // The ushanka waits in the inventory, to be put on with a shift-click.
            wear(player, Garment.STRIPED_SHIRT, Garment.LONG_JOHNS, Garment.WOOL_SOCKS, Garment.SWEATER,
                    Garment.PADDED_TROUSERS, Garment.FELT_BOOTS);
            player.getInventory().setItem(30, new ItemStack(ModItems.of(Garment.USHANKA)));
        });
        step(15, "open inventory", () -> mc.setScreen(new InventoryScreen(mc.player)));
        step(10, "point at the clothing tab", () -> pointAtTab(mc, "tab.zimovka.clothing"));
        step(30, "click the tab", () -> press(mc));
        step(30, "shift-click the ushanka", () -> {
            LOG.info("zimovka tour clothing menu: {}", mc.player.containerMenu.getClass().getSimpleName());
            if (mc.player.containerMenu instanceof ClothingMenu menu) {
                // Inventory slot 30 comes after the garments, the armor and the slots before it.
                mc.gameMode.handleInventoryMouseClick(menu.containerId, ClothingMenu.ARMOR + 4 + 30 - 9, 0,
                        ClickType.QUICK_MOVE, mc.player);
            }
        });
        step(10, "point away", () -> pointAt(mc, 2, 2));
        shot("19_clothing");
        step(10, "hover the share of cold held back", () -> pointAt(mc, left(mc) + 142, top(mc) + 68));
        shot("19b_clothing_tooltip");
        step(10, "close", () -> mc.player.closeContainer());

        server(10, "take off the armor", player -> {
            armor(player, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
            wear(player, dressed);
        });
        step(20, "show the clothes", () -> mc.setScreen(new Showcase()));
        shot("20_dressed");
        server(20, "underwear only", player -> wear(player, Garment.BALACLAVA, Garment.STRIPED_SHIRT,
                Garment.LONG_JOHNS, Garment.WOOL_SOCKS));
        shot("21_underwear");
        server(20, "armor as clothes", player -> {
            wear(player, Garment.STRIPED_SHIRT, Garment.LONG_JOHNS, Garment.WOOL_SOCKS);
            Wardrobe wardrobe = ClothingCapability.of(player);
            wardrobe.set(ClothingLayer.CLOTHING, BodyPart.HEAD, dyed(Items.LEATHER_HELMET, 0x3B5B92));
            wardrobe.set(ClothingLayer.CLOTHING, BodyPart.CHEST, dyed(Items.LEATHER_CHESTPLATE, 0x8B2A1E));
            wardrobe.set(ClothingLayer.CLOTHING, BodyPart.LEGS, coldSweat("goat_fur_leggings"));
            wardrobe.set(ClothingLayer.CLOTHING, BodyPart.FEET, coldSweat("goat_fur_boots"));
        });
        shot("21b_armor_as_clothes");
        server(20, "furs under iron", player -> {
            ClothingCapability.of(player).set(ClothingLayer.CLOTHING, BodyPart.CHEST,
                    coldSweat("goat_fur_chestplate"));
            armor(player, ItemStack.EMPTY, new ItemStack(Items.IRON_CHESTPLATE), ItemStack.EMPTY,
                    new ItemStack(Items.IRON_BOOTS));
        });
        shot("21c_furs_under_iron");
        step(10, "close", () -> mc.setScreen(null));
        step(15, "open inventory", () -> mc.setScreen(new InventoryScreen(mc.player)));
        step(10, "point at the clothing tab", () -> pointAtTab(mc, "tab.zimovka.clothing"));
        step(30, "click the tab", () -> press(mc));
        step(10, "point away", () -> pointAt(mc, 2, 2));
        shot("21d_clothing_any");
        step(10, "close", () -> mc.player.closeContainer());
        step(20, "show the clothes again", () -> mc.setScreen(new Showcase()));
        server(20, "armor over the clothes", player -> {
            wear(player, dressed);
            armor(player, new ItemStack(Items.IRON_HELMET), new ItemStack(Items.LEATHER_CHESTPLATE),
                    new ItemStack(Items.CHAINMAIL_LEGGINGS), new ItemStack(Items.LEATHER_BOOTS));
        });
        shot("22_armor_over_clothes");
        server(10, "take off the armor again", player -> {
            armor(player, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
            player.getInventory().setItem(7, ItemStack.EMPTY);
        });
        step(30, "see the sleeve", () -> {
            mc.setScreen(null);
            mc.player.getInventory().selected = 7;
        });
        shot("23_sleeve");
        server(20, "a leather sleeve", player -> ClothingCapability.of(player)
                .set(ClothingLayer.CLOTHING, EquipmentSlot.CHEST, dyed(Items.LEATHER_CHESTPLATE, 0x8B2A1E)));
        shot("23b_leather_sleeve");
        server(10, "the sweater again", player -> wear(player, dressed));
        step(20, "look from the front", () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            mc.options.fov().set(50);
            mc.options.hideGui = true;
        });
        shot("24_third_person");
        step(5, "look through the eyes", () -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.fov().set(70);
            mc.options.hideGui = false;
        });
    }

    /** The character large, from the front and from the back, to look at the clothes. */
    private static final class Showcase extends Screen {
        Showcase() {
            super(Component.empty());
        }

        /** A paused game would not tell the client about the changes of clothes. */
        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, width, height, 0xFF5F6872);
            figure(graphics, width / 2 - 62, height / 2 + 95, 180);
            figure(graphics, width / 2 + 62, height / 2 + 95, 0);
        }

        /** The player standing still and turned to the given yaw; 180 faces the viewer. */
        private void figure(GuiGraphics graphics, int x, int y, float yaw) {
            LocalPlayer player = minecraft.player;
            float body = player.yBodyRot;
            float turn = player.getYRot();
            float pitch = player.getXRot();
            float head = player.yHeadRot;
            float headBefore = player.yHeadRotO;
            player.yBodyRot = yaw;
            player.setYRot(yaw);
            player.setXRot(0);
            player.yHeadRot = yaw;
            player.yHeadRotO = yaw;
            InventoryScreen.renderEntityInInventory(graphics, x, y, 100, new Quaternionf().rotateZ((float) Math.PI),
                    null, player);
            player.yBodyRot = body;
            player.setYRot(turn);
            player.setXRot(pitch);
            player.yHeadRot = head;
            player.yHeadRotO = headBefore;
        }
    }

    private static void wear(ServerPlayer player, Garment... garments) {
        Wardrobe wardrobe = ClothingCapability.of(player);
        for (ClothingLayer layer : ClothingLayer.values()) {
            for (int row = 0; row < 4; row++) {
                wardrobe.set(layer, Wardrobe.part(row), ItemStack.EMPTY);
            }
        }
        for (Garment garment : garments) {
            wardrobe.set(garment.layer(), garment.part(), new ItemStack(ModItems.of(garment)));
        }
    }

    private static void armor(ServerPlayer player, ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet) {
        player.setItemSlot(EquipmentSlot.HEAD, head);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, feet);
    }

    private static ItemStack dyed(Item item, int color) {
        ItemStack stack = new ItemStack(item);
        ((DyeableLeatherItem) item).setColor(stack, color);
        return stack;
    }

    private static ItemStack coldSweat(String name) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("cold_sweat", name)));
    }

    private static double left(Minecraft mc) {
        return (mc.getWindow().getGuiScaledWidth() - 176) / 2;
    }

    private static double top(Minecraft mc) {
        return (mc.getWindow().getGuiScaledHeight() - 166) / 2;
    }

    /** Points into a tab; they stand in a row from the left edge of the inventory, above it. */
    private static void pointAtTab(Minecraft mc, String tab) {
        String[] names = {"inventory", "clothing", "disassembly"};
        for (int i = 0; i < names.length; i++) {
            if (tab.endsWith("." + names[i])) {
                pointAt(mc, left(mc) + 27 * i + 13, top(mc) - 14);
                return;
            }
        }
        throw new IllegalArgumentException(tab);
    }

    /** A click as the mouse reports it, so that Forge's screen events see it too. */
    private static void press(Minecraft mc) {
        try {
            Method onPress = MouseHandler.class.getDeclaredMethod("onPress", long.class, int.class, int.class,
                    int.class);
            onPress.setAccessible(true);
            long window = mc.getWindow().getWindow();
            onPress.invoke(mc.mouseHandler, window, GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS, 0);
            onPress.invoke(mc.mouseHandler, window, GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE, 0);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void click(double x, double y) {
        Minecraft.getInstance().screen.mouseClicked(x, y, 0);
    }
}
