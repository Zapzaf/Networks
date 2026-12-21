package io.github.sefiraat.networks.slimefun.network.expansion;

import io.github.sefiraat.networks.utils.StackUtils;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import io.github.thebusybiscuit.slimefun4.utils.ChestMenuUtils;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.inventory.DirtyChestMenu;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;

/**
 * The Dual Machine: nine columns, each with a template slot (top), an input slot and an output slot.
 * Items are moved from input to output only in batches of exactly the template's amount, so a machine
 * fed from the output always gets complete batches. Cargo can insert into an input only if it matches
 * that column's template, and can take only from the outputs.
 */
public class DualMachine extends SlimefunItem {

    public static final int[] TEMPLATE_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};
    public static final int[] INPUT_SLOTS = {18, 19, 20, 21, 22, 23, 24, 25, 26};
    public static final int[] OUTPUT_SLOTS = {36, 37, 38, 39, 40, 41, 42, 43, 44};
    private static final int[] TEMPLATE_SPLIT = {9, 10, 11, 12, 13, 14, 15, 16};
    private static final int[] INPUT_SPLIT = {27, 28, 29, 30, 31, 32, 33, 34};
    private static final int[] BACKGROUND = {17, 35};

    private static final ItemStack TEMPLATE_SPLIT_ICON = CustomItemStack.create(
        Material.BLUE_STAINED_GLASS_PANE, Theme.PASSIVE + "↑ Templates  ↓ Inputs",
        Theme.PASSIVE + "Each column moves its template's",
        Theme.PASSIVE + "amount from input to output at once."
    );
    private static final ItemStack INPUT_SPLIT_ICON = CustomItemStack.create(
        Material.ORANGE_STAINED_GLASS_PANE, Theme.PASSIVE + "↑ Inputs  ↓ Outputs"
    );

    @ParametersAreNonnullByDefault
    public DualMachine(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    @Override
    public void preRegister() {
        addItemHandler(
            new BlockTicker() {
                @Override
                public boolean isSynchronized() {
                    return true;
                }

                @Override
                public void tick(Block block, SlimefunItem item, Config data) {
                    final BlockMenu menu = BlockStorage.getInventory(block);
                    if (menu != null) {
                        process(menu);
                    }
                }
            },
            new BlockBreakHandler(false, false) {
                @Override
                @ParametersAreNonnullByDefault
                public void onPlayerBreak(BlockBreakEvent event, ItemStack item, List<ItemStack> drops) {
                    final Location location = event.getBlock().getLocation();
                    final BlockMenu menu = BlockStorage.getInventory(location);
                    if (menu != null) {
                        menu.dropItems(location, TEMPLATE_SLOTS);
                        menu.dropItems(location, INPUT_SLOTS);
                        menu.dropItems(location, OUTPUT_SLOTS);
                    }
                }
            }
        );
    }

    /**
     * Moves one batch per column when the input holds at least a full batch and the output has room.
     */
    public static void process(@Nonnull BlockMenu menu) {
        for (int i = 0; i < TEMPLATE_SLOTS.length; i++) {
            final ItemStack template = menu.getItemInSlot(TEMPLATE_SLOTS[i]);
            final ItemStack input = menu.getItemInSlot(INPUT_SLOTS[i]);
            if (template == null || template.getType().isAir() || input == null || input.getType().isAir()) {
                continue;
            }
            final int batch = template.getAmount();
            if (input.getAmount() < batch || !StackUtils.itemsMatch(template, input)) {
                continue;
            }
            final ItemStack moving = StackUtils.getAsQuantity(input, batch);
            if (!menu.fits(moving, OUTPUT_SLOTS[i])) {
                continue;
            }
            menu.consumeItem(INPUT_SLOTS[i], batch);
            menu.pushItem(moving, OUTPUT_SLOTS[i]);
        }
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {
            @Override
            public void init() {
                setSize(45);
                drawBackground(BACKGROUND);
                for (int slot : TEMPLATE_SPLIT) {
                    addItem(slot, TEMPLATE_SPLIT_ICON, ChestMenuUtils.getEmptyClickHandler());
                }
                for (int slot : INPUT_SPLIT) {
                    addItem(slot, INPUT_SPLIT_ICON, ChestMenuUtils.getEmptyClickHandler());
                }
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return player.hasPermission("slimefun.inventory.bypass")
                    || (DualMachine.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK));
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return flow == ItemTransportFlow.WITHDRAW ? OUTPUT_SLOTS : new int[0];
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(DirtyChestMenu menu, ItemTransportFlow flow, ItemStack incoming) {
                if (flow == ItemTransportFlow.WITHDRAW) {
                    return OUTPUT_SLOTS;
                }
                if (incoming == null || incoming.getType().isAir()) {
                    return new int[0];
                }
                final List<Integer> matched = new ArrayList<>();
                for (int i = 0; i < TEMPLATE_SLOTS.length; i++) {
                    if (StackUtils.itemsMatch(menu.getItemInSlot(TEMPLATE_SLOTS[i]), incoming)) {
                        matched.add(INPUT_SLOTS[i]);
                    }
                }
                return matched.stream().mapToInt(Integer::intValue).toArray();
            }
        };
    }
}
