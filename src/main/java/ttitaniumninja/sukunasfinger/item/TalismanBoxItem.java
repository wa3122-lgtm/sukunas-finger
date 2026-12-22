package ttitaniumninja.sukunasfinger.item;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ClickType;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TalismanBoxItem extends Item {
    public static final String SEALED_KEY = "Sealed";

    public TalismanBoxItem(Settings settings) {
        super(settings);
    }

    public static boolean isSealed(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        return nbt != null && nbt.getBoolean(SEALED_KEY);
    }

    public static void setSealed(ItemStack stack, boolean sealed) {
        stack.getOrCreateNbt().putBoolean(SEALED_KEY, sealed);
    }

    // 1. SEALED PROTECTION: Runs automatically while in your inventory.
    // Prevents hostile mobs within 32 blocks from targeting you (and clears aggro if they were chasing you!)
    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient && entity instanceof PlayerEntity player && isSealed(stack)) {
            List<HostileEntity> nearbyMobs = world.getEntitiesByClass(
                    HostileEntity.class,
                    player.getBoundingBox().expand(32.0),
                    mob -> mob.getTarget() == player
            );

            for (HostileEntity mob : nearbyMobs) {
                mob.setTarget(null);
            }
        }
    }

    // 2. RIGHT-CLICK IN HAND: Breaks the seal and gives you the finger
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack boxStack = user.getStackInHand(hand);

        if (isSealed(boxStack)) {
            if (!world.isClient) {
                setSealed(boxStack, false);
                // Replace Items.BONE with your Sukuna's Finger item once created!
                ItemStack finger = new ItemStack(Items.BONE);
                if (!user.getInventory().insertStack(finger)) {
                    user.dropItem(finger, false);
                }
                world.playSound(null, user.getBlockPos(), SoundEvents.ITEM_BUNDLE_REMOVE_ONE, SoundCategory.PLAYERS, 1.0f, 0.8f);
            }
            return TypedActionResult.success(boxStack, world.isClient());
        }

        return TypedActionResult.pass(boxStack);
    }

    // 3. INVENTORY BUNDLE MECHANIC: Right-click the box in your inventory to take the finger out,
    // or right-click a finger onto an empty box to seal it back inside
    @Override
    public boolean onStackClicked(ItemStack boxStack, Slot slot, ClickType clickType, PlayerEntity player) {
        if (clickType != ClickType.RIGHT) {
            return false;
        }

        ItemStack slotStack = slot.getStack();

        // Take finger out into an empty inventory slot
        if (isSealed(boxStack) && slotStack.isEmpty()) {
            setSealed(boxStack, false);
            slot.setStack(new ItemStack(Items.BONE));
            player.playSound(SoundEvents.ITEM_BUNDLE_REMOVE_ONE, 0.8f, 0.8f);
            return true;
        }
        // Put finger from inventory slot back into an unsealed box
        else if (!isSealed(boxStack) && slotStack.isOf(Items.BONE)) {
            setSealed(boxStack, true);
            slotStack.decrement(1);
            player.playSound(SoundEvents.ITEM_BUNDLE_INSERT, 0.8f, 0.8f);
            return true;
        }

        return false;
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        if (isSealed(stack)) {
            tooltip.add(Text.literal("Sealed: Contains Sukuna's Finger").formatted(Formatting.DARK_RED));
            tooltip.add(Text.literal("Suppresses cursed energy (Hostile mobs ignore you)").formatted(Formatting.DARK_PURPLE));
            tooltip.add(Text.literal("Right-click to break seal").formatted(Formatting.GRAY));
        } else {
            tooltip.add(Text.literal("Unsealed: Empty").formatted(Formatting.GRAY));
        }
    }
}
