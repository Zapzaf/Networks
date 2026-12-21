package io.github.sefiraat.networks.slimefun.network.storage;

import io.github.sefiraat.networks.network.barrel.StorageUnitBarrel;
import io.github.sefiraat.networks.network.stackcaches.BarrelIdentity;
import io.github.sefiraat.networks.utils.Keys;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockPlaceHandler;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.utils.ChestMenuUtils;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A Cargo Storage Unit: holds many item types, a large amount of each. A Network Monitor pointed at it lets the
 * network use it: matching items go in first, and new item types take free type slots before the cells.
 * <p>
 * Its contents live in Slimefun's block data ({@link StorageUnitData}); breaking it keeps them on the item.
 */
public class CargoStorageUnit extends SlimefunItem {

    public static final NamespacedKey CONTENTS_KEY = Keys.newKey("storage_unit_contents");

    public static final int INFO_SLOT = 4;
    public static final int VOID_SLOT = 7;
    public static final int LOCK_SLOT = 8;
    public static final int INPUT_SLOT = 9;
    public static final int DEPOSIT_SLOT = 18;
    public static final int[] DISPLAY_SLOTS = {
        10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43,
        46, 47, 48, 49, 50, 51, 52
    };
    private static final int[] BORDER = {0, 1, 2, 3, 5, 6, 17, 26, 27, 35, 36, 44, 45, 53};

    private static final Map<Location, StorageUnitData> CACHE = new ConcurrentHashMap<>();

    private final StorageUnitTier tier;

    @ParametersAreNonnullByDefault
    public CargoStorageUnit(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe, StorageUnitTier tier) {
        super(itemGroup, item, recipeType, recipe);
        this.tier = tier;
        addItemHandler(
            new BlockTicker() {
                @Override
                public boolean isSynchronized() {
                    return true;
                }

                @Override
                public void tick(Block block, SlimefunItem item, Config config) {
                    onTick(block);
                }
            },
            new BlockBreakHandler(false, false) {
                @Override
                @ParametersAreNonnullByDefault
                public void onPlayerBreak(BlockBreakEvent event, ItemStack item, List<ItemStack> drops) {
                    onBreak(event);
                }
            },
            new BlockPlaceHandler(false) {
                @Override
                public void onPlayerPlace(@Nonnull BlockPlaceEvent event) {
                    restore(event.getBlock().getLocation(), event.getItemInHand());
                }
            }
        );
    }

    @Nonnull
    public StorageUnitTier getTier() {
        return tier;
    }

    // region Data access

    /**
     * The contents of the unit at a location, loaded from the block data the first time.
     */
    @Nullable
    public static StorageUnitData getData(@Nonnull Location location) {
        final StorageUnitData cached = CACHE.get(location);
        if (cached != null) {
            return cached;
        }
        if (!(BlockStorage.check(location) instanceof CargoStorageUnit unit)) {
            return null;
        }
        return CACHE.computeIfAbsent(location, l -> StorageUnitData.load(l, unit.getTier()));
    }

    /**
     * Adds a barrel for every type the unit holds.
     */
    public static void addBarrels(@Nonnull Location location, @Nonnull Set<BarrelIdentity> barrels) {
        final StorageUnitData data = getData(location);
        if (data == null) {
            return;
        }
        for (StorageUnitData.Entry entry : data.getEntries()) {
            barrels.add(new StorageUnitBarrel(location, entry.sample(), entry.amount(), data));
        }
    }

    /**
     * Writes every unit's changes into the block data (the plugin calls it when it shuts down).
     */
    public static void flushAll() {
        for (StorageUnitData data : CACHE.values()) {
            data.flush();
        }
    }

    // endregion

    // region Break, place and upgrade

    /**
     * The item a broken unit drops: with its contents on it, or plain when empty.
     */
    @Nonnull
    public ItemStack createDrop(@Nonnull Location location) {
        final StorageUnitData data = getData(location);
        final ItemStack drop = getItem().clone();
        if (data != null && !data.isEmpty()) {
            writeContents(drop, data);
        }
        return drop;
    }

    private static void writeContents(@Nonnull ItemStack itemStack, @Nonnull StorageUnitData data) {
        final ItemMeta meta = itemStack.getItemMeta();
        meta.getPersistentDataContainer().set(CONTENTS_KEY, PersistentDataType.STRING, data.toText());
        final List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        lore.add("");
        lore.add(Theme.CLICK_INFO + "Holds: " + Theme.PASSIVE + data.getUsedTypes() + " item types, "
            + NumberFormat.getIntegerInstance(Locale.US).format(data.getTotal()) + " items");
        meta.setLore(lore);
        itemStack.setItemMeta(meta);
    }

