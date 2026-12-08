package ttitaniumninja.sukunasfinger;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class SukanaSFinger implements ModInitializer {
    public static final String MOD_ID = "sukunas-finger";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final ResourceKey<Item> SUKUNAS_FINGER_KEY = ResourceKey.create(
            Registries.ITEM,
            Identifier.fromNamespaceAndPath(MOD_ID, "sukunas_finger")
    );

    public static final Item SUKUNAS_FINGER = Registry.register(
            BuiltInRegistries.ITEM,
            SUKUNAS_FINGER_KEY,
            new Item(new Item.Properties()
                    .setId(SUKUNAS_FINGER_KEY)
                    .stacksTo(20)
                    .food(
                            new FoodProperties.Builder()
                                    .nutrition(4)
                                    .saturationModifier(0.8f)
                                    .alwaysEdible()
                                    .build(),
                            Consumables.defaultFood()
                                    .onConsume(new ApplyStatusEffectsConsumeEffect(
                                            List.of(
                                                    new MobEffectInstance(MobEffects.STRENGTH, 2400, 1),
                                                    new MobEffectInstance(MobEffects.SPEED, 2400, 1),
                                                    new MobEffectInstance(MobEffects.REGENERATION, 600, 1),
                                                    new MobEffectInstance(MobEffects.RESISTANCE, 2400, 0)
                                            )
                                    ))
                                    .build()
                    )
            )
    );

    @Override
    public void onInitialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS)
                .register(entries -> entries.accept(SUKUNAS_FINGER));

        LOGGER.info("Sukuna's Finger loaded!");
    }
}
