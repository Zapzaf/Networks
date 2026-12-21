package io.github.sefiraat.networks.slimefun.network.transfer;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.slimefun.network.NetworkDirectional;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.attributes.RecipeDisplayItem;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import me.mrCookieSlime.CSCoreLibPlugin.general.Inventory.ClickAction;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The transfer machines from NetworksExpansion: pushers, grabbers and two-way transfers that work on
 * the machine they face, or (line transfers) on every machine in a row in that direction.
 * <p>
 * Basic machines move up to 64 items per action into the first free slot. Advanced machines add an
 * amount setting (up to 3456) and a choice of {@link TransportMode}.
 */
public class TransferMachine extends NetworkDirectional implements RecipeDisplayItem {

    public static final String LIMIT_KEY = "transport_limit";
    public static final String MODE_KEY = "transport_mode";

    public static final int BASIC_LIMIT = 64;
    public static final int ADVANCED_LIMIT = 3456;
    /** Like the Network Pusher family, at most four templates are tried per tick; more rotate. */
    private static final int MAX_TEMPLATES_PER_TICK = 4;
    /** How long a protection check for a target block is trusted. */
    private static final long PERMISSION_CACHE_MILLIS = 30_000L;

    private static final ItemStack PUSH_TEMPLATE_BACKGROUND = CustomItemStack.create(
        Material.BLUE_STAINED_GLASS_PANE, Theme.PASSIVE + "Push items matching template"
    );
    private static final ItemStack WHITELIST_BACKGROUND = CustomItemStack.create(
        Material.GREEN_STAINED_GLASS_PANE, Theme.PASSIVE + "Grab only items matching these"
    );

    private static final Map<Location, Integer> TEMPLATE_CURSORS = new ConcurrentHashMap<>();
    private static final Map<Location, Integer> LINE_CURSORS = new ConcurrentHashMap<>();
    private static final Map<Location, Map<Location, Long>> ALLOWED_TARGETS = new ConcurrentHashMap<>();

    private final Spec spec;

    /**
     * @param layout       Rows of the menu: B background, T template background, t template, n s e w u d directions,
     *                     p minus, q amount, r plus, o transport mode
     * @param push         Pushes items from the network into the targets
     * @param grab         Grabs items from the targets into the network
     * @param vanilla      Works on vanilla containers instead of Slimefun machines
     * @param advanced     Has the amount and transport mode buttons
     * @param whitelist    The templates are a whitelist for grabbing, not items to push
     * @param maxDistance  How many blocks along the line it reaches; 1 is only the facing block
     * @param targetBudget How many machines of the line are handled each tick; 0 is all of them
     * @param power        Network power used for each push or grab action
     */
    public record Spec(@Nonnull String[] layout, boolean push, boolean grab, boolean vanilla, boolean advanced,
                       boolean whitelist, int maxDistance, int targetBudget, int power) {

        int[] select(char c) {
            final List<Integer> list = new ArrayList<>();
            for (int row = 0; row < layout.length; row++) {
                for (int column = 0; column < layout[row].length(); column++) {
                    if (layout[row].charAt(column) == c) {
                        list.add(row * 9 + column);
                    }
                }
            }
            return list.stream().mapToInt(Integer::intValue).toArray();
        }

        int select1(char c) {
            final int[] slots = select(c);
            return slots.length == 0 ? -1 : slots[0];
        }

        int size() {
            return layout.length * 9;
        }

        int maxLimit() {
            return advanced ? ADVANCED_LIMIT : BASIC_LIMIT;
        }
    }

    private final int[] backgroundSlots;
    private final int[] templateBackgroundSlots;
    private final int[] templateSlots;
    private final int northSlot;
    private final int southSlot;
    private final int eastSlot;
    private final int westSlot;
    private final int upSlot;
    private final int downSlot;
    private final int minusSlot;
    private final int amountSlot;
    private final int plusSlot;
    private final int modeSlot;