    @Nullable
    private static String readContents(@Nullable ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) {
            return null;
        }
        return itemStack.getItemMeta().getPersistentDataContainer().get(CONTENTS_KEY, PersistentDataType.STRING);
    }

    /**
     * A placed unit takes over the contents kept on its item.
     */
    public void restore(@Nonnull Location location, @Nullable ItemStack itemStack) {
        final String text = readContents(itemStack);
        CACHE.remove(location);
        if (text == null) {
            return;
        }
        final StorageUnitData data = new StorageUnitData(location, tier);
        data.loadText(text);
        CACHE.put(location, data);
    }

    /**
     * Crafting a unit from another (an upgrade, or the model version) carries the contents over.
     */
    public static void carryOver(@Nonnull ItemStack from, @Nonnull ItemStack to) {
        final String text = readContents(from);
        if (text == null || !(SlimefunItem.getByItem(to) instanceof CargoStorageUnit unit)) {
            return;
        }
        final StorageUnitData data = new StorageUnitData(null, unit.getTier());
        data.loadText(text);
        writeContents(to, data);
    }

    private void onBreak(@Nonnull BlockBreakEvent event) {
        final Location location = event.getBlock().getLocation();
        final BlockMenu menu = BlockStorage.getInventory(location);
        if (menu != null) {
            menu.dropItems(location, INPUT_SLOT);
        }
        final ItemStack drop = createDrop(location);
        CACHE.remove(location);
        if (readContents(drop) != null) {
            event.setDropItems(false);
            location.getWorld().dropItemNaturally(location.clone().add(0.5, 0.5, 0.5), drop);
        }
    }

    // endregion

    // region Ticking and the menu

    private void onTick(@Nonnull Block block) {
        final Location location = block.getLocation();
        final StorageUnitData data = getData(location);
        final BlockMenu menu = BlockStorage.getInventory(block);
        if (data == null || menu == null) {
            return;
        }
        final ItemStack input = menu.getItemInSlot(INPUT_SLOT);
        if (input != null && !input.getType().isAir()) {
            data.deposit(input, true);
        }
        data.flush();
        if (menu.hasViewer()) {
            refresh(menu, data);
        }
    }

    private static void refresh(@Nonnull BlockMenu menu, @Nonnull StorageUnitData data) {
        final NumberFormat format = NumberFormat.getIntegerInstance(Locale.US);
        menu.replaceExistingItem(INFO_SLOT, CustomItemStack.create(Material.CHISELED_BOOKSHELF,
            Theme.CLICK_INFO + "Cargo Storage Unit",
            Theme.PASSIVE + "Item types: " + data.getUsedTypes() + " / " + data.getTypes(),
            Theme.PASSIVE + "Up to " + format.format(data.getMaxEach()) + " of each",
            Theme.PASSIVE + "Total: " + format.format(data.getTotal())));
        menu.replaceExistingItem(LOCK_SLOT, CustomItemStack.create(data.isLocked() ? Material.IRON_BARS : Material.GLASS_PANE,
            Theme.CLICK_INFO + "Content lock: " + (data.isLocked() ? Theme.SUCCESS + "on" : Theme.PASSIVE + "off"),
            Theme.PASSIVE + "When on, a type that runs out",
            Theme.PASSIVE + "keeps its slot."));
        menu.replaceExistingItem(VOID_SLOT, CustomItemStack.create(data.isVoidExcess() ? Material.LAVA_BUCKET : Material.BUCKET,
            Theme.CLICK_INFO + "Void excess: " + (data.isVoidExcess() ? Theme.SUCCESS + "on" : Theme.PASSIVE + "off"),
            Theme.PASSIVE + "When on, items of a full type",
            Theme.PASSIVE + "are destroyed instead of refused."));
        for (int i = 0; i < DISPLAY_SLOTS.length; i++) {
            final int slot = DISPLAY_SLOTS[i];
            if (i >= data.getTypes()) {
                menu.replaceExistingItem(slot, ChestMenuUtils.getBackground());
                continue;
            }
            final ItemStack sample = data.getSample(i);
            if (sample == null) {
                menu.replaceExistingItem(slot, CustomItemStack.create(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                    Theme.PASSIVE + "Empty type slot",
                    Theme.CLICK_INFO + "Click with an item: " + Theme.PASSIVE + "put it in"));
                continue;
            }
            final ItemMeta meta = sample.getItemMeta();
            final List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.add("");
            lore.add(Theme.CLICK_INFO + "Stored: " + Theme.PASSIVE + format.format(data.getAmountAt(i)) + " / " + format.format(data.getMaxEach()));
            lore.add(Theme.CLICK_INFO + "Left click: " + Theme.PASSIVE + "take a stack");
            lore.add(Theme.CLICK_INFO + "Right click: " + Theme.PASSIVE + "take one");
            lore.add(Theme.CLICK_INFO + "Shift click: " + Theme.PASSIVE + "fill your inventory");
            lore.add(Theme.CLICK_INFO + "Click with an item: " + Theme.PASSIVE + "put it in");
            meta.setLore(lore);
            sample.setItemMeta(meta);
            menu.replaceExistingItem(slot, sample);
        }
    }

    /**
     * Gives up to {@code amount} of the item to the player; what does not fit goes back.
     *
     * @return how many the player got
     */
    public static int giveToPlayer(@Nonnull Player player, @Nonnull StorageUnitData data, @Nonnull ItemStack sample, int amount) {
        final ItemStack taken = data.withdraw(sample, amount);
        if (taken == null) {
            return 0;
        }
        final int got = taken.getAmount();
        int back = 0;
        for (ItemStack left : player.getInventory().addItem(taken).values()) {
            back += left.getAmount();
            data.deposit(left, true);
            if (left.getAmount() > 0) {
                player.getWorld().dropItemNaturally(player.getLocation(), left);
            }
        }
        return got - back;
    }

    private static void clickDisplay(@Nonnull Player player, @Nonnull StorageUnitData data, int index, boolean right, boolean shift) {
        final ItemStack cursor = player.getItemOnCursor();
        if (!cursor.getType().isAir()) {
            data.deposit(cursor, true);
            player.setItemOnCursor(cursor.getAmount() > 0 ? cursor : null);
            return;
        }
        final ItemStack sample = data.getSample(index);
        if (sample == null) {
            return;
        }
        if (shift) {
            for (int i = 0; i < 36; i++) {
                if (giveToPlayer(player, data, sample, sample.getMaxStackSize()) < sample.getMaxStackSize()) {
                    break;
                }
            }
        } else {
            giveToPlayer(player, data, sample, right ? 1 : sample.getMaxStackSize());
        }
    }

    /**
     * Puts items from the player's inventory in: of the types already held, or with {@code everything} any type.
     */
    public static void depositInventory(@Nonnull Player player, @Nonnull StorageUnitData data, boolean everything) {
        final ItemStack[] contents = player.getInventory().getStorageContents();
        for (int slot = 0; slot < contents.length; slot++) {
            final ItemStack itemStack = contents[slot];
            if (itemStack == null || itemStack.getType().isAir()) {
                continue;
            }
            if (data.deposit(itemStack, everything) > 0) {
                player.getInventory().setItem(slot, itemStack.getAmount() > 0 ? itemStack : null);
            }
        }
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {
            @Override
            public void init() {
                setSize(54);
                drawBackground(BORDER);
                addItem(INFO_SLOT, ChestMenuUtils.getBackground(), ChestMenuUtils.getEmptyClickHandler());
                addItem(VOID_SLOT, ChestMenuUtils.getBackground(), ChestMenuUtils.getEmptyClickHandler());
                addItem(LOCK_SLOT, ChestMenuUtils.getBackground(), ChestMenuUtils.getEmptyClickHandler());
                addItem(DEPOSIT_SLOT, CustomItemStack.create(Material.HOPPER,
                    Theme.CLICK_INFO + "Put items in",
                    Theme.CLICK_INFO + "Click: " + Theme.PASSIVE + "items of the types held",
                    Theme.CLICK_INFO + "Shift click: " + Theme.PASSIVE + "everything in your inventory"
                ), ChestMenuUtils.getEmptyClickHandler());
                for (int slot : DISPLAY_SLOTS) {
                    addItem(slot, ChestMenuUtils.getBackground(), ChestMenuUtils.getEmptyClickHandler());
                }
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return player.hasPermission("slimefun.inventory.bypass")
                    || (CargoStorageUnit.this.canUse(player, false)
                    && io.github.thebusybiscuit.slimefun4.implementation.Slimefun.getProtectionManager().hasPermission(player, block.getLocation(),
                    io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction.INTERACT_BLOCK));
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return flow == ItemTransportFlow.INSERT ? new int[]{INPUT_SLOT} : new int[0];
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block block) {
                final Location location = block.getLocation();
                menu.addMenuOpeningHandler(player -> {
                    final StorageUnitData data = getData(location);
                    if (data != null) {
                        refresh(menu, data);
                    }
                });
                menu.addMenuClickHandler(LOCK_SLOT, (player, slot, item, action) -> {
                    final StorageUnitData data = getData(location);
                    if (data != null) {
                        data.setLocked(!data.isLocked());
                        refresh(menu, data);
                    }
                    return false;
                });
                menu.addMenuClickHandler(VOID_SLOT, (player, slot, item, action) -> {
                    final StorageUnitData data = getData(location);
                    if (data != null) {
                        data.setVoidExcess(!data.isVoidExcess());
                        refresh(menu, data);
                    }
                    return false;
                });
                menu.addMenuClickHandler(DEPOSIT_SLOT, (player, slot, item, action) -> {
                    final StorageUnitData data = getData(location);
                    if (data != null) {
                        depositInventory(player, data, action.isShiftClicked());
                        refresh(menu, data);
                    }
                    return false;
                });
                for (int i = 0; i < DISPLAY_SLOTS.length; i++) {
                    final int index = i;
                    menu.addMenuClickHandler(DISPLAY_SLOTS[i], (player, slot, item, action) -> {
                        final StorageUnitData data = getData(location);
                        if (data != null && index < data.getTypes()) {
                            clickDisplay(player, data, index, action.isRightClicked(), action.isShiftClicked());
                            refresh(menu, data);
                        }
                        return false;
                    });
                }
            }
        };
    }

    // endregion
}
