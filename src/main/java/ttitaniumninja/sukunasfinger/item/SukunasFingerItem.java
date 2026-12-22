package ttitaniumninja.sukunasfinger.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SukunasFingerItem extends Item {
    public SukunasFingerItem(Settings settings) {
        super(settings);
    }

    // CURSED ENERGY LURE: Runs while the unsealed finger is in your inventory.
    // Forces all hostile mobs within 100 blocks to target you!
    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient && entity instanceof PlayerEntity player && !player.isCreative() && !player.isSpectator()) {
            // Check every 10 ticks (0.5 seconds) so a 100-block scan doesn't lag your game
            if (world.getTime() % 10 == 0) {
                List<HostileEntity> nearbyMobs = world.getEntitiesByClass(
                        HostileEntity.class,
                        player.getBoundingBox().expand(100.0),
                        mob -> mob.getTarget() == null
                );

                for (HostileEntity mob : nearbyMobs) {
                    mob.setTarget(player);
                }
            }
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        tooltip.add(Text.literal("Unsealed Cursed Object").formatted(Formatting.DARK_RED));
        tooltip.add(Text.literal("Leaks massive cursed energy (Attracts mobs within 100 blocks)").formatted(Formatting.GRAY));
    }
}