    public TransferMachine(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe, @Nonnull Spec spec) {
        super(itemGroup, item, recipeType, recipe, spec.push() ? NodeType.PUSHER : NodeType.GRABBER);
        this.spec = spec;
        this.backgroundSlots = spec.select('B');
        this.templateBackgroundSlots = spec.select('T');
        this.templateSlots = spec.select('t');
        this.northSlot = spec.select1('n');
        this.southSlot = spec.select1('s');
        this.eastSlot = spec.select1('e');
        this.westSlot = spec.select1('w');
        this.upSlot = spec.select1('u');
        this.downSlot = spec.select1('d');
        this.minusSlot = spec.select1('p');
        this.amountSlot = spec.select1('q');
        this.plusSlot = spec.select1('r');
        this.modeSlot = spec.select1('o');

        for (int slot : templateSlots) {
            this.getSlotsToDrop().add(slot);
        }
    }

    @Nonnull
    public Spec getSpec() {
        return spec;
    }

    @Override
    public boolean runSync() {
        // Vanilla inventories may only be touched on the main thread
        return spec.vanilla();
    }

    @Override
    protected void onTick(@Nullable BlockMenu blockMenu, @Nonnull Block block) {
        super.onTick(blockMenu, block);
        if (blockMenu == null) {
            return;
        }

        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(blockMenu.getLocation());
        if (definition == null || definition.getNode() == null) {
            return;
        }

        final BlockFace direction = getCurrentDirection(blockMenu);
        if (direction == BlockFace.SELF) {
            return;
        }

        final NetworkRoot root = definition.getNode().getRoot();
        final Location location = blockMenu.getLocation();
        final List<TransferTarget> targets = findTargets(block, direction);
        if (targets.isEmpty()) {
            return;
        }

        final TransportMode mode = getMode(location);
        final int limit = getLimit(location);
        int moved = 0;

        if (spec.push() && !spec.whitelist() && hasPower(root)) {
            final ItemStack[] templates = collectTemplates(blockMenu);
            if (templates != null) {
                for (TransferTarget target : targets) {
                    moved += TransferLogic.push(root, target, templates, mode, limit, location);
                }
                usePower(root);
            }
        }

        if (spec.grab() && hasPower(root)) {
            final List<ItemStack> whitelist = spec.whitelist() ? collectWhitelist(blockMenu) : null;
            if (whitelist == null || !whitelist.isEmpty()) {
                for (TransferTarget target : targets) {
                    moved += TransferLogic.grab(root, target, mode, limit, whitelist);
                }
                usePower(root);
            }
        }

        if (moved > 0 && root.isDisplayParticles()) {
            showParticle(location, direction);
        }
    }

    private boolean hasPower(@Nonnull NetworkRoot root) {
        return spec.power() <= 0 || root.getRootPower() >= spec.power();
    }

    private void usePower(@Nonnull NetworkRoot root) {
        if (spec.power() > 0) {
            root.removeRootPower(spec.power());
        }
    }

    /**
     * Collects the machines along the line, stopping at the first block that is not one. Line transfers
     * with a budget handle that many each tick and continue where they left off the next tick.
     */
    @Nonnull
    private List<TransferTarget> findTargets(@Nonnull Block block, @Nonnull BlockFace direction) {
        final List<TransferTarget> targets = new ArrayList<>();
        final Location location = block.getLocation();
        final int budget = spec.targetBudget() <= 0 ? spec.maxDistance() : spec.targetBudget();
        final int start = spec.targetBudget() <= 0 ? 0 : LINE_CURSORS.getOrDefault(location, 0);
        int next = 0;

        for (int i = start; i < spec.maxDistance(); i++) {
            final Block targetBlock = block.getRelative(direction, i + 1);
            final TransferTarget target = spec.vanilla()
                ? TransferTarget.ofVanilla(targetBlock)
                : TransferTarget.ofSlimefun(targetBlock.getLocation());
            if (target == null || !canAccess(location, targetBlock)) {
                break;
            }
            targets.add(target);
            if (targets.size() >= budget) {
                next = i + 1 >= spec.maxDistance() ? 0 : i + 1;
                break;
            }
        }

        if (spec.targetBudget() > 0) {
            if (next == 0) {
                LINE_CURSORS.remove(location);
            } else {
                LINE_CURSORS.put(location.clone(), next);
            }
        }
        return targets;
    }

