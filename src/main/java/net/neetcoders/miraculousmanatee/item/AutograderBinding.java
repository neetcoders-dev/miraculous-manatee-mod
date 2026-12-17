package net.neetcoders.miraculousmanatee.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.neetcoders.miraculousmanatee.MiraculousManateeMod;
import net.neetcoders.miraculousmanatee.registry.ModItems;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Every player always carries a Manatee Autograder and can never get rid of it.
 *
 * <ul>
 *   <li>Joining a world, or not having one for any reason (death, {@code /clear}, the creative trash slot...),
 *       gives a new one within a second. If the inventory is full it waits until there is room.</li>
 *   <li>Pressing Q is refused by {@link ManateeAutograderItem#onDroppedByPlayer}; throwing it out of an inventory
 *       screen is cancelled here and the autograder goes straight back.</li>
 *   <li>It is never dropped on death (a fresh one is handed out after respawning).</li>
 *   <li>Closing a chest, barrel, shulker box etc. takes any autograder out of it and gives it back.</li>
 *   <li>It can't be put in item frames, on armor stands, given to allays or put in decorated pots.</li>
 * </ul>
 */
@EventBusSubscriber(modid = MiraculousManateeMod.MOD_ID)
public final class AutograderBinding {
    /** How often (in ticks) to check that every player still has one. */
    private static final int CHECK_INTERVAL_TICKS = 20;

    private AutograderBinding() {
    }

    private static boolean isAutograder(ItemStack stack) {
        return stack.is(ModItems.MANATEE_AUTOGRADER.get());
    }

    private static boolean hasAutograder(Player player) {
        return player.getInventory().contains(AutograderBinding::isAutograder)
                || isAutograder(player.containerMenu.getCarried());
    }

    /** Gives the player an autograder if they don't have one (and have room for it). */
    private static void ensureAutograder(Player player) {
        if (!player.level().isClientSide() && !hasAutograder(player)) {
            player.getInventory().add(new ItemStack(ModItems.MANATEE_AUTOGRADER.get()));
        }
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        ensureAutograder(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.tickCount % CHECK_INTERVAL_TICKS != 0 || !player.isAlive()) {
            return;
        }
        // While a chest or similar is open the autograder may be sitting in it; it comes back when the screen
        // closes (see onContainerClose), so don't hand out a second one in the meantime.
        if (player.containerMenu != player.inventoryMenu) {
            return;
        }
        ensureAutograder(player);
    }

    /** Thrown out of an inventory screen: cancel, and put it back (the toss already took it out). */
    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        if (!isAutograder(stack)) {
            return;
        }
        event.setCanceled(true);
        Player player = event.getPlayer();
        if (!player.level().isClientSide()) {
            player.getInventory().add(stack.copy());
        }
    }

    /** Never dropped on death. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player) {
            event.getDrops().removeIf(drop -> isAutograder(drop.getItem()));
        }
    }

    /** Sweep autograders out of whatever container was just closed and back into the player's inventory. */
    @SubscribeEvent
    public static void onContainerClose(PlayerContainerEvent.Close event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        Inventory inventory = player.getInventory();
        for (Slot slot : event.getContainer().slots) {
            if (slot.container != inventory && isAutograder(slot.getItem())) {
                ItemStack autograder = slot.getItem().copy();
                slot.set(ItemStack.EMPTY);
                if (!inventory.add(autograder)) {
                    // Inventory full: leave it where it was rather than destroy it. The tick check will still
                    // hand out a fresh one as soon as there is room.
                    slot.set(autograder);
                }
            }
        }
    }

    /** No item frames, armor stands or allays. */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isAutograder(event.getItemStack()) && isItemHolder(event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isAutograder(event.getItemStack()) && isItemHolder(event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    private static boolean isItemHolder(Entity entity) {
        return entity instanceof ItemFrame || entity instanceof ArmorStand || entity instanceof Allay;
    }

    /** No decorated pots (they accept any item on right-click). */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isAutograder(event.getItemStack())
                && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof DecoratedPotBlock) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }
}
