package ttitaniumninja.sukunasfinger;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SukanaSFinger implements ModInitializer {
    public static final String MOD_ID = "sukunas-finger";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final Identifier FINGER_HEALTH_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(MOD_ID, "sukunas_finger_bonus_health");
    public static final Identifier VESSEL_STRENGTH_ID =
            Identifier.fromNamespaceAndPath(MOD_ID, "sukunas_vessel_strength");
    public static final Identifier VESSEL_SPEED_ID =
            Identifier.fromNamespaceAndPath(MOD_ID, "sukunas_vessel_speed");

    // 1. Register the single combined custom status effect ("Sukuna's Vessel")
    public static final Holder<MobEffect> SUKUNAS_VESSEL = Registry.registerForHolder(
            BuiltInRegistries.MOB_EFFECT,
            Identifier.fromNamespaceAndPath(MOD_ID, "sukunas_vessel"),
            new SukunasVesselEffect()
                    // +3 Attack Damage per level (matches vanilla Strength)
                    .addAttributeModifier(
                            Attributes.ATTACK_DAMAGE,
                            VESSEL_STRENGTH_ID,
                            3.0,
                            AttributeModifier.Operation.ADD_VALUE
                    )
                    // +20% Movement Speed per level (matches vanilla Speed)
                    .addAttributeModifier(
                            Attributes.MOVEMENT_SPEED,
                            VESSEL_SPEED_ID,
                            0.20,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    )
    );

    public static final ResourceKey<Item> SUKUNAS_FINGER_KEY = ResourceKey.create(
            Registries.ITEM,
            Identifier.fromNamespaceAndPath(MOD_ID, "sukunas_finger")
    );

    public static final Item SUKUNAS_FINGER = Registry.register(
            BuiltInRegistries.ITEM,
            SUKUNAS_FINGER_KEY,
            new FingerItem(new Item.Properties()
                    .setId(SUKUNAS_FINGER_KEY)
                    .stacksTo(20)
                    .food(
                            new FoodProperties.Builder()
                                    .nutrition(4)
                                    .saturationModifier(0.8f)
                                    .alwaysEdible()
                                    .build(),
                            Consumables.defaultFood().build()
                    )
            )
    );

    @Override
    public void onInitialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS)
                .register(entries -> entries.accept(SUKUNAS_FINGER));
        LOGGER.info("Sukuna's Finger loaded!");
    }

    // Custom MobEffect containing Regeneration + Damage Resistance
    public static class SukunasVesselEffect extends MobEffect {
        public SukunasVesselEffect() {
            // BENEFICIAL category with crimson red particle color (0x8B0000)
            super(MobEffectCategory.BENEFICIAL, 0x8B0000);
        }

        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
            // Regeneration effect: heals 1.0 HP (half a heart) on the tick interval
            if (entity.getHealth() < entity.getMaxHealth()) {
                entity.heal(1.0f);
            }
            return true;
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            // Matches vanilla Regeneration tick speed (50 ticks at Level 1, faster at higher levels)
            int interval = 50 >> amplifier;
            return interval > 0 ? duration % interval == 0 : true;
        }

        @Override
        public void onMobHurt(ServerLevel level, LivingEntity entity, int amplifier, DamageSource source, float amount) {
            // Matches vanilla Resistance: heals back 20% of incoming damage per level
            float reduced = Math.min(amount, amount * 0.20f * (amplifier + 1));
            if (reduced > 0 && entity.isAlive()) {
                entity.heal(reduced);
            }
        }
    }

    public static class FingerItem extends Item {
        public FingerItem(Properties properties) {
            super(properties);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack result = super.finishUsingItem(stack, level, entity);

            if (!level.isClientSide() && entity instanceof ServerPlayer player) {
                AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
                if (maxHealth != null) {
                    AttributeModifier existing = maxHealth.getModifier(FINGER_HEALTH_MODIFIER_ID);
                    int eatenCount = existing != null ? (int) (existing.amount() / 2.0) : 0;

                    if (eatenCount < 20) {
                        int newCount = eatenCount + 1;
                        int amplifier = newCount - 1; // 0 = Level 1, 19 = Level 20

                        // Add +1 permanent heart (+2.0 HP) per finger
                        maxHealth.removeModifier(FINGER_HEALTH_MODIFIER_ID);
                        maxHealth.addPermanentModifier(new AttributeModifier(
                                FINGER_HEALTH_MODIFIER_ID,
                                newCount * 2.0,
                                AttributeModifier.Operation.ADD_VALUE
                        ));
                        player.heal(2.0f);

                        // Apply the SINGLE custom effect with its own icon and scaling level
                        player.addEffect(new MobEffectInstance(
                                SUKUNAS_VESSEL,
                                MobEffectInstance.INFINITE_DURATION,
                                amplifier,
                                false,
                                false,
                                true
                        ));

                        player.sendSystemMessage(
                                Component.literal("§4Sukuna's Finger absorbed (" + newCount + "/20)"),
                                true
                        );
                    } else {
                        player.sendSystemMessage(
                                Component.literal("§cYou have already absorbed all 20 fingers!"),
                                true
                        );
                    }
                }
            }

            return result;
        }
    }
}