    /**
     * Whether the player who placed this machine may use the target block. Results are kept for a while,
     * because line transfers check up to 64 blocks every tick.
     */
    private boolean canAccess(@Nonnull Location machine, @Nonnull Block target) {
        final Map<Location, Long> allowed = ALLOWED_TARGETS.computeIfAbsent(machine.clone(), k -> new ConcurrentHashMap<>());
        final Long until = allowed.get(target.getLocation());
        final long now = System.currentTimeMillis();
        if (until != null && until > now) {
            return true;
        }

        final String owner = BlockStorage.getLocationInfo(machine, OWNER_KEY);
        if (owner == null) {
            return false;
        }
        final OfflinePlayer player;
        try {
            player = Bukkit.getOfflinePlayer(UUID.fromString(owner));
        } catch (IllegalArgumentException e) {
            return false;
        }
        if (!Slimefun.getProtectionManager().hasPermission(player, target, Interaction.INTERACT_BLOCK)) {
            allowed.remove(target.getLocation());
            return false;
        }
        allowed.put(target.getLocation(), now + PERMISSION_CACHE_MILLIS);
        return true;
    }

    /**
     * @return The templates by slot (empty slots null, so P2P keeps slot numbers), or null if there are none
     */
    @Nullable
    private ItemStack[] collectTemplates(@Nonnull BlockMenu blockMenu) {
        final ItemStack[] templates = new ItemStack[templateSlots.length];
        final List<Integer> active = new ArrayList<>();
        for (int i = 0; i < templateSlots.length; i++) {
            final ItemStack template = blockMenu.getItemInSlot(templateSlots[i]);
            if (template != null && template.getType() != Material.AIR) {
                templates[i] = template;
                active.add(i);
            }
        }

        if (active.isEmpty()) {
            return null;
        }
        if (active.size() <= MAX_TEMPLATES_PER_TICK) {
            return templates;
        }

        // Rotate through the templates four at a time, keeping slot numbers
        final Location location = blockMenu.getLocation();
        final int start = Math.floorMod(TEMPLATE_CURSORS.getOrDefault(location, 0), active.size());
        final ItemStack[] scheduled = new ItemStack[templateSlots.length];
        for (int offset = 0; offset < MAX_TEMPLATES_PER_TICK; offset++) {
            final int index = active.get((start + offset) % active.size());
            scheduled[index] = templates[index];
        }
        TEMPLATE_CURSORS.put(location.clone(), (start + MAX_TEMPLATES_PER_TICK) % active.size());
        return scheduled;
    }

    @Nonnull
    private List<ItemStack> collectWhitelist(@Nonnull BlockMenu blockMenu) {
        final List<ItemStack> whitelist = new ArrayList<>();
        for (int slot : templateSlots) {
            final ItemStack template = blockMenu.getItemInSlot(slot);
            if (template != null && template.getType() != Material.AIR) {
                whitelist.add(template);
            }
        }
        return whitelist;
    }

    @Nonnull
    public TransportMode getMode(@Nonnull Location location) {
        if (!spec.advanced()) {
            return TransportMode.FIRST_STOP;
        }
        return TransportMode.parse(BlockStorage.getLocationInfo(location, MODE_KEY), TransportMode.FIRST_STOP);
    }

    public int getLimit(@Nonnull Location location) {
        final String value = BlockStorage.getLocationInfo(location, LIMIT_KEY);
        if (value == null) {
            return spec.maxLimit();
        }
        try {
            return Math.max(1, Math.min(spec.maxLimit(), Integer.parseInt(value)));
        } catch (NumberFormatException e) {
            return spec.maxLimit();
        }
    }

    private void setLimit(@Nonnull BlockMenu menu, int limit) {
        BlockStorage.addBlockInfo(menu.getLocation(), LIMIT_KEY, String.valueOf(Math.max(1, Math.min(spec.maxLimit(), limit))));
        updateIcons(menu);
    }

