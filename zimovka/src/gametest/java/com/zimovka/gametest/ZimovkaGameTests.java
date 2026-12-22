package com.zimovka.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.momosoftworks.coldsweat.common.capability.handler.EntityTempManager;
import com.mojang.authlib.GameProfile;
import com.zimovka.ZimovkaMod;
import com.zimovka.compat.ColdSweatBridge;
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
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

@GameTestHolder(ZimovkaGameTestMod.ID)
@PrefixGameTestTemplate(false)
public class ZimovkaGameTests {
    private static final String EMPTY = "empty";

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
        }
        helper.succeed();
    }
}
