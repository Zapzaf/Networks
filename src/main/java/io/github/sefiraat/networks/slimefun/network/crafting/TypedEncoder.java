package io.github.sefiraat.networks.slimefun.network.crafting;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.slimefun.network.NetworkObject;
import io.github.sefiraat.networks.utils.StackUtils;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;

/**
 * Encodes one machine's recipes onto blank blueprints of that machine. Lay the recipe out as in the machine
 * (for shapeless machines, any slots with at least the recipe's amounts), put a blank blueprint in, click encode.
 * Uses one of each ingredient stack and network power, like the Network Recipe Encoder.
 */
public class TypedEncoder extends NetworkObject {

    private static final int[] BACKGROUND = {
        0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 15, 17, 18, 20, 24, 25, 26, 27, 28, 29, 33, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44
    };
    private static final int[] RECIPE_SLOTS = {12, 13, 14, 21, 22, 23, 30, 31, 32};
    private static final int[] BLUEPRINT_BACK = {10, 28};
    private static final int BLANK_BLUEPRINT_SLOT = 19;
    private static final int ENCODE_SLOT = 16;
    private static final int OUTPUT_SLOT = 34;
    public static final int CHARGE_COST = 20000;

    private final RecipeKind kind;

    @ParametersAreNonnullByDefault
    public TypedEncoder(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe, RecipeKind kind) {
        super(itemGroup, item, recipeType, recipe, NodeType.ENCODER);
        this.kind = kind;
        for (int recipeSlot : RECIPE_SLOTS) {
            this.getSlotsToDrop().add(recipeSlot);
        }
        this.getSlotsToDrop().add(BLANK_BLUEPRINT_SLOT);
        this.getSlotsToDrop().add(OUTPUT_SLOT);
    }

    @Nonnull
    public RecipeKind getKind() {
        return kind;
    }

    @Override
    public void postRegister() {
        final ItemStack blueprintBack = CustomItemStack.create(Material.BLUE_STAINED_GLASS_PANE,
            Theme.PASSIVE + "Blank " + kind.getDisplayName() + " Blueprint");
        final ItemStack encodeStack = CustomItemStack.create(Material.BLUE_STAINED_GLASS_PANE,
            Theme.CLICK_INFO + "Click to encode",
            Theme.PASSIVE + "Lay out a " + kind.getDisplayName() + " recipe",
            Theme.PASSIVE + (kind.isShaped() ? "exactly as in the machine." : "in any slots, with at least its amounts."),
            Theme.PASSIVE + "Costs " + CHARGE_COST + " network power.");
        new BlockMenuPreset(this.getId(), this.getItemName()) {
            @Override
            public void init() {
                drawBackground(BACKGROUND);
                drawBackground(blueprintBack, BLUEPRINT_BACK);
                addItem(ENCODE_SLOT, encodeStack, (player, i, itemStack, clickAction) -> false);
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block b) {
                menu.addMenuClickHandler(ENCODE_SLOT, (player, i, itemStack, clickAction) -> {
                    tryEncode(player, menu);
                    return false;
                });
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return TypedEncoder.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK);
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }

    /**
     * @return a message on failure, null on success
     */
    public String encode(@Nonnull BlockMenu blockMenu) {
        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(blockMenu.getLocation());
        if (definition == null || definition.getNode() == null) {
            return "Not connected to a network.";
        }
        final NetworkRoot root = definition.getNode().getRoot();
        if (root.getRootPower() < CHARGE_COST) {
            return "Not enough Network power to fulfill this task.";
        }
        final ItemStack outputStack = blockMenu.getItemInSlot(OUTPUT_SLOT);
        if (outputStack != null && outputStack.getType() != Material.AIR) {
            return "The output slot must be empty.";
        }
        final ItemStack blueprint = blockMenu.getItemInSlot(BLANK_BLUEPRINT_SLOT);
        if (!(SlimefunItem.getByItem(blueprint) instanceof TypedBlueprint typed) || typed.getKind() != kind
            || blueprint.getItemMeta().getPersistentDataContainer().has(TypedBlueprint.DATA_KEY)) {
            return "You need to provide a blank " + kind.getDisplayName() + " Blueprint.";
        }

        final ItemStack[] grid = new ItemStack[RECIPE_SLOTS.length];
        for (int i = 0; i < RECIPE_SLOTS.length; i++) {
            grid[i] = blockMenu.getItemInSlot(RECIPE_SLOTS[i]);
        }
        final RecipeKind.MachineRecipe recipe = kind.match(grid);
        if (recipe == null) {
            return "Doesn't look like this is a valid " + kind.getDisplayName() + " recipe.";
        }

        final ItemStack encoded = StackUtils.getAsQuantity(blueprint, 1);
        TypedBlueprint.write(encoded, kind, recipe);
        blueprint.setAmount(blueprint.getAmount() - 1);
        final List<Integer> used = new ArrayList<>();
        for (int i = 0; i < RECIPE_SLOTS.length; i++) {
            if (grid[i] != null && grid[i].getType() != Material.AIR) {
                used.add(RECIPE_SLOTS[i]);
            }
        }
        for (int slot : used) {
            blockMenu.consumeItem(slot, 1);
        }
        blockMenu.pushItem(encoded, OUTPUT_SLOT);
        root.removeRootPower(CHARGE_COST);
        return null;
    }

    private void tryEncode(@Nonnull Player player, @Nonnull BlockMenu blockMenu) {
        final String problem = encode(blockMenu);
        if (problem != null) {
            player.sendMessage(Theme.WARNING + problem);
        }
    }
}