    private void setMode(@Nonnull BlockMenu menu, @Nonnull TransportMode mode) {
        BlockStorage.addBlockInfo(menu.getLocation(), MODE_KEY, mode.name());
        updateIcons(menu);
    }

    private void updateIcons(@Nonnull BlockMenu menu) {
        if (!spec.advanced()) {
            return;
        }
        final Location location = menu.getLocation();
        if (amountSlot >= 0) {
            menu.replaceExistingItem(amountSlot, CustomItemStack.create(
                Material.PAPER,
                Theme.CLICK_INFO + "Amount: " + Theme.PASSIVE + getLimit(location),
                Theme.PASSIVE + "The most items moved per action (max " + spec.maxLimit() + ")."
            ));
        }
        if (modeSlot >= 0) {
            final TransportMode mode = getMode(location);
            menu.replaceExistingItem(modeSlot, CustomItemStack.create(
                Material.COMPARATOR,
                Theme.CLICK_INFO + "Mode: " + Theme.PASSIVE + mode.getDisplayName(),
                Theme.PASSIVE + mode.getDescription(),
                "",
                Theme.CLICK_INFO + "Left Click: " + Theme.PASSIVE + "Next mode",
                Theme.CLICK_INFO + "Right Click: " + Theme.PASSIVE + "Previous mode"
            ));
        }
    }

