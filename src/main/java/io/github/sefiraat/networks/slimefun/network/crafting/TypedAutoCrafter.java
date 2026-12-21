package io.github.sefiraat.networks.slimefun.network.crafting;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.network.SupportedRecipes;
import io.github.sefiraat.networks.network.stackcaches.BlueprintInstance;
import io.github.sefiraat.networks.network.stackcaches.ItemRequest;
import io.github.sefiraat.networks.slimefun.network.NetworkObject;
import io.github.sefiraat.networks.slimefun.tools.CraftingBlueprint;
import io.github.sefiraat.networks.utils.Keys;
import io.github.sefiraat.networks.utils.StackUtils;
import io.github.sefiraat.networks.utils.Theme;
import io.github.sefiraat.networks.utils.datatypes.DataTypeMethods;
import io.github.sefiraat.networks.utils.datatypes.PersistentCraftingBlueprintType;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Crafts the recipe on its blueprint with items from the network, like the Network Auto Crafter, for one
 * machine's recipes. Blueprints are checked against that machine's real recipes before use.
 * <ul>
 *     <li>Withholding: keeps the output in its output slot for cargo to take.</li>
 *     <li>Advanced: crafts as many times per cycle as there are blueprints in the stack (up to 64),
 *     stopping when the output slot is full.</li>
 * </ul>
 * A null kind means crafting table recipes, read from the Network Crafting Blueprint.
 */
public class TypedAutoCrafter extends NetworkObject {

    private static final int[] BACKGROUND_SLOTS = {3, 4, 5, 12, 13, 14, 21, 22, 23};
    private static final int[] BLUEPRINT_BACKGROUND = {0, 1, 2, 9, 11, 18, 19, 20};
    private static final int[] OUTPUT_BACKGROUND = {6, 7, 8, 15, 17, 24, 25, 26};
    public static final int BLUEPRINT_SLOT = 10;
    public static final int OUTPUT_SLOT = 16;

    private static final ItemStack OUTPUT_BACKGROUND_STACK = CustomItemStack.create(
        Material.GREEN_STAINED_GLASS_PANE, Theme.PASSIVE + "Output"
    );

    /**
     * A checked recipe for the blueprint currently in a crafter.
     */
    private record Loaded(@Nonnull ItemStack blueprintKey, @Nonnull ItemStack[] inputs, @Nonnull ItemStack output) {
    }

    private static final Map<Location, Loaded> LOADED = new ConcurrentHashMap<>();

    @Nullable
    private final RecipeKind kind;
    private final int chargePerCraft;
    private final boolean withholding;
    private final boolean advanced;

    @ParametersAreNonnullByDefault
    public TypedAutoCrafter(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe,
                            @Nullable RecipeKind kind, int chargePerCraft, boolean withholding, boolean advanced) {
        super(itemGroup, item, recipeType, recipe, NodeType.CRAFTER);
        this.kind = kind;
        this.chargePerCraft = chargePerCraft;
        this.withholding = withholding;
        this.advanced = advanced;
        this.getSlotsToDrop().add(BLUEPRINT_SLOT);
        this.getSlotsToDrop().add(OUTPUT_SLOT);

        addItemHandler(new BlockTicker() {
            @Override
            public boolean isSynchronized() {
                return false;
            }

            @Override
            public void tick(Block block, SlimefunItem slimefunItem, Config config) {
                final BlockMenu blockMenu = BlockStorage.getInventory(block);
                if (blockMenu != null) {
                    addToRegistry(block);
                    cycle(blockMenu);
                }
            }
        });
    }

    @Nullable
    public RecipeKind getKind() {
        return kind;
    }

    public boolean isAdvanced() {
        return advanced;
    }

    public boolean isWithholding() {
        return withholding;
    }

    /**
     * The output of the checked blueprint in this crafter, if any (for the Crafter Manager).
     */
    @Nullable
    public static ItemStack getLoadedOutput(@Nonnull Location location) {
        final Loaded loaded = LOADED.get(location);
        return loaded == null ? null : loaded.output().clone();
    }

    /**
     * One crafting cycle: a single craft, or up to the blueprint stack size for advanced crafters.
     *
     * @return the number of crafts made
     */
    public int cycle(@Nonnull BlockMenu blockMenu) {
        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(blockMenu.getLocation());
        if (definition == null || definition.getNode() == null) {
            return 0;
        }
        final NetworkRoot root = definition.getNode().getRoot();

        if (!withholding) {
            flush(blockMenu, root);
        }

        final ItemStack blueprint = blockMenu.getItemInSlot(BLUEPRINT_SLOT);
        if (blueprint == null || blueprint.getType() == Material.AIR) {
            LOADED.remove(blockMenu.getLocation());
            return 0;
        }
        final Loaded loaded = load(blockMenu.getLocation(), blueprint);
        if (loaded == null) {
            return 0;
        }

        final int times = advanced ? Math.max(1, Math.min(64, blueprint.getAmount())) : 1;
        int made = 0;
        for (int i = 0; i < times; i++) {
            if (root.getRootPower() < chargePerCraft || !blockMenu.fits(loaded.output(), OUTPUT_SLOT)) {
                break;
            }
            if (!craft(blockMenu, root, loaded)) {
                break;
            }
            root.removeRootPower(chargePerCraft);
            made++;
            if (!withholding) {
                flush(blockMenu, root);
            }
        }
        return made;
    }

