package com.zimovka.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.momosoftworks.coldsweat.api.event.common.insulation.InsulationTickEvent;
import com.momosoftworks.coldsweat.common.capability.handler.EntityTempManager;
import com.momosoftworks.coldsweat.common.capability.handler.ItemInsulationManager;
import com.momosoftworks.coldsweat.common.capability.insulation.ItemInsulationCap;
import com.momosoftworks.coldsweat.common.event.ProcessEquipmentInsulation;
import com.mojang.authlib.GameProfile;
import com.zimovka.ZimovkaMod;
import com.zimovka.character.CharacterPerk;
import com.zimovka.clothing.ClothingCapability;
import com.zimovka.clothing.ClothingEvents;
import com.zimovka.clothing.ClothingLayer;
import com.zimovka.clothing.ClothingMenu;
import com.zimovka.clothing.Garment;
import com.zimovka.clothing.Wardrobe;
import com.zimovka.compat.ColdSweatBridge;
import com.zimovka.disassembly.Disassembly;
import com.zimovka.disassembly.DisassemblyMenu;
import com.zimovka.disassembly.ToolKind;
import com.zimovka.health.Disease;
import com.zimovka.health.Environment;
import com.zimovka.health.EnvironmentSensor;
import com.zimovka.health.HealthCapability;
import com.zimovka.health.HealthEvents;
import com.zimovka.health.HealthLogic;
import com.zimovka.health.Medicine;
import com.zimovka.health.PlayerHealth;
import com.zimovka.health.SymptomProfile;
import com.zimovka.health.Symptoms;
import com.zimovka.registry.ModItems;
import com.zimovka.registry.ModTags;
import com.zimovka.voice.Condition;
import com.zimovka.voice.Narrator;
import com.zimovka.voice.Thought;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

@GameTestHolder(ZimovkaGameTestMod.ID)
@PrefixGameTestTemplate(false)
public class ZimovkaGameTests {
    private static final String EMPTY = "empty";

