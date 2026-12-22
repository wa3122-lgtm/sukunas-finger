package ttitaniumninja.sukunasfinger;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.CustomData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ttitaniumninja.sukunasfinger.item.SukunasFingerItem;
import ttitaniumninja.sukunasfinger.item.TalismanBoxItem;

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
                    .addAttributeModifier(
                            Attributes.ATTACK_DAMAGE,
                            VESSEL_STRENGTH_ID,
                            3.0,
                            AttributeModifier.Operation.ADD_VALUE
                    )
                    .addAttributeModifier(
                            Attributes.MOVEMENT_SPEED,
                            VESSEL_SPEED_ID,
                            0.20,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    )
    );

    // 2. Register Sukuna's Finger
    public static final ResourceKey<Item> SUKUNAS_FINGER_KEY = ResourceKey.create(
            Registries.ITEM,
            Identifier.fromNamespaceAndPath(MOD_ID, "sukunas_finger")
    );

    public static final Item SUKUNAS_FINGER = Registry.register(
            BuiltInRegistries.ITEM,
            SUKUNAS_FINGER_KEY,
            new SukunasFingerItem(new Item.Properties()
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

    // 3. Register Talisman Box (stacksTo(1) prevents duplicating fingers)
    public static final ResourceKey<Item> TALISMAN_BOX_KEY = ResourceKey.create(
            Registries.ITEM,
            Identifier.fromNamespaceAndPath(MOD_ID, "talisman_box")
    );

    public static final Item TALISMAN_BOX = Registry.register(
            BuiltInRegistries.ITEM,
            TALISMAN_BOX_KEY,
            new TalismanBoxItem(new Item.Properties()
                    .setId(TALISMAN_BOX_KEY)
                    .stacksTo(1)
                    .component(DataComponents.CUSTOM_DATA, CustomData.of(new CompoundTag()))
            )
    );

    @Override
    public void onInitialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS)
                .register(entries -> entries.accept(SUKUNAS_FINGER));

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> entries.accept(TALISMAN_BOX));

        LOGGER.info("Sukuna's Finger loaded!");
    }

    // Custom MobEffect containing smooth-scaling Regeneration + Damage Resistance (1 to 20)
    public static class SukunasVesselEffect extends MobEffect {
        public SukunasVesselEffect() {
            super(MobEffectCategory.BENEFICIAL, 0x8B0000);
        }

        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
            if (entity.getMaxHealth() - entity.getHealth() >= 0.01f) {
                entity.heal(1.0f);
            }
            return true;
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            int fingerLevel = amplifier + 1;
            int interval = Math.max(3, 63 - (fingerLevel * 3));
            return duration % interval == 0;
        }

        @Override
        public void onMobHurt(ServerLevel level, LivingEntity entity, int amplifier, DamageSource source, float amount) {
            int fingerLevel = amplifier + 1;
            float reduced = Math.min(amount, amount * 0.04f * fingerLevel);
            if (reduced >= 0.01f && entity.isAlive()) {
                entity.heal(reduced);
            }
        }
    }
}