    private static void flush(@Nonnull BlockMenu blockMenu, @Nonnull NetworkRoot root) {
        final ItemStack stored = blockMenu.getItemInSlot(OUTPUT_SLOT);
        if (stored != null && stored.getType() != Material.AIR) {
            root.addItemStack(stored);
        }
    }

    private static boolean craft(@Nonnull BlockMenu blockMenu, @Nonnull NetworkRoot root, @Nonnull Loaded loaded) {
        // Merge the inputs, then make sure the network has all of them before taking any
        final List<ItemStack> needed = new ArrayList<>();
        for (ItemStack input : loaded.inputs()) {
            if (input == null) {
                continue;
            }
            boolean merged = false;
            for (ItemStack need : needed) {
                if (StackUtils.itemsMatch(StackUtils.getAsQuantity(need, 1), StackUtils.getAsQuantity(input, 1))) {
                    need.setAmount(need.getAmount() + input.getAmount());
                    merged = true;
                    break;
                }
            }
            if (!merged) {
                needed.add(input.clone());
            }
        }
        for (ItemStack need : needed) {
            if (!root.contains(new ItemRequest(StackUtils.getAsQuantity(need, 1), need.getAmount()))) {
                return false;
            }
        }
        final List<ItemStack> taken = new ArrayList<>();
        for (ItemStack need : needed) {
            final ItemStack got = root.getItemStack(new ItemRequest(StackUtils.getAsQuantity(need, 1), need.getAmount()));
            if (got != null) {
                taken.add(got);
            }
            if (got == null || got.getAmount() < need.getAmount()) {
                for (ItemStack back : taken) {
                    root.addItemStack(back);
                }
                return false;
            }
        }
        blockMenu.pushItem(loaded.output().clone(), OUTPUT_SLOT);
        return true;
    }

    /**
     * Reads and checks the blueprint, reusing the last result while the blueprint is unchanged.
     */
    @Nullable
    private Loaded load(@Nonnull Location location, @Nonnull ItemStack blueprint) {
        final ItemStack key = StackUtils.getAsQuantity(blueprint, 1);
        final Loaded cached = LOADED.get(location);
        if (cached != null && cached.blueprintKey().isSimilar(key)) {
            return cached;
        }
        LOADED.remove(location);

        final Loaded loaded = kind == null ? loadCrafting(key, location.getWorld()) : loadTyped(key);
        if (loaded != null) {
            LOADED.put(location.clone(), loaded);
        }
        return loaded;
    }

    @Nullable
    private Loaded loadTyped(@Nonnull ItemStack key) {
        final RecipeKind.MachineRecipe recipe = TypedBlueprint.read(key, kind);
        if (recipe == null || !kind.isValid(recipe.inputs(), recipe.output())) {
            return null;
        }
        return new Loaded(key, recipe.inputs(), recipe.output());
    }

    @Nullable
    private static Loaded loadCrafting(@Nonnull ItemStack key, @Nullable World world) {
        if (!(SlimefunItem.getByItem(key) instanceof CraftingBlueprint)) {
            return null;
        }
        final Optional<BlueprintInstance> optional = DataTypeMethods.getOptionalCustom(
            key.getItemMeta(), Keys.BLUEPRINT_INSTANCE, PersistentCraftingBlueprintType.TYPE);
        if (optional.isEmpty()) {
            return null;
        }
        final BlueprintInstance instance = optional.get();
        final ItemStack[] inputs = new ItemStack[9];
        for (int i = 0; i < 9 && i < instance.getRecipeItems().length; i++) {
            final ItemStack item = instance.getRecipeItems()[i];
            inputs[i] = item == null ? null : StackUtils.getAsQuantity(item, 1);
        }
        ItemStack output = null;
        for (Map.Entry<ItemStack[], ItemStack> entry : SupportedRecipes.getRecipes().entrySet()) {
            if (SupportedRecipes.testRecipe(inputs, entry.getKey())) {
                output = entry.getValue().clone();
                break;
            }
        }
        if (output == null && world != null) {
            instance.generateVanillaRecipe(world);
            if (instance.getRecipe() != null) {
                output = instance.getRecipe().getResult().clone();
            }
        }
        if (output == null || output.getType() == Material.AIR) {
            return null;
        }
        return new Loaded(key, inputs, output);
    }

    @Override
    public void postRegister() {
        final String name = kind == null ? "Crafting" : kind.getDisplayName();
        final ItemStack blueprintBackground = CustomItemStack.create(Material.BLUE_STAINED_GLASS_PANE,
            Theme.PASSIVE + (kind == null ? "Crafting Blueprint" : name + " Blueprint"),
            advanced ? Theme.PASSIVE + "Stack blueprints: one craft per blueprint each cycle" : Theme.PASSIVE + "One craft each cycle");
        new BlockMenuPreset(this.getId(), this.getItemName()) {
            @Override
            public void init() {
                drawBackground(BACKGROUND_SLOTS);
                drawBackground(blueprintBackground, BLUEPRINT_BACKGROUND);
                drawBackground(OUTPUT_BACKGROUND_STACK, OUTPUT_BACKGROUND);
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return TypedAutoCrafter.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK);
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                if (withholding && flow == ItemTransportFlow.WITHDRAW) {
                    return new int[]{OUTPUT_SLOT};
                }
                return new int[0];
            }
        };
    }
}