    @GameTest(template = EMPTY)
    public void generatedStructuresAreRegistered(GameTestHelper helper) {
        var registryAccess = helper.getLevel().registryAccess();
        var structures = registryAccess.registryOrThrow(Registries.STRUCTURE);
        var structureSets = registryAccess.registryOrThrow(Registries.STRUCTURE_SET);
        var pools = registryAccess.registryOrThrow(Registries.TEMPLATE_POOL);
        helper.assertTrue(pools.containsKey(new ResourceLocation(ZimovkaMod.MOD_ID, "house/main")),
                "House template pool was not loaded");
        helper.assertTrue(pools.containsKey(new ResourceLocation(ZimovkaMod.MOD_ID, "farm/main")),
                "Farm template pool was not loaded");
        var templates = helper.getLevel().getServer().getStructureManager();
        for (String name : new String[]{"house/house_1", "house/house_2", "house/house_3",
                "farm/farm_1", "farm/farm_2", "farm/farm_3"}) {
            helper.assertTrue(templates.get(new ResourceLocation(ZimovkaMod.MOD_ID, name)).isPresent(),
                    "Structure template is missing: " + name);
        }
        helper.assertTrue(structureSets.containsKey(new ResourceLocation(ZimovkaMod.MOD_ID, "house")),
                "Zimovka house structure set was not loaded");
        helper.assertTrue(structures.containsKey(new ResourceLocation(ZimovkaMod.MOD_ID, "farm")),
                "Zimovka farm structure was not loaded; /locate cannot find it");
        ResourceLocation houseId = new ResourceLocation(ZimovkaMod.MOD_ID, "house");
        helper.assertTrue(structures.containsKey(houseId),
                "Zimovka house structure was not loaded; /locate cannot find it");
        var house = structures.get(houseId);
        var plains = registryAccess.registryOrThrow(Registries.BIOME).getHolderOrThrow(
                net.minecraft.resources.ResourceKey.create(Registries.BIOME, new ResourceLocation("minecraft", "plains")));
        helper.assertTrue(house.biomes().contains(plains), "House's biome selector excludes plains");
        var houseSet = structureSets.get(new ResourceLocation(ZimovkaMod.MOD_ID, "house"));
        helper.assertTrue(houseSet.structures().stream().anyMatch(entry -> entry.structure().value() == house),
                "House structure set does not select the registered house");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void survivalItemCatalogHas720Entries(GameTestHelper helper) {
        helper.assertTrue(com.zimovka.registry.SurvivalItems.entries().size() == 720,
                "Expected exactly 720 additional survival items");
        for (var kind : com.zimovka.registry.SurvivalItems.Kind.values()) {
            long count = com.zimovka.registry.SurvivalItems.entries().stream().filter(entry -> entry.kind() == kind).count();
            long expected = kind == com.zimovka.registry.SurvivalItems.Kind.WEAPON || kind == com.zimovka.registry.SurvivalItems.Kind.ARMOR ? 80 : 280;
            helper.assertTrue(count == expected, "Wrong item count in category " + kind + ": " + count);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void characterPerkCatalogIsBalanced(GameTestHelper helper) {
        helper.assertTrue(CharacterPerk.positives().size() == 20, "Expected exactly 20 positive character perks");
        helper.assertTrue(CharacterPerk.drawbacks().size() == 20, "Expected exactly 20 character drawbacks");
        helper.assertTrue(CharacterPerk.values().length == 40, "Unexpected character perk catalog size");
        helper.assertTrue(CharacterPerk.positives().get(0).points() == -1, "Positive perks must cost one point");
        helper.assertTrue(CharacterPerk.drawbacks().get(0).points() == 1, "Drawbacks must refund one point");
        helper.succeed();
    }

    private static ServerPlayer survivor(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "survivor"));
        player.setGameMode(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }

    private static PlayerHealth health(GameTestHelper helper, ServerPlayer player) {
        PlayerHealth health = HealthCapability.of(player);
        helper.assertTrue(health != null, "player has no health capability");
        return health;
    }

    private static void simulate(PlayerHealth health, Environment environment, int seconds) {
        RandomSource random = RandomSource.create(42);
        for (int i = 0; i < seconds; i++) {
            HealthLogic.tick(health, environment, HealthLogic.Rules.DEFAULT, random, HealthLogic.Listener.NONE);
        }
    }

    @GameTest(template = EMPTY)
    public static void playerHasHealthAndColdSweatTemperature(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        health(helper, player);
        helper.assertTrue(EntityTempManager.getTemperatureCap(player).isPresent(), "no Cold Sweat temperature on the player");
        for (String name : new String[]{"base_temperature", "cold_dampening", "heat_dampening"}) {
            ResourceLocation id = new ResourceLocation("cold_sweat", name);
            helper.assertTrue(ForgeRegistries.ATTRIBUTES.containsKey(id)
                    && player.getAttribute(ForgeRegistries.ATTRIBUTES.getValue(id)) != null, "missing attribute " + id);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void coldMakesPlayerIll(GameTestHelper helper) {
        PlayerHealth health = new PlayerHealth();
        health.setImmunity(0);
        simulate(health, Environment.comfortable().withBodyTemp(-60).withFood(10), 900);
        helper.assertTrue(health.has(Disease.COLD) || health.has(Disease.FLU), "no cold or flu after 15 minutes in the cold");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void bitterColdFreezesAndHeatOverheats(GameTestHelper helper) {
        PlayerHealth frozen = new PlayerHealth();
        simulate(frozen, Environment.comfortable().withBodyTemp(-100), 150);
        helper.assertTrue(frozen.has(Disease.FROSTBITE), "no frostbite at -100");
        PlayerHealth hot = new PlayerHealth();
        simulate(hot, Environment.comfortable().withBodyTemp(90), 200);
        helper.assertTrue(hot.has(Disease.HEATSTROKE), "no heatstroke at +90");
        PlayerHealth comfortable = new PlayerHealth();
        simulate(comfortable, Environment.comfortable(), 3600);
        helper.assertTrue(comfortable.cases().isEmpty() && comfortable.chill() == 0, "ill while comfortable");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void warmthAndFoodHealACold(GameTestHelper helper) {
        PlayerHealth health = new PlayerHealth();
        health.setSeverity(Disease.COLD, 40);
        for (int second = 0; second < 1200 && health.has(Disease.COLD); second++) {
            simulate(health, Environment.comfortable(), 1);
        }
        helper.assertTrue(!health.has(Disease.COLD), "a mild cold did not pass in a warm house");
        helper.assertTrue(health.resistanceSeconds(Disease.COLD) > 0, "no resistance after recovery");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void everyRemedyTreatsItsDisease(GameTestHelper helper) {
        Object[][] pairs = {
                {Disease.COLD, Medicine.HERBAL_TEA}, {Disease.FLU, Medicine.FEVER_PILLS},
                {Disease.PNEUMONIA, Medicine.ANTIBIOTICS}, {Disease.FROSTBITE, Medicine.FROSTBITE_SALVE},
                {Disease.HEATSTROKE, Medicine.FEVER_PILLS}, {Disease.POISONING, Medicine.ACTIVATED_CHARCOAL},
                {Disease.INFECTION, Medicine.ANTISEPTIC}, {Disease.INFECTION, Medicine.ANTIBIOTICS}};
        for (Object[] pair : pairs) {
            Disease disease = (Disease) pair[0];
            Medicine medicine = (Medicine) pair[1];
            PlayerHealth health = new PlayerHealth();
            health.setSeverity(disease, 60);
            helper.assertTrue(medicine.isUseful(health), medicine + " is not offered for " + disease);
            HealthLogic.takeMedicine(health, medicine, HealthLogic.Listener.NONE);
            simulate(health, Environment.comfortable(), medicine.duration());
            float left = health.has(disease) ? health.get(disease).severity() : 0;
            helper.assertTrue(left < 45, medicine + " left " + disease + " at " + left);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void bandageKeepsWoundsClean(GameTestHelper helper) {
        PlayerHealth health = new PlayerHealth();
        HealthLogic.takeMedicine(health, Medicine.BANDAGE, HealthLogic.Listener.NONE);
        helper.assertTrue(!HealthLogic.tryInfect(health, 10, RandomSource.create(1), HealthLogic.Listener.NONE),
                "infected through a bandage");
        PlayerHealth bare = new PlayerHealth();
        helper.assertTrue(HealthLogic.tryInfect(bare, 10, RandomSource.create(1), HealthLogic.Listener.NONE),
                "a certain infection did not happen");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void symptomsChangeThePlayer(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        PlayerHealth health = health(helper, player);
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        health.setSeverity(Disease.PNEUMONIA, 90);
        Symptoms.apply(player, SymptomProfile.of(health));
        helper.assertTrue(player.getMaxHealth() == 12, "max health " + player.getMaxHealth());
        helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed, "not slowed");
        helper.assertTrue(ColdSweatBridge.appliedFever(player) == 20, "fever " + ColdSweatBridge.appliedFever(player));
        health.cureAll();
        Symptoms.apply(player, SymptomProfile.of(health));
        helper.assertTrue(player.getMaxHealth() == 20 && ColdSweatBridge.appliedFever(player) == 0
                && player.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "symptoms stayed after the cure");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void serverSecondRunsOnAPlayer(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        PlayerHealth health = health(helper, player);
        health.setSeverity(Disease.FLU, 50);
        HealthEvents.second(player);
        helper.assertTrue(health.has(Disease.FLU) && health.get(Disease.FLU).trend() != 0, "flu did not progress");
        helper.assertTrue(ColdSweatBridge.appliedFever(player) == 20, "fever " + ColdSweatBridge.appliedFever(player));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void feverPillsBreakTheFever(GameTestHelper helper) {
        PlayerHealth health = new PlayerHealth();
        health.setSeverity(Disease.FLU, 90);
        helper.assertTrue(SymptomProfile.of(health).fever() == 30, "no fever with the flu");
        HealthLogic.takeMedicine(health, Medicine.FEVER_PILLS, HealthLogic.Listener.NONE);
        helper.assertTrue(SymptomProfile.of(health).fever() == 0, "pills did not break the fever");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void medicineItemIsUsedUp(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        PlayerHealth health = health(helper, player);
        health.setSeverity(Disease.POISONING, 50);
        ItemStack charcoal = new ItemStack(ModItems.of(Medicine.ACTIVATED_CHARCOAL), 2);
        ItemStack rest = charcoal.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(rest.getCount() == 1, "charcoal left " + rest.getCount());
        helper.assertTrue(health.isActive(Medicine.ACTIVATED_CHARCOAL), "charcoal does not work");
        ItemStack tea = new ItemStack(ModItems.of(Medicine.HERBAL_TEA));
        helper.assertTrue(tea.finishUsingItem(helper.getLevel(), player).is(Items.BOWL), "no bowl left after the tea");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void healthIsSaved(GameTestHelper helper) {
        PlayerHealth health = new PlayerHealth();
        health.setSeverity(Disease.FLU, 45);
        health.setImmunity(33);
        health.setChill(20);
        health.setWetness(0.5F);
        HealthLogic.takeMedicine(health, Medicine.ANTISEPTIC, HealthLogic.Listener.NONE);
        PlayerHealth copy = new PlayerHealth();
        copy.load(health.save());
        helper.assertTrue(copy.save().equals(health.save()), "saved " + health.save() + " loaded " + copy.save());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void tagsAreFilled(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(Items.ROTTEN_FLESH).is(ModTags.SPOILED_FOOD), "rotten flesh is not spoiled");
        helper.assertTrue(new ItemStack(Items.BEEF).is(ModTags.RAW_FOOD), "beef is not raw");
        helper.assertTrue(EntityType.ZOMBIE.is(ModTags.INFECTIOUS), "zombies are not infectious");
        helper.assertTrue(Blocks.CAMPFIRE.defaultBlockState().is(ModTags.HEAT_SOURCES), "a campfire is not warm");
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(Symptoms.DISEASE_DAMAGE).is(DamageTypeTags.BYPASSES_ARMOR), "disease damage and armour");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void everyRemedyCanBeCrafted(GameTestHelper helper) {
        for (Medicine medicine : Medicine.values()) {
            Optional<? extends Recipe<?>> recipe = helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(ZimovkaMod.MOD_ID, medicine.id()));
            helper.assertTrue(recipe.isPresent(), "no recipe for " + medicine);
            Item result = recipe.get().getResultItem(helper.getLevel().registryAccess()).getItem();
            helper.assertTrue(result == ModItems.of(medicine), medicine + " recipe makes " + result);
            for (Ingredient ingredient : recipe.get().getIngredients()) {
                helper.assertTrue(ingredient.getItems().length > 0, "empty ingredient of " + medicine);
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void campfireWarms(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        helper.assertTrue(!EnvironmentSensor.isNearHeat(player), "warm in an empty room");
        helper.setBlock(new BlockPos(3, 1, 1), Blocks.CAMPFIRE);
        helper.assertTrue(EnvironmentSensor.isNearHeat(player), "a campfire two blocks away is not felt");
        helper.setBlock(new BlockPos(3, 1, 1), Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void commandsGiveAndCure(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        PlayerHealth health = health(helper, player);
        var commands = helper.getLevel().getServer().getCommands();
        var source = player.createCommandSourceStack().withPermission(2).withSuppressedOutput();
        commands.performPrefixedCommand(source, "zimovka disease cold 50");
        helper.assertTrue(health.has(Disease.COLD) && health.get(Disease.COLD).severity() == 50, "command gave no cold");
        commands.performPrefixedCommand(source, "zimovka immunity 10");
        helper.assertTrue(health.immunity() == 10, "immunity " + health.immunity());
        commands.performPrefixedCommand(source, "zimovka cure");
        helper.assertTrue(health.cases().isEmpty(), "command did not cure");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void thoughtsFollowTheCondition(GameTestHelper helper) {
        Condition well = Condition.WELL;
        expect(helper, well, well, null);
        expect(helper, well, well.withBody(-90), Thought.FREEZING);
        expect(helper, well, well.withBody(-20), Thought.CHILLY);
        expect(helper, well.withBody(-50), well, Thought.WARMED);
        expect(helper, well, well.withBody(90), Thought.OVERHEATED);
        expect(helper, well, well.withStage(Disease.COLD, 1), Thought.ILL_COLD);
        expect(helper, well.withStage(Disease.FLU, 1), well.withStage(Disease.FLU, 2), Thought.WORSE);
        expect(helper, well.withStage(Disease.FLU, 1), well, Thought.RECOVERED);
        // The most urgent change wins.
        expect(helper, well, well.withStage(Disease.COLD, 1).withStage(Disease.PNEUMONIA, 1), Thought.ILL_PNEUMONIA);
        expect(helper, well, well.withBody(-90).withStage(Disease.COLD, 1), Thought.FREEZING);
        expect(helper, well, well.withHealth(0.5F), Thought.HURT);
        expect(helper, well.withHealth(0.5F), well.withHealth(0.2F), Thought.CRITICAL);
        expect(helper, well, well.withFood(5), Thought.STARVING);
        expect(helper, well, well.withWetness(0.8F), Thought.WET);

        RandomSource random = RandomSource.create(7);
        helper.assertTrue(Narrator.dwellingOn(well, random) == null, "worried while well");
        Condition cold = well.withBody(-90).withFood(10);
        for (int i = 0; i < 20; i++) {
            Thought musing = Narrator.dwellingOn(cold, random);
            helper.assertTrue(musing == Thought.FREEZING || musing == Thought.HUNGRY, "musing " + musing);
        }
        helper.succeed();
    }

    private static void expect(GameTestHelper helper, Condition before, Condition now, Thought thought) {
        Thought said = Narrator.onChange(before, now);
        helper.assertTrue(said == thought, "said " + said + " instead of " + thought + " after " + now);
    }

    private static Disassembly.Plan plan(GameTestHelper helper, ItemStack input, ItemStack tool) {
        return Disassembly.plan(helper.getLevel(), input, tool);
    }

    /** What an item falls apart into on average, checked against pairs of item path and amount. */
    private static void expectParts(GameTestHelper helper, ItemStack input, ItemStack tool, Object... expected) {
        Disassembly.Plan plan = plan(helper, input, tool);
        Map<String, Float> got = new TreeMap<>();
        for (Disassembly.Yield yield : plan.yields()) {
            got.merge(ForgeRegistries.ITEMS.getKey(yield.item().getItem()).getPath(), yield.expected(), Float::sum);
        }
        Map<String, Float> wanted = new TreeMap<>();
        for (int i = 0; i < expected.length; i += 2) {
            wanted.put((String) expected[i], ((Number) expected[i + 1]).floatValue());
        }
        boolean same = got.keySet().equals(wanted.keySet())
                && wanted.keySet().stream().allMatch(key -> Math.abs(got.get(key) - wanted.get(key)) < 0.01F);
        helper.assertTrue(plan.status() == Disassembly.Status.READY && same,
                input + " gave " + plan.status() + " " + got + " instead of " + wanted);
    }

    private static void expectStatus(GameTestHelper helper, ItemStack input, Disassembly.Status status) {
        Disassembly.Plan plan = plan(helper, input, ItemStack.EMPTY);
        helper.assertTrue(plan.status() == status, input + " is " + plan.status() + " " + plan.yields());
    }

    @GameTest(template = EMPTY)
    public static void itemsComeApartIntoTheirRecipe(GameTestHelper helper) {
        ItemStack best = new ItemStack(Items.DIAMOND_PICKAXE);
        expectParts(helper, new ItemStack(Items.IRON_PICKAXE), best, "iron_ingot", 3, "stick", 2);
        expectParts(helper, new ItemStack(Items.PISTON), best,
                "oak_planks", 3, "cobblestone", 4, "iron_ingot", 1, "redstone", 1);
        expectParts(helper, new ItemStack(Items.IRON_CHESTPLATE), best, "iron_ingot", 8);
        expectParts(helper, new ItemStack(Items.TORCH, 4), best, "coal", 1, "stick", 1);
        expectParts(helper, new ItemStack(Items.TORCH), best, "coal", 0.25F, "stick", 0.25F);
        expectParts(helper, new ItemStack(Items.IRON_BLOCK), best, "iron_ingot", 9);
        expectParts(helper, new ItemStack(Items.IRON_INGOT), best, "iron_nugget", 9);
        expectParts(helper, new ItemStack(ModItems.of(Garment.SWEATER)), new ItemStack(Items.SHEARS), "white_wool", 8);
        expectParts(helper, new ItemStack(Items.NETHERITE_SWORD), new ItemStack(Items.NETHERITE_PICKAXE),
                "netherite_upgrade_smithing_template", 1, "diamond_sword", 1, "netherite_ingot", 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void dyesAndConversionsAreNotReversed(GameTestHelper helper) {
        ItemStack shears = new ItemStack(Items.SHEARS);
        expectParts(helper, new ItemStack(Items.WHITE_WOOL), shears, "string", 4);
        // Paint does not come off again, or a dyed sheep would give dye without end.
        expectParts(helper, new ItemStack(Items.RED_WOOL), shears, "white_wool", 1);
        for (Item raw : new Item[]{Items.DIAMOND, Items.COPPER_INGOT, Items.IRON_NUGGET, Items.OAK_PLANKS, Items.DIRT,
                Items.SUGAR, Items.YELLOW_DYE, Items.CYAN_DYE, Items.BONE_MEAL,
                Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE}) {
            expectStatus(helper, new ItemStack(raw), Disassembly.Status.NOTHING);
        }
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        expectParts(helper, new ItemStack(Items.OAK_LOG, 2), axe, "oak_planks", 8);
        expectParts(helper, new ItemStack(Items.BONE), new ItemStack(Items.DIAMOND_PICKAXE), "bone_meal", 3);
        // The milk buckets came back when the cake was made.
        expectParts(helper, new ItemStack(Items.CAKE), shears, "sugar", 2, "egg", 1, "wheat", 3);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void nothingComesBackMoreThanItCost(GameTestHelper helper) {
        ItemStack best = new ItemStack(Items.DIAMOND_PICKAXE);
        // The stonecutter makes a stair out of one block, and four cut copper out of one copper block.
        expectParts(helper, new ItemStack(Items.STONE_STAIRS, 4), best, "stone", 4);
        expectParts(helper, new ItemStack(Items.POLISHED_BLACKSTONE_STAIRS), best, "polished_blackstone", 1);
        expectParts(helper, new ItemStack(Items.CUT_COPPER, 4), best, "copper_block", 1);
        expectParts(helper, new ItemStack(Items.QUARTZ_SLAB, 2), best, "quartz_block", 1);
        // A recipe that could use the item itself still counts, without that choice.
        expectParts(helper, new ItemStack(Items.TRAPPED_CHEST), best, "chest", 1, "tripwire_hook", 1);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void betterToolsGiveMoreBackAndFaster(GameTestHelper helper) {
        ItemStack piston = new ItemStack(Items.PISTON);
        Object[][] tools = {
                {ItemStack.EMPTY, 0.25F}, {new ItemStack(Items.IRON_AXE), 0.35F},
                {new ItemStack(Items.WOODEN_PICKAXE), 0.5F}, {new ItemStack(Items.STONE_PICKAXE), 0.65F},
                {new ItemStack(Items.IRON_PICKAXE), 0.8F}, {new ItemStack(Items.DIAMOND_PICKAXE), 1F},
                {new ItemStack(Items.NETHERITE_PICKAXE), 1F}};
        int before = Integer.MAX_VALUE;
        for (Object[] pair : tools) {
            ItemStack tool = (ItemStack) pair[0];
            Disassembly.Plan plan = plan(helper, piston, tool);
            helper.assertTrue(plan.tool() == ToolKind.PICKAXE, "a piston calls for " + plan.tool());
            helper.assertTrue(plan.share() == (Float) pair[1], tool + " returns " + plan.share());
            helper.assertTrue(plan.ticks() < before && plan.ticks() > 0, tool + " takes " + plan.ticks() + " ticks");
            before = plan.ticks();
        }
        ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
        worn.setDamageValue(worn.getMaxDamage() / 2);
        expectParts(helper, worn, new ItemStack(Items.DIAMOND_PICKAXE), "iron_ingot", 1.5F, "stick", 1);
        Disassembly.Plan much = plan(helper, new ItemStack(Items.IRON_BLOCK, 64), ItemStack.EMPTY);
        helper.assertTrue(much.ticks() == 600, "a stack of iron blocks takes " + much.ticks() + " ticks");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void containersAndRulesAreRespected(GameTestHelper helper) {
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        ListTag items = new ListTag();
        items.add(new ItemStack(Items.DIAMOND).save(new CompoundTag()));
        box.getOrCreateTagElement("BlockEntityTag").put("Items", items);
        expectStatus(helper, box, Disassembly.Status.FILLED);
        expectStatus(helper, new ItemStack(Items.WATER_BUCKET), Disassembly.Status.FILLED);
        expectParts(helper, new ItemStack(Items.BUCKET), new ItemStack(Items.DIAMOND_PICKAXE), "iron_ingot", 3);
        // Built-in rules of data/zimovka/zimovka_salvage.
        expectParts(helper, new ItemStack(Items.SADDLE), new ItemStack(Items.SHEARS),
                "leather", 3, "iron_ingot", 1, "string", 2);
        expectParts(helper, new ItemStack(Items.RED_SHULKER_BOX), new ItemStack(Items.DIAMOND_PICKAXE),
                "shulker_shell", 2, "chest", 1);
        expectParts(helper, new ItemStack(Items.ENCHANTED_BOOK), new ItemStack(Items.SHEARS), "paper", 3, "leather", 1);
        // A pot gives back the sherds it was made of.
        ItemStack pot = new ItemStack(Items.DECORATED_POT);
        ListTag sherds = new ListTag();
        for (String sherd : new String[]{"brick", "angler_pottery_sherd", "brick", "angler_pottery_sherd"}) {
            sherds.add(StringTag.valueOf("minecraft:" + sherd));
        }
        pot.getOrCreateTagElement("BlockEntityTag").put("sherds", sherds);
        expectParts(helper, pot, new ItemStack(Items.DIAMOND_PICKAXE), "brick", 2, "angler_pottery_sherd", 2);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void theDisassemblyTabTakesItsTime(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        DisassemblyMenu menu = new DisassemblyMenu(1, player.getInventory());
        menu.getSlot(DisassemblyMenu.INPUT).set(new ItemStack(Items.PISTON));
        menu.getSlot(DisassemblyMenu.TOOL).set(new ItemStack(Items.DIAMOND_PICKAXE));
        menu.serverTick(player);
        helper.assertTrue(menu.plan().status() == Disassembly.Status.READY && menu.total() == 0, "no plan");

        // Cancelling and taking the item out both stop the work.
        menu.clickMenuButton(player, DisassemblyMenu.BUTTON_START);
        menu.serverTick(player);
        helper.assertTrue(menu.progress() == 1, "no progress");
        menu.clickMenuButton(player, DisassemblyMenu.BUTTON_CANCEL);
        helper.assertTrue(menu.total() == 0, "not cancelled");
        menu.clickMenuButton(player, DisassemblyMenu.BUTTON_START);
        ItemStack piston = menu.getSlot(DisassemblyMenu.INPUT).remove(1);
        menu.serverTick(player);
        helper.assertTrue(menu.total() == 0 && menu.plan().status() == Disassembly.Status.EMPTY, "worked on nothing");

        menu.getSlot(DisassemblyMenu.INPUT).set(piston);
        menu.clickMenuButton(player, DisassemblyMenu.BUTTON_START);
        int ticks = menu.total();
        helper.assertTrue(ticks > 20 && ticks <= 600, "takes " + ticks + " ticks");
        for (int i = 1; i < ticks; i++) {
            menu.serverTick(player);
        }
        helper.assertTrue(menu.getSlot(DisassemblyMenu.INPUT).hasItem(), "taken apart too early");
        menu.serverTick(player);
        helper.assertTrue(!menu.getSlot(DisassemblyMenu.INPUT).hasItem() && menu.total() == 0, "not taken apart");
        helper.assertTrue(menu.getSlot(DisassemblyMenu.TOOL).getItem().getDamageValue() > 0, "the tool did not wear");
        helper.assertTrue(menu.getSlot(DisassemblyMenu.OUTPUT).hasItem(), "no parts in the slots");

        // Closing the tab hands everything back.
        menu.removed(player);
        Inventory inventory = player.getInventory();
        helper.assertTrue(inventory.countItem(Items.OAK_PLANKS) == 3 && inventory.countItem(Items.COBBLESTONE) == 4
                && inventory.countItem(Items.IRON_INGOT) == 1 && inventory.countItem(Items.REDSTONE) == 1
                && inventory.countItem(Items.DIAMOND_PICKAXE) == 1, "parts were lost: " + inventory.items);
        helper.succeed();
    }

    private static Wardrobe wardrobe(GameTestHelper helper, ServerPlayer player) {
        Wardrobe wardrobe = ClothingCapability.of(player);
        helper.assertTrue(wardrobe != null, "player has no wardrobe");
        return wardrobe;
    }

    /** Puts every garment on. */
    private static Wardrobe dress(GameTestHelper helper, ServerPlayer player) {
        Wardrobe wardrobe = wardrobe(helper, player);
        for (Garment garment : Garment.values()) {
            wardrobe.set(garment.layer(), garment.part(), new ItemStack(ModItems.of(garment)));
        }
        return wardrobe;
    }

    private static int worn(Wardrobe wardrobe) {
        int worn = 0;
        for (Garment garment : Garment.values()) {
            if (wardrobe.get(garment.layer(), garment.part()).is(ModItems.of(garment))) {
                worn++;
            }
        }
        return worn;
    }

    @GameTest(template = EMPTY)
    public static void clothesGoUnderTheArmorNotIntoIt(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        Wardrobe wardrobe = wardrobe(helper, player);
        for (Garment garment : Garment.values()) {
            ItemStack stack = new ItemStack(ModItems.of(garment));
            for (Garment slot : Garment.values()) {
                helper.assertTrue(wardrobe.items().isItemValid(slot.ordinal(), stack) == (slot.part() == garment.part()),
                        garment + " in the slot of " + slot);
            }
            helper.assertTrue(!stack.canEquip(garment.part(), player), garment + " goes into the armor slot");
            helper.assertTrue(Wardrobe.index(garment.layer(), garment.part()) == garment.ordinal(), "order of " + garment);
            Optional<? extends Recipe<?>> recipe = helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(ZimovkaMod.MOD_ID, garment.id()));
            helper.assertTrue(recipe.isPresent()
                    && recipe.get().getResultItem(helper.getLevel().registryAccess()).is(ModItems.of(garment)),
                    "no recipe for " + garment);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void coldSweatCountsTheClothes(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        int[] cold = {2, 3, 2, 2, 4, 6, 5, 4};
        for (Garment garment : Garment.values()) {
            double found = ColdSweatBridge.warmth(player, new ItemStack(ModItems.of(garment))).cold();
            helper.assertTrue(found == cold[garment.ordinal()], garment + " insulates " + found);
        }
        InsulationTickEvent bare = new InsulationTickEvent(player, new HashMap<>());
        MinecraftForge.EVENT_BUS.post(bare);
        helper.assertTrue(bare.getProperty("cold") == 0, "warm without clothes: " + bare.getProperty("cold"));

        // On top of what Cold Sweat found on the armor.
        Wardrobe wardrobe = dress(helper, player);
        Map<String, Double> armor = new HashMap<>();
        armor.put("cold_armor", 7.0);
        InsulationTickEvent dressed = new InsulationTickEvent(player, armor);
        MinecraftForge.EVENT_BUS.post(dressed);
        helper.assertTrue(dressed.getProperty("cold") == 35 && dressed.getProperty("heat") == 0,
                "insulation " + dressed.getProperty("cold") + " and " + dressed.getProperty("heat"));
        helper.assertTrue(wardrobe.insulation() == 35 && wardrobe.otherInsulation() == 7,
                "counted " + wardrobe.insulation() + " with " + wardrobe.otherInsulation() + " of armor");
        helper.assertTrue(ColdSweatBridge.coldInsulation(player, wardrobe, ClothingLayer.UNDERWEAR) == 9
                && ColdSweatBridge.coldInsulation(player, wardrobe, ClothingLayer.CLOTHING) == 19, "layers");

        ClothingMenu menu = new ClothingMenu(1, player.getInventory());
        menu.broadcastChanges();
        helper.assertTrue(menu.warmth(ClothingMenu.UNDERWEAR_WARMTH) == 90
                && menu.warmth(ClothingMenu.CLOTHING_WARMTH) == 190
                && menu.warmth(ClothingMenu.ARMOR_WARMTH) == 70, "the tab tells other numbers");
        int blocked = menu.warmth(ClothingMenu.BLOCKED);
        helper.assertTrue(blocked == Math.round(ColdSweatBridge.coldBlocked(35) * 100) && blocked > 50 && blocked < 100,
                "holds back " + blocked + "%");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void anyClothingGoesUnderTheArmor(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        Wardrobe wardrobe = wardrobe(helper, player);
        for (ClothingLayer layer : ClothingLayer.values()) {
            int chest = Wardrobe.index(layer, EquipmentSlot.CHEST);
            int head = Wardrobe.index(layer, EquipmentSlot.HEAD);
            for (Item item : new Item[]{Items.LEATHER_CHESTPLATE, Items.DIAMOND_CHESTPLATE, ModItems.of(Garment.SWEATER)}) {
                helper.assertTrue(wardrobe.items().isItemValid(chest, new ItemStack(item))
                        && !wardrobe.items().isItemValid(head, new ItemStack(item)), item + " in " + layer);
            }
            for (Item item : new Item[]{Items.ELYTRA, Items.CARVED_PUMPKIN, Items.PLAYER_HEAD, Items.STICK}) {
                helper.assertTrue(!wardrobe.items().isItemValid(chest, new ItemStack(item))
                        && !wardrobe.items().isItemValid(head, new ItemStack(item)), item + " is not clothing");
            }
        }

        // Shift-click puts armor on first and then under it; the sweater takes the other layer of the chest.
        Inventory inventory = player.getInventory();
        inventory.setItem(9, new ItemStack(Items.IRON_CHESTPLATE));
        inventory.setItem(10, new ItemStack(Items.LEATHER_CHESTPLATE));
        inventory.setItem(11, new ItemStack(ModItems.of(Garment.SWEATER)));
        ClothingMenu menu = new ClothingMenu(1, inventory);
        int first = ClothingMenu.ARMOR + 4;
        for (int i = 0; i < 3; i++) {
            menu.quickMoveStack(player, first + i);
        }
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE)
                && wardrobe.get(ClothingLayer.CLOTHING, EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE)
                && wardrobe.get(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST).is(ModItems.of(Garment.SWEATER)),
                "put on " + player.getItemBySlot(EquipmentSlot.CHEST) + " over "
                        + wardrobe.get(ClothingLayer.CLOTHING, EquipmentSlot.CHEST) + " over "
                        + wardrobe.get(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST));
        helper.succeed();
    }

    /** Cold Sweat's own count of the armor, which then asks this mod for the rest. */
    private static void countInsulation(ServerPlayer player) {
        ProcessEquipmentInsulation.applyArmorInsulation(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
    }

    @GameTest(template = EMPTY)
    public static void armorUnderArmorKeepsAsWarmAsInItsSlot(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        Wardrobe wardrobe = wardrobe(helper, player);
        // Iron with wool sewn in at the sewing table: the wool and the defense both count.
        ItemStack chestplate = new ItemStack(Items.IRON_CHESTPLATE);
        ItemInsulationManager.getInsulationCap(chestplate)
                .ifPresent(cap -> ((ItemInsulationCap) cap).addInsulationItem(new ItemStack(Items.WHITE_WOOL)));
        player.setItemSlot(EquipmentSlot.CHEST, chestplate);
        countInsulation(player);
        double worn = wardrobe.insulation();
        helper.assertTrue(worn > 6, "iron with wool sewn in gives " + worn);

        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        wardrobe.set(ClothingLayer.UNDERWEAR, EquipmentSlot.CHEST, chestplate);
        countInsulation(player);
        helper.assertTrue(wardrobe.insulation() == worn && wardrobe.otherInsulation() == 0,
                "under the armor " + wardrobe.insulation() + " instead of " + worn);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void theClothingTabPutsThingsIntoPlace(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        Wardrobe wardrobe = wardrobe(helper, player);
        Inventory inventory = player.getInventory();
        inventory.setItem(9, new ItemStack(ModItems.of(Garment.USHANKA)));
        inventory.setItem(10, new ItemStack(Items.LEATHER_CHESTPLATE));
        inventory.setItem(11, new ItemStack(Items.STICK, 5));
        ClothingMenu menu = new ClothingMenu(1, inventory);
        int first = ClothingMenu.ARMOR + 4;
        menu.quickMoveStack(player, first);
        menu.quickMoveStack(player, first + 1);
        menu.quickMoveStack(player, first + 2);
        helper.assertTrue(wardrobe.get(ClothingLayer.CLOTHING, EquipmentSlot.HEAD).is(ModItems.of(Garment.USHANKA)),
                "the ushanka did not go onto the head");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(Items.LEATHER_CHESTPLATE),
                "the chestplate did not go onto the chest");
        helper.assertTrue(inventory.getItem(9).isEmpty() && inventory.getItem(10).isEmpty()
                && inventory.items.stream().anyMatch(stack -> stack.is(Items.STICK) && stack.getCount() == 5),
                "moved " + inventory.items);
        menu.quickMoveStack(player, Garment.USHANKA.ordinal());
        menu.quickMoveStack(player, ClothingMenu.ARMOR + Wardrobe.row(EquipmentSlot.CHEST));
        helper.assertTrue(worn(wardrobe) == 0 && player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                && inventory.countItem(ModItems.of(Garment.USHANKA)) == 1
                && inventory.countItem(Items.LEATHER_CHESTPLATE) == 1, "taken off " + inventory.items);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void clothesArePutOnWithTheRightButton(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        Wardrobe wardrobe = wardrobe(helper, player);
        ItemStack sweater = new ItemStack(ModItems.of(Garment.SWEATER));
        player.setItemInHand(InteractionHand.MAIN_HAND, sweater);
        ItemStack left = sweater.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getObject();
        helper.assertTrue(left.isEmpty() && wardrobe.get(ClothingLayer.CLOTHING, EquipmentSlot.CHEST)
                .is(ModItems.of(Garment.SWEATER)), "not put on");

        ItemStack mine = new ItemStack(ModItems.of(Garment.SWEATER));
        mine.getOrCreateTag().putString("mark", "mine");
        player.setItemInHand(InteractionHand.MAIN_HAND, mine);
        ItemStack back = mine.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getObject();
        helper.assertTrue(back.is(ModItems.of(Garment.SWEATER)) && !back.hasTag()
                && wardrobe.get(ClothingLayer.CLOTHING, EquipmentSlot.CHEST).hasTag(), "not swapped");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void clothesAreKeptAndDroppedLikeTheInventory(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        Wardrobe wardrobe = dress(helper, player);

        // Saved with the player.
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        ServerPlayer loaded = survivor(helper);
        loaded.load(saved);
        Wardrobe restored = wardrobe(helper, loaded);
        helper.assertTrue(worn(restored) == Garment.values().length, "lost in saving");

        GameRules.BooleanValue keep = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean before = keep.get();
        try {
            keep.set(true, helper.getLevel().getServer());
            List<ItemEntity> drops = new ArrayList<>();
            ClothingEvents.drop(new LivingDropsEvent(player, player.damageSources().generic(), drops, 0, false));
            helper.assertTrue(drops.isEmpty() && worn(wardrobe) == Garment.values().length, "dropped though kept");
            keep.set(false, helper.getLevel().getServer());
            ClothingEvents.drop(new LivingDropsEvent(loaded, loaded.damageSources().generic(), drops, 0, false));
            helper.assertTrue(drops.size() == Garment.values().length && worn(restored) == 0,
                    "dropped " + drops.size() + ", still worn " + worn(restored));
        } finally {
            keep.set(before, helper.getLevel().getServer());
        }

        // Respawning makes a new body, after the old one has left the world.
        player.remove(Entity.RemovalReason.DISCARDED);
        ServerPlayer body = survivor(helper);
        ClothingEvents.clone(new PlayerEvent.Clone(body, player, true));
        helper.assertTrue(worn(wardrobe(helper, body)) == Garment.values().length, "lost on the way to the new body");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void nothingIsLostGoingThroughAPortal(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        PlayerHealth health = health(helper, player);
        dress(helper, player);
        // What Forge does to a player who changes dimension: out of the world and back in.
        player.remove(Entity.RemovalReason.CHANGED_DIMENSION);
        player.revive();
        helper.assertTrue(HealthCapability.of(player) == health, "health is out of reach after a portal");
        helper.assertTrue(worn(wardrobe(helper, player)) == Garment.values().length, "clothes are out of reach");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void tabsKeepWhatThePointerCarries(GameTestHelper helper) {
        ServerPlayer player = survivor(helper);
        player.inventoryMenu.setCarried(new ItemStack(Items.STICK, 3));
        for (Runnable open : new Runnable[]{() -> ClothingMenu.open(player), () -> DisassemblyMenu.open(player),
                () -> ClothingMenu.open(player)}) {
            open.run();
            AbstractContainerMenu menu = player.containerMenu;
            helper.assertTrue(menu != player.inventoryMenu && menu.getCarried().is(Items.STICK)
                    && menu.getCarried().getCount() == 3, "carried " + menu.getCarried() + " in " + menu);
        }
        helper.assertTrue(player.containerMenu instanceof ClothingMenu, "open " + player.containerMenu);
        player.doCloseContainer();
        helper.assertTrue(player.getInventory().countItem(Items.STICK) == 3, "the carried sticks are lost");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void everyTextIsTranslated(GameTestHelper helper) {
        for (String language : new String[]{"ru_ru", "en_us"}) {
            JsonObject texts;
            try (InputStream stream = ZimovkaMod.class.getResourceAsStream("/assets/zimovka/lang/" + language + ".json")) {
                helper.assertTrue(stream != null, "missing " + language);
                texts = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (java.io.IOException exception) {
                throw new IllegalStateException(exception);
            }
            for (Disease disease : Disease.values()) {
                for (String suffix : new String[]{"", ".cause", ".symptoms", ".cure", ".hint"}) {
                    String key = disease.translationKey() + suffix;
                    helper.assertTrue(texts.has(key), language + " lacks " + key);
                }
            }
            for (Medicine medicine : Medicine.values()) {
                helper.assertTrue(texts.has("item.zimovka." + medicine.id()) && texts.has("tooltip.zimovka." + medicine.id()),
                        language + " lacks the texts of " + medicine);
            }
            for (Thought thought : Thought.values()) {
                for (int line = 0; line < thought.lines(); line++) {
                    helper.assertTrue(texts.has(thought.key(line)), language + " lacks " + thought.key(line));
                }
            }
            for (Garment garment : Garment.values()) {
                helper.assertTrue(texts.has("item.zimovka." + garment.id()), language + " lacks the name of " + garment);
            }
            for (ClothingLayer layer : ClothingLayer.values()) {
                helper.assertTrue(texts.has(layer.translationKey()), language + " lacks " + layer.translationKey());
            }
            for (String key : new String[]{"layer.armor", "total", "cold", "blocked", "hint.underwear", "hint.clothing",
                    "hint.armor", "hint.total", "hint.blocked", "slot.head", "slot.chest", "slot.legs", "slot.feet"}) {
                helper.assertTrue(texts.has("clothing.zimovka." + key), language + " lacks clothing.zimovka." + key);
            }
            for (ToolKind kind : ToolKind.values()) {
                helper.assertTrue(texts.has(kind.translationKey()), language + " lacks " + kind.translationKey());
            }
            for (Disassembly.Status status : Disassembly.Status.values()) {
                String key = "disassembly.zimovka." + status.name().toLowerCase(Locale.ROOT);
                helper.assertTrue(status == Disassembly.Status.READY || texts.has(key), language + " lacks " + key);
            }
            for (String key : new String[]{"fits", "best", "share", "seconds", "start", "cancel", "enchanted", "sure",
                    "chance", "worn", "hint.input", "hint.tool", "hint.share"}) {
                helper.assertTrue(texts.has("disassembly.zimovka." + key), language + " lacks " + key);
            }
            for (String key : new String[]{"container.zimovka.disassembly", "tab.zimovka.inventory",
                    "tab.zimovka.disassembly", "message.zimovka.disassembly_off", "container.zimovka.clothing",
                    "tab.zimovka.clothing", "tooltip.zimovka.worn_as"}) {
                helper.assertTrue(texts.has(key), language + " lacks " + key);
            }
        }
        helper.succeed();
    }
}
