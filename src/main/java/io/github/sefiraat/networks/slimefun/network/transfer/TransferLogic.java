package io.github.sefiraat.networks.slimefun.network.transfer;

import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.stackcaches.ItemRequest;
import io.github.sefiraat.networks.utils.StackUtils;
import io.github.sefiraat.networks.Networks;
import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Moves items between a network and one machine, following a {@link TransportMode}.
 * <p>
 * Pushing works out how much fits before anything is taken from the network, and returns
 * anything that could not be placed. Grabbing only removes from the machine what the network
 * accepted. The one exception is {@link TransportMode#VOID}, which deletes what does not fit.
 */
@UtilityClass
public class TransferLogic {

    /**
     * Pushes items matching the templates from the network into the target.
     *
     * @param templates Templates by template slot; empty slots are null, so P2P modes keep their slot numbers
     * @return The number of items moved
     */
    public static int push(@Nonnull NetworkRoot root, @Nonnull TransferTarget target, @Nonnull ItemStack[] templates,
                           @Nonnull TransportMode mode, int limit, @Nonnull Location machine) {
        int moved = 0;
        for (int i = 0; i < templates.length; i++) {
            final ItemStack template = templates[i];
            if (template != null && template.getType() != Material.AIR) {
                moved += pushOne(root, target, template, i, mode, limit, machine);
            }
        }
        return moved;
    }

    private static int pushOne(@Nonnull NetworkRoot root, @Nonnull TransferTarget target, @Nonnull ItemStack template,
                               int templateIndex, @Nonnull TransportMode mode, int limit, @Nonnull Location machine) {
        final ItemStack single = StackUtils.getAsQuantity(template, 1);
        final int[] slots = target.getInsertSlots(single);
        if (slots.length == 0 || limit <= 0) {
            return 0;
        }

        // How many may go into each slot
        final int[] plan = new int[slots.length];
        int wanted = limit;

        switch (mode) {
            case NONE, VOID -> planAll(target, slots, single, plan, limit, true, true);
            case NULL_ONLY -> planAll(target, slots, single, plan, limit, true, false);
            case NONNULL_ONLY -> planAll(target, slots, single, plan, limit, false, true);
            case FIRST_ONLY -> plan[0] = space(target, slots[0], single);
            case LAST_ONLY -> plan[slots.length - 1] = space(target, slots[slots.length - 1], single);
            case FIRST_STOP -> {
                for (int k = 0; k < slots.length; k++) {
                    final ItemStack existing = target.getItem(slots[k]);
                    if (isEmpty(existing) || existing.getAmount() < existing.getMaxStackSize()) {
                        plan[k] = space(target, slots[k], single);
                        break;
                    }
                }
            }
            case LAZY -> {
                if (!isEmpty(target.getItem(slots[0]))) {
                    return 0;
                }
                planAll(target, slots, single, plan, limit, true, true);
            }
            case SPECIFIED_QUANTITY -> {
                final int existing = countMatching(target, slots, single);
                wanted = limit - existing;
                if (wanted <= 0) {
                    return 0;
                }
                planAll(target, slots, single, plan, wanted, true, true);
            }
            case P2P -> {
                if (templateIndex >= slots.length) {
                    return 0;
                }
                plan[templateIndex] = space(target, slots[templateIndex], single);
            }
            case P2P_SPECIFIED_QUANTITY -> {
                if (templateIndex >= slots.length) {
                    return 0;
                }
                final ItemStack existing = target.getItem(slots[templateIndex]);
                final int have = isEmpty(existing) ? 0 : existing.getAmount();
                wanted = template.getAmount() - have;
                if (wanted <= 0) {
                    return 0;
                }
                plan[templateIndex] = space(target, slots[templateIndex], single);
            }
        }

        int capacity = 0;
        for (int amount : plan) {
            capacity += amount;
        }

        final int request = mode == TransportMode.VOID ? limit : Math.min(Math.min(capacity, limit), wanted);
        if (request <= 0) {
            return 0;
        }

        final ItemStack retrieved = root.getItemStack(new ItemRequest(single, request));
        if (retrieved == null || retrieved.getType() == Material.AIR || retrieved.getAmount() <= 0) {
            return 0;
        }

        final int taken = retrieved.getAmount();
        int remaining = taken;
        for (int k = 0; k < slots.length && remaining > 0; k++) {
            if (plan[k] <= 0) {
                continue;
            }
            final int put = Math.min(plan[k], remaining);
            final ItemStack existing = target.getItem(slots[k]);
            if (isEmpty(existing)) {
                target.setItem(slots[k], StackUtils.getAsQuantity(retrieved, put));
            } else {
                existing.setAmount(existing.getAmount() + put);
                target.setItem(slots[k], existing);
            }
            remaining -= put;
        }
        target.markDirty();

        if (remaining > 0 && mode != TransportMode.VOID) {
            // Nothing planned is left over in practice; if the machine changed, the rest goes back
            final ItemStack rest = StackUtils.getAsQuantity(retrieved, remaining);
            root.addItemStack(rest);
            if (rest.getAmount() > 0) {
                // The network is full: drop the rest at the machine rather than lose it
                final Location dropAt = machine.clone().add(0.5, 1.2, 0.5);
                Bukkit.getScheduler().runTask(Networks.getInstance(), () -> dropAt.getWorld().dropItemNaturally(dropAt, rest));
            }
        }
        return taken - remaining;
    }

    /**
     * Grabs items from the target into the network.
     *
     * @param whitelist When not null, only items matching one of these templates are grabbed
     * @return The number of items moved
     */
    public static int grab(@Nonnull NetworkRoot root, @Nonnull TransferTarget target, @Nonnull TransportMode mode,
                           int limit, @Nullable List<ItemStack> whitelist) {
        final int[] slots = target.getWithdrawSlots();
        if (slots.length == 0 || limit <= 0) {
            return 0;
        }

        switch (mode) {
            case NULL_ONLY, P2P, P2P_SPECIFIED_QUANTITY -> {
                return 0;
            }
            case FIRST_ONLY -> {
                return grabSlot(root, target, slots[0], limit, whitelist, false);
            }
            case LAST_ONLY -> {
                return grabSlot(root, target, slots[slots.length - 1], limit, whitelist, false);
            }
            case FIRST_STOP -> {
                for (int slot : slots) {
                    final ItemStack itemStack = target.getItem(slot);
                    if (!isEmpty(itemStack) && allowed(itemStack, whitelist)) {
                        return grabSlot(root, target, slot, limit, whitelist, false);
                    }
                }
                return 0;
            }
            case LAZY -> {
                if (isEmpty(target.getItem(slots[0]))) {
                    return 0;
                }
                return grabAll(root, target, slots, limit, whitelist, false);
            }
            case VOID -> {
                return grabAll(root, target, slots, limit, whitelist, true);
            }
            case SPECIFIED_QUANTITY -> {
                return grabExcess(root, target, slots, limit, whitelist);
            }
            default -> {
                return grabAll(root, target, slots, limit, whitelist, false);
            }
        }
    }

    private static int grabAll(@Nonnull NetworkRoot root, @Nonnull TransferTarget target, @Nonnull int[] slots, int limit,
                               @Nullable List<ItemStack> whitelist, boolean voidRest) {
        int moved = 0;
        for (int slot : slots) {
            if (moved >= limit) {
                break;
            }
            moved += grabSlot(root, target, slot, limit - moved, whitelist, voidRest);
        }
        return moved;
    }

    /**
     * Leaves {@code keep} of each item in the machine and grabs the rest, starting from the last slot.
     */
    private static int grabExcess(@Nonnull NetworkRoot root, @Nonnull TransferTarget target, @Nonnull int[] slots, int keep,
                                  @Nullable List<ItemStack> whitelist) {
        final List<ItemStack> kinds = new ArrayList<>();
        final List<Integer> totals = new ArrayList<>();
        for (int slot : slots) {
            final ItemStack itemStack = target.getItem(slot);
            if (isEmpty(itemStack) || !allowed(itemStack, whitelist)) {
                continue;
            }
            final int index = indexOf(kinds, itemStack);
            if (index < 0) {
                kinds.add(StackUtils.getAsQuantity(itemStack, 1));
                totals.add(itemStack.getAmount());
            } else {
                totals.set(index, totals.get(index) + itemStack.getAmount());
            }
        }

        int moved = 0;
        for (int i = 0; i < kinds.size(); i++) {
            int excess = totals.get(i) - keep;
            for (int k = slots.length - 1; k >= 0 && excess > 0; k--) {
                final ItemStack itemStack = target.getItem(slots[k]);
                if (isEmpty(itemStack) || !StackUtils.itemsMatch(kinds.get(i), itemStack)) {
                    continue;
                }
                final int grabbed = grabSlot(root, target, slots[k], excess, whitelist, false);
                if (grabbed == 0) {
                    break;
                }
                excess -= grabbed;
                moved += grabbed;
            }
        }
        return moved;
    }

    private static int grabSlot(@Nonnull NetworkRoot root, @Nonnull TransferTarget target, int slot, int amount,
                                @Nullable List<ItemStack> whitelist, boolean voidRest) {
        final ItemStack itemStack = target.getItem(slot);
        if (isEmpty(itemStack) || amount <= 0 || !allowed(itemStack, whitelist)) {
            return 0;
        }

        final int take = Math.min(amount, itemStack.getAmount());
        final ItemStack offer = StackUtils.getAsQuantity(itemStack, take);
        root.addItemStack(offer);
        final int accepted = voidRest ? take : take - offer.getAmount();
        if (accepted <= 0) {
            return 0;
        }

        final int left = itemStack.getAmount() - accepted;
        if (left <= 0) {
            target.setItem(slot, null);
        } else {
            itemStack.setAmount(left);
            target.setItem(slot, itemStack);
        }
        target.markDirty();
        return accepted;
    }

    private static void planAll(@Nonnull TransferTarget target, @Nonnull int[] slots, @Nonnull ItemStack single,
                                @Nonnull int[] plan, int limit, boolean empty, boolean partial) {
        int total = 0;
        for (int k = 0; k < slots.length && total < limit; k++) {
            final ItemStack existing = target.getItem(slots[k]);
            final boolean isEmpty = isEmpty(existing);
            if ((isEmpty && empty) || (!isEmpty && partial)) {
                plan[k] = Math.min(space(target, slots[k], single), limit - total);
                total += plan[k];
            }
        }
    }

    /**
     * @return How many of the item fit into the slot
     */
    private static int space(@Nonnull TransferTarget target, int slot, @Nonnull ItemStack single) {
        final ItemStack existing = target.getItem(slot);
        if (isEmpty(existing)) {
            return single.getMaxStackSize();
        }
        if (!StackUtils.itemsMatch(single, existing)) {
            return 0;
        }
        return Math.max(0, existing.getMaxStackSize() - existing.getAmount());
    }

    private static int countMatching(@Nonnull TransferTarget target, @Nonnull int[] slots, @Nonnull ItemStack single) {
        int count = 0;
        for (int slot : slots) {
            final ItemStack existing = target.getItem(slot);
            if (!isEmpty(existing) && StackUtils.itemsMatch(single, existing)) {
                count += existing.getAmount();
            }
        }
        return count;
    }

    private static boolean allowed(@Nonnull ItemStack itemStack, @Nullable List<ItemStack> whitelist) {
        if (whitelist == null) {
            return true;
        }
        return indexOf(whitelist, itemStack) >= 0;
    }

    private static int indexOf(@Nonnull List<ItemStack> templates, @Nonnull ItemStack itemStack) {
        for (int i = 0; i < templates.size(); i++) {
            if (StackUtils.itemsMatch(templates.get(i), itemStack)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean isEmpty(@Nullable ItemStack itemStack) {
        return itemStack == null || itemStack.getType() == Material.AIR || itemStack.getAmount() <= 0;
    }
}