    private boolean changeLimit(@Nonnull BlockMenu menu, @Nonnull ClickAction action, int sign) {
        final int step = action.isShiftClicked() ? 64 : action.isRightClicked() ? 8 : 1;
        setLimit(menu, getLimit(menu.getLocation()) + sign * step);
        return false;
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {

            @Override
            public void init() {
                setSize(spec.size());
                drawBackground(backgroundSlots);
                if (templateBackgroundSlots.length > 0) {
                    drawBackground(spec.whitelist() ? WHITELIST_BACKGROUND : PUSH_TEMPLATE_BACKGROUND, templateBackgroundSlots);
                }

                addItem(northSlot, getDirectionalSlotPane(BlockFace.NORTH, Material.AIR, false), (p, s, i, a) -> false);
                addItem(southSlot, getDirectionalSlotPane(BlockFace.SOUTH, Material.AIR, false), (p, s, i, a) -> false);
                addItem(eastSlot, getDirectionalSlotPane(BlockFace.EAST, Material.AIR, false), (p, s, i, a) -> false);
                addItem(westSlot, getDirectionalSlotPane(BlockFace.WEST, Material.AIR, false), (p, s, i, a) -> false);
                addItem(upSlot, getDirectionalSlotPane(BlockFace.UP, Material.AIR, false), (p, s, i, a) -> false);
                addItem(downSlot, getDirectionalSlotPane(BlockFace.DOWN, Material.AIR, false), (p, s, i, a) -> false);

                if (spec.advanced()) {
                    addItem(minusSlot, CustomItemStack.create(Material.RED_CONCRETE, Theme.CLICK_INFO + "Decrease Amount",
                        Theme.PASSIVE + "Left Click: -1, Right Click: -8, Shift Click: -64"), (p, s, i, a) -> false);
                    addItem(plusSlot, CustomItemStack.create(Material.LIME_CONCRETE, Theme.CLICK_INFO + "Increase Amount",
                        Theme.PASSIVE + "Left Click: +1, Right Click: +8, Shift Click: +64"), (p, s, i, a) -> false);
                    addItem(amountSlot, CustomItemStack.create(Material.PAPER, Theme.CLICK_INFO + "Amount"), (p, s, i, a) -> false);
                    addItem(modeSlot, CustomItemStack.create(Material.COMPARATOR, Theme.CLICK_INFO + "Mode"), (p, s, i, a) -> false);
                }
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block b) {
                menu.addMenuClickHandler(northSlot, (p, s, i, a) -> directionClick(p, a, menu, BlockFace.NORTH));
                menu.addMenuClickHandler(southSlot, (p, s, i, a) -> directionClick(p, a, menu, BlockFace.SOUTH));
                menu.addMenuClickHandler(eastSlot, (p, s, i, a) -> directionClick(p, a, menu, BlockFace.EAST));
                menu.addMenuClickHandler(westSlot, (p, s, i, a) -> directionClick(p, a, menu, BlockFace.WEST));
                menu.addMenuClickHandler(upSlot, (p, s, i, a) -> directionClick(p, a, menu, BlockFace.UP));
                menu.addMenuClickHandler(downSlot, (p, s, i, a) -> directionClick(p, a, menu, BlockFace.DOWN));

                if (spec.advanced()) {
                    menu.addMenuClickHandler(minusSlot, (p, s, i, a) -> changeLimit(menu, a, -1));
                    menu.addMenuClickHandler(plusSlot, (p, s, i, a) -> changeLimit(menu, a, 1));
                    menu.addMenuClickHandler(modeSlot, (p, s, i, a) -> {
                        final TransportMode mode = getMode(menu.getLocation());
                        setMode(menu, a.isRightClicked() ? mode.previous() : mode.next());
                        return false;
                    });
                    updateIcons(menu);
                }
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return TransferMachine.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK);
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }

    @Override
    public void setDirection(@Nonnull BlockMenu blockMenu, @Nonnull BlockFace blockFace) {
        super.setDirection(blockMenu, blockFace);
        LINE_CURSORS.remove(blockMenu.getLocation());
        ALLOWED_TARGETS.remove(blockMenu.getLocation());
    }

    @Override
    protected void onBreak(@Nonnull org.bukkit.event.block.BlockBreakEvent event) {
        final Location location = event.getBlock().getLocation();
        TEMPLATE_CURSORS.remove(location);
        LINE_CURSORS.remove(location);
        ALLOWED_TARGETS.remove(location);
        super.onBreak(event);
    }

    @Nonnull
    @Override
    public List<ItemStack> getDisplayRecipes() {
        final List<String> lore = new ArrayList<>();
        lore.add("");
        if (spec.maxDistance() > 1) {
            lore.add(Theme.CLICK_INFO + "Reach: " + Theme.PASSIVE + spec.maxDistance() + " blocks in a line");
        } else {
            lore.add(Theme.CLICK_INFO + "Reach: " + Theme.PASSIVE + "the block it faces");
        }
        if (spec.targetBudget() > 0) {
            lore.add(Theme.CLICK_INFO + "Machines per tick: " + Theme.PASSIVE + spec.targetBudget());
        }
        lore.add(Theme.CLICK_INFO + "Works on: " + Theme.PASSIVE + (spec.vanilla() ? "vanilla containers" : "Slimefun machines"));
        lore.add(Theme.CLICK_INFO + "Amount per action: " + Theme.PASSIVE + "up to " + spec.maxLimit());
        if (!spec.advanced()) {
            lore.add(Theme.CLICK_INFO + "Mode: " + Theme.PASSIVE + TransportMode.FIRST_STOP.getDisplayName());
        }
        if (spec.power() > 0) {
            lore.add(Theme.CLICK_INFO + "Power: " + Theme.PASSIVE + spec.power() + " J per action");
        }
        final List<ItemStack> display = new ArrayList<>();
        display.add(CustomItemStack.create(Material.BOOK, Theme.CLICK_INFO + "Details", lore));
        return display;
    }

    @Nonnull
    @Override
    protected int[] getBackgroundSlots() {
        return backgroundSlots;
    }

    @Override
    public int getNorthSlot() {
        return northSlot;
    }

    @Override
    public int getSouthSlot() {
        return southSlot;
    }

    @Override
    public int getEastSlot() {
        return eastSlot;
    }

    @Override
    public int getWestSlot() {
        return westSlot;
    }

    @Override
    public int getUpSlot() {
        return upSlot;
    }

    @Override
    public int getDownSlot() {
        return downSlot;
    }

    @Override
    public int[] getItemSlots() {
        return templateSlots;
    }

    @Override
    protected Particle.DustOptions getDustOptions() {
        return new Particle.DustOptions(spec.push() ? Color.MAROON : Color.FUCHSIA, 1);
    }
}
