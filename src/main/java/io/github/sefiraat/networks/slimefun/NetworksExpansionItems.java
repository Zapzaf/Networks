package io.github.sefiraat.networks.slimefun;

import io.github.sefiraat.networks.Networks;
import io.github.sefiraat.networks.slimefun.network.NetworkBridge;
import io.github.sefiraat.networks.slimefun.network.NetworkPowerNode;
import io.github.sefiraat.networks.slimefun.network.NetworkQuantumStorage;
import io.github.sefiraat.networks.slimefun.network.NetworkQuantumWorkbench;
import io.github.sefiraat.networks.slimefun.network.advanced.NetworkAdvancedExport;
import io.github.sefiraat.networks.slimefun.network.advanced.NetworkAdvancedGreedyBlock;
import io.github.sefiraat.networks.slimefun.network.advanced.NetworkAdvancedImport;
import io.github.sefiraat.networks.slimefun.network.advanced.NetworkAdvancedPurger;
import io.github.sefiraat.networks.slimefun.network.advanced.NetworkAdvancedVacuum;
import io.github.sefiraat.networks.slimefun.network.advanced.NetworkAdvancedWirelessTransmitter;
import io.github.sefiraat.networks.slimefun.network.advanced.NetworkDirectionalMonitor;
import io.github.sefiraat.networks.slimefun.network.advanced.NetworkSuperPurger;
import io.github.sefiraat.networks.slimefun.network.crafting.*;
import io.github.sefiraat.networks.slimefun.network.expansion.*;
import io.github.sefiraat.networks.slimefun.network.grid.HangingGridNewStyle;
import io.github.sefiraat.networks.slimefun.network.storage.CargoStorageUnit;
import io.github.sefiraat.networks.slimefun.network.storage.DrawerManager;
import io.github.sefiraat.networks.slimefun.network.storage.ItemMover;
import io.github.sefiraat.networks.slimefun.network.storage.StorageUnitTier;
import io.github.sefiraat.networks.slimefun.network.storage.StorageUpgradeTable;
import io.github.sefiraat.networks.slimefun.network.storage.SwitchingMonitor;


import org.bukkit.inventory.meta.ItemMeta;
import io.github.sefiraat.networks.slimefun.network.grid.NetworkCraftingGridNewStyle;
import io.github.sefiraat.networks.slimefun.network.grid.NetworkGridNewStyle;
import io.github.sefiraat.networks.slimefun.network.grid.SmartCraftingGridNewStyle;
import io.github.sefiraat.networks.slimefun.network.transfer.SmartTransfer;
import io.github.sefiraat.networks.slimefun.network.transfer.TransferMachine;
import static io.github.sefiraat.networks.slimefun.network.transfer.TransferLayouts.*;
import io.github.sefiraat.networks.utils.StackUtils;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.implementation.SlimefunItems;
import lombok.experimental.UtilityClass;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import java.text.MessageFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The items ported from NetworksExpansion (ytdd9527, via wickidcow/SF_NetworksExp). Item IDs are theirs,
 * so existing blocks keep working; names follow this fork's style. All are crafted in the Quantum Workbench.
 */
@UtilityClass
public class NetworksExpansionItems {

    private static final RecipeType TYPE = NetworkQuantumWorkbench.TYPE;
    private static final String P = "NTW_EXPANSION_";

    private static final String[] COLORS = {
        "WHITE", "ORANGE", "MAGENTA", "LIGHT_BLUE", "YELLOW", "LIME", "PINK", "GRAY",
        "LIGHT_GRAY", "CYAN", "PURPLE", "BLUE", "BROWN", "GREEN", "RED", "BLACK"
    };

    private static final List<SlimefunItem> ITEMS = new ArrayList<>();

    public static void setup() {
        final Networks plugin = Networks.getInstance();
        setupQuantums();
        setupBridges();
        setupAdvanced();
        setupTransfers();
        setupExtras();
        setupCrafting();
        setupStorage();
        for (SlimefunItem item : ITEMS) {
            item.register(plugin);
        }
    }

    // region Quantum storage

    private static void setupQuantums() {
        final ItemGroup group = NetworksItemGroups.NETWORK_QUANTUMS;
        final ItemStack planks = new ItemStack(Material.OAK_PLANKS);
        final ItemStack chest = new ItemStack(Material.CHEST);
        final ItemStack glass = new ItemStack(Material.GLASS);
        final ItemStack optic = NetworkSlimefunItems.OPTIC_GLASS.getItem();
        final ItemStack blistering = SlimefunItems.BLISTERING_INGOT_3.item();
        final ItemStack manager = SlimefunItems.CARGO_MANAGER.item();

        final NetworkQuantumStorage q0 = quantum(group, "NTW_QUANTUM_STORAGE_0", Material.ORANGE_TERRACOTTA, "64",
            NetworkQuantumStorage.SIZE_TIER_0, ring(planks, chest));
        final NetworkQuantumStorage q9 = quantum(group, "NTW_QUANTUM_STORAGE_9", Material.YELLOW_TERRACOTTA, "256",
            NetworkQuantumStorage.SIZE_TIER_9, ring(glass, q0.getItem()));
        quantum(group, "NTW_QUANTUM_STORAGE_10", Material.LIME_TERRACOTTA, "1K",
            NetworkQuantumStorage.SIZE_TIER_10, new ItemStack[]{
                glass, SlimefunItems.CARGO_MOTOR.item(), glass,
                chest, q9.getItem(), chest,
                glass, chest, glass
            });
        ItemStack previous = NetworkSlimefunItems.NETWORK_QUANTUM_STORAGE_8.getItem();
        final Object[][] tiers = {
            {"NTW_QUANTUM_STORAGE_11", Material.BLUE_GLAZED_TERRACOTTA, "34B", NetworkQuantumStorage.SIZE_TIER_11},
            {"NTW_QUANTUM_STORAGE_12", Material.LIME_GLAZED_TERRACOTTA, "550B", NetworkQuantumStorage.SIZE_TIER_12},
            {"NTW_QUANTUM_STORAGE_13", Material.BLACK_GLAZED_TERRACOTTA, "8.8T", NetworkQuantumStorage.SIZE_TIER_13},
            {"NTW_QUANTUM_STORAGE_14", Material.RED_GLAZED_TERRACOTTA, "141T", NetworkQuantumStorage.SIZE_TIER_14},
        };
        for (Object[] tier : tiers) {
            final NetworkQuantumStorage storage = quantum(group, (String) tier[0], (Material) tier[1], (String) tier[2], (Long) tier[3],
                new ItemStack[]{
                    optic, blistering, optic,
                    manager, previous, manager,
                    optic, blistering, optic
                });
            previous = storage.getItem();
        }
    }

    private static NetworkQuantumStorage quantum(ItemGroup group, String id, Material material, String shortSize, long size, ItemStack[] recipe) {
        final SlimefunItemStack stack = Theme.themedSlimefunItemStack(
            id,
            new ItemStack(material),
            Theme.MACHINE,
            "Network Quantum Storage (" + shortSize + ")",
            "Stores " + NumberFormat.getIntegerInstance(Locale.US).format(size) + " items",
            "",
            "Stores items in mass quantities within",
            "a quantum singularity."
        );
        return add(new NetworkQuantumStorage(group, stack, TYPE, recipe, size));
    }

    // endregion

    // region Bridges

    private static void setupBridges() {
        final ItemGroup group = NetworksItemGroups.NETWORK_ADVANCED;
        bridge(group, P + "BRIDGE_ORDINAL", Material.GLASS, "Standard", new ItemStack(Material.GLASS));
        for (String color : COLORS) {
            bridge(group, P + "BRIDGE_" + color, Material.valueOf(color + "_STAINED_GLASS"), title(color),
                new ItemStack(Material.valueOf(color + "_DYE")));
        }
    }

    private static void bridge(ItemGroup group, String id, Material material, String colorName, ItemStack center) {
        final SlimefunItemStack stack = Theme.themedSlimefunItemStack(
            id,
            new ItemStack(material),
            Theme.MACHINE,
            "Network Bridge (" + colorName + ")",
            "The bridge allows you to cheaply",
            "connect network objects together.",
            "Works exactly like the Network Bridge."
        );
        final ItemStack bridge = NetworkSlimefunItems.NETWORK_BRIDGE.getItem();
        add(new NetworkBridge(group, stack, TYPE, ring(bridge, center), StackUtils.getAsQuantity(stack.item(), 8)));
    }

    // endregion

    // region Advanced machines

    private static void setupAdvanced() {
        final ItemGroup group = NetworksItemGroups.NETWORK_ADVANCED;
        final ItemStack opticGlass = NetworkSlimefunItems.OPTIC_GLASS.getItem();
        final ItemStack cable = NetworkSlimefunItems.OPTIC_CABLE.getItem();
        final ItemStack star = NetworkSlimefunItems.OPTIC_STAR.getItem();
        final ItemStack radStar = NetworkSlimefunItems.RADIOACTIVE_OPTIC_STAR.getItem();
        final ItemStack bridge = NetworkSlimefunItems.NETWORK_BRIDGE.getItem();
        final ItemStack importer = NetworkSlimefunItems.NETWORK_IMPORT.getItem();
        final ItemStack exporter = NetworkSlimefunItems.NETWORK_EXPORT.getItem();
        final ItemStack greedy = NetworkSlimefunItems.NETWORK_GREEDY_BLOCK.getItem();
        final ItemStack shard = NetworkSlimefunItems.SYNTHETIC_EMERALD_SHARD.getItem();
        final ItemStack shrinking = NetworkSlimefunItems.SHRINKING_BASE.getItem();
        final ItemStack monitor = NetworkSlimefunItems.NETWORK_MONITOR.getItem();
        final ItemStack transmitter = NetworkSlimefunItems.NETWORK_WIRELESS_TRANSMITTER.getItem();
        final ItemStack receiver = NetworkSlimefunItems.NETWORK_WIRELESS_RECEIVER.getItem();

        add(new NetworkAdvancedImport(group, machine(P + "ADVANCED_IMPORT", Material.RED_STAINED_GLASS,
            "Network Advanced Importer",
            "Takes the items put into its 54 slots",
            "and stores them in the network."
        ), TYPE, new ItemStack[]{
            importer, importer, importer,
            star, star, star,
            importer, importer, importer
        }));

        add(new NetworkAdvancedExport(group, machine(P + "ADVANCED_EXPORT", Material.BLUE_STAINED_GLASS,
            "Network Advanced Exporter",
            "Moves items matching its 18 templates",
            "from the network into its 18 output slots.",
            "Each template moves up to its own stack size",
            "every time it works."
        ), TYPE, new ItemStack[]{
            exporter, radStar, exporter,
            exporter, radStar, exporter,
            exporter, radStar, exporter
        }));

        add(new NetworkAdvancedPurger(group, machine(P + "ADVANCED_PURGER", Material.YELLOW_STAINED_GLASS,
            "Network Advanced Purger",
            "Deletes items matching any of its",
            "48 templates from the network.",
            "",
            Theme.ERROR + "Items purged are gone for good."
        ), TYPE, ring(radStar, NetworkSlimefunItems.NETWORK_PURGER.getItem())));

        add(new NetworkAdvancedGreedyBlock(group, machine(P + "ADVANCED_GREEDY_BLOCK", Material.GRAY_STAINED_GLASS,
            "Network Advanced Greedy Block",
            "Like the Network Greedy Block, but it",
            "holds up to 9 stacks of its template item."
        ), TYPE, new ItemStack[]{
            shard, greedy, shard,
            greedy, greedy, greedy,
            shrinking, greedy, shrinking
        }));

        add(new NetworkAdvancedVacuum(group, machine(P + "ADVANCED_VACUUM", Material.PINK_GLAZED_TERRACOTTA,
            "Network Advanced Vacuum",
            "Picks up items on the ground nearby",
            "and stores them in the network.",
            "Has 18 slots and a whitelist or",
            "blacklist filter of up to 9 items."
        ), TYPE, new ItemStack[]{
            bridge, radStar, bridge,
            bridge, NetworkSlimefunItems.NETWORK_VACUUM.getItem(), bridge,
            bridge, radStar, bridge
        }));

        add(new NetworkAdvancedWirelessTransmitter(group, machine(P + "ADVANCED_WIRELESS_TRANSMITTER", Material.CYAN_STAINED_GLASS,
            "Network Advanced Wireless Transmitter",
            "Sends the items matching its 4 templates",
            "into the network of the linked",
            "Network Wireless Receiver.",
            "Amount per item: 1 to 3456.",
            "",
            "Link it with the Network Wireless",
            "Configurator: right click a receiver,",
            "then shift right click this."
        ), TYPE, new ItemStack[]{
            bridge, transmitter, bridge,
            receiver, transmitter, receiver,
            bridge, transmitter, bridge
        }));

        final NetworkPowerNode capacitor5 = add(new NetworkPowerNode(group, capacitor(P + "CAPACITOR_5", Material.CYAN_GLAZED_TERRACOTTA,
            "Network Capacitor (5)", 100_000_000
        ), TYPE, nine(NetworkSlimefunItems.NETWORK_CAPACITOR_4.getItem()), 100_000_000));

        add(new NetworkPowerNode(group, capacitor(P + "CAPACITOR_6", Material.BLUE_GLAZED_TERRACOTTA,
            "Network Capacitor (6)", Integer.MAX_VALUE
        ), TYPE, nine(capacitor5.getItem()), Integer.MAX_VALUE));

        add(new NetworkSuperPurger(group, machine(P + "SUPER_TRASH", Material.BLACK_WOOL,
            "Network Super Purger",
            "Deletes everything put into it,",
            "by hand, cargo or a pusher.",
            "",
            Theme.ERROR + "Items purged are gone for good."
        ), TYPE, nine(SlimefunItems.PORTABLE_DUSTBIN.item())));

        add(new NetworkDirectionalMonitor(group, machine("NTW_INPUT_ONLY_MONITOR", Material.LIGHT_GRAY_STAINED_GLASS,
            "Network Input Only Monitor",
            "Like the Network Monitor, but the",
            "network can only store items in the",
            "storage it faces, never take them out."
        ), TYPE, new ItemStack[]{
            opticGlass, cable, opticGlass,
            cable, monitor, cable,
            opticGlass, SlimefunItems.CARGO_INPUT_NODE.item(), opticGlass
        }, true));

        add(new NetworkDirectionalMonitor(group, machine("NTW_OUTPUT_ONLY_MONITOR", Material.GRAY_STAINED_GLASS,
            "Network Output Only Monitor",
            "Like the Network Monitor, but the",
            "network can only see and take items",
            "from the storage it faces, never add to it."
        ), TYPE, new ItemStack[]{
            opticGlass, SlimefunItems.CARGO_OUTPUT_NODE_2.item(), opticGlass,
            cable, monitor, cable,
            opticGlass, cable, opticGlass
        }, false));
    }

    private static SlimefunItemStack capacitor(String id, Material material, String name, int capacity) {
        return Theme.themedSlimefunItemStack(
            id,
            new ItemStack(material),
            Theme.MACHINE,
            name,
            "The Network Capacitor can take",
            "power in and store it for use",
            "within the network.",
            "",
            MessageFormat.format("{0}Capacity: {1}{2}", Theme.CLICK_INFO, Theme.PASSIVE, capacity)
        );
    }

    // endregion

    // region Transfers

    private static void setupTransfers() {
        final ItemGroup group = NetworksItemGroups.NETWORK_TRANSFERS;
        final ItemStack opticGlass = NetworkSlimefunItems.OPTIC_GLASS.getItem();
        final ItemStack cable = NetworkSlimefunItems.OPTIC_CABLE.getItem();
        final ItemStack star = NetworkSlimefunItems.OPTIC_STAR.getItem();
        final ItemStack shrinking = NetworkSlimefunItems.SHRINKING_BASE.getItem();
        final ItemStack bridge = NetworkSlimefunItems.NETWORK_BRIDGE.getItem();
        final ItemStack monitor = NetworkSlimefunItems.NETWORK_MONITOR.getItem();
        final ItemStack importer = NetworkSlimefunItems.NETWORK_IMPORT.getItem();
        final ItemStack exporter = NetworkSlimefunItems.NETWORK_EXPORT.getItem();
        final ItemStack pusher = NetworkSlimefunItems.NETWORK_PUSHER.getItem();
        final ItemStack grabber = NetworkSlimefunItems.NETWORK_GRABBER.getItem();
        final ItemStack simpleBots = NetworkSlimefunItems.SIMPLE_NANOBOTS.getItem();
        final ItemStack advancedBots = NetworkSlimefunItems.ADVANCED_NANOBOTS.getItem();

        // Line transfers (32 blocks)
        final ItemStack linePusher = transfer(group, "LINE_TRANSFER_PUSHER", Material.OBSERVER, "Line Transfer Pusher",
            line(PUSHER, true, false, false, 32, 0, 0), new ItemStack[]{
                pusher, exporter, opticGlass,
                exporter, monitor, exporter,
                opticGlass, exporter, pusher
            });
        final ItemStack lineMorePusher = transfer(group, "LINE_TRANSFER_MORE_PUSHER", Material.LIME_GLAZED_TERRACOTTA, "Line Transfer Enhanced Pusher",
            line(MORE_PUSHER, true, false, false, 32, 0, 0), new ItemStack[]{
                pusher, exporter, simpleBots,
                exporter, monitor, exporter,
                simpleBots, exporter, pusher
            });
        final ItemStack lineBestPusher = transfer(group, "LINE_TRANSFER_BEST_PUSHER", Material.LIME_STAINED_GLASS, "Line Transfer Ultimate Pusher",
            line(BEST_PUSHER, true, false, false, 32, 0, 0), new ItemStack[]{
                pusher, exporter, advancedBots,
                exporter, monitor, exporter,
                advancedBots, exporter, pusher
            });
        final ItemStack lineGrabber = transfer(group, "LINE_TRANSFER_GRABBER", Material.HAY_BLOCK, "Line Transfer Grabber",
            line(GRABBER, false, true, false, 32, 12, 0), new ItemStack[]{
                grabber, importer, opticGlass,
                importer, monitor, importer,
                opticGlass, importer, grabber
            });
        final ItemStack lineTransfer = transfer(group, "LINE_TRANSFER", Material.PISTON, "Line Transfer",
            line(TRANSFER, true, true, false, 32, 8, 5000), new ItemStack[]{
                linePusher, importer, bridge,
                exporter, monitor, exporter,
                bridge, importer, lineGrabber
            });

        // Line transfers plus (64 blocks)
        final ItemStack plusPusher = transfer(group, "LINE_TRANSFER_PLUS_PUSHER", Material.LIME_GLAZED_TERRACOTTA, "Line Transfer Plus Pusher",
            line(PUSHER, true, false, false, 64, 0, 0), plus(shrinking, cable, linePusher));
        final ItemStack plusMorePusher = transfer(group, "LINE_TRANSFER_PLUS_MORE_PUSHER", Material.LIME_STAINED_GLASS, "Line Transfer Plus Enhanced Pusher",
            line(MORE_PUSHER, true, false, false, 64, 0, 0), plus(shrinking, cable, lineMorePusher));
        final ItemStack plusBestPusher = transfer(group, "LINE_TRANSFER_PLUS_BEST_PUSHER", Material.LIME_STAINED_GLASS, "Line Transfer Plus Ultimate Pusher",
            line(BEST_PUSHER, true, false, false, 64, 0, 0), plus(shrinking, cable, lineBestPusher));
        final ItemStack plusGrabber = transfer(group, "LINE_TRANSFER_PLUS_GRABBER", Material.WAXED_COPPER_BLOCK, "Line Transfer Plus Grabber",
            line(GRABBER, false, true, false, 64, 12, 0), plus(shrinking, cable, lineGrabber));
        final ItemStack plusTransfer = transfer(group, "LINE_TRANSFER_PLUS", Material.STICKY_PISTON, "Line Transfer Plus",
            line(TRANSFER, true, true, false, 64, 8, 5000), new ItemStack[]{
                plusPusher, opticGlass, bridge,
                opticGlass, opticGlass, opticGlass,
                bridge, opticGlass, plusGrabber
            });

        // Advanced line transfers
        final ItemStack advLinePusher = transfer(group, "ADVANCED_LINE_TRANSFER_PUSHER", Material.OBSERVER, "Advanced Line Transfer Pusher",
            line(ADV_PUSHER, true, false, true, 32, 0, 0), advanced(bridge, opticGlass, linePusher));
        final ItemStack advLineMorePusher = transfer(group, "ADVANCED_LINE_TRANSFER_MORE_PUSHER", Material.LIME_GLAZED_TERRACOTTA, "Advanced Line Transfer Enhanced Pusher",
            line(ADV_MORE_PUSHER, true, false, true, 32, 0, 0), advanced(bridge, opticGlass, lineMorePusher));
        final ItemStack advLineBestPusher = transfer(group, "ADVANCED_LINE_TRANSFER_BEST_PUSHER", Material.LIME_STAINED_GLASS, "Advanced Line Transfer Ultimate Pusher",
            line(ADV_BEST_PUSHER, true, false, true, 32, 0, 0), advanced(bridge, opticGlass, lineBestPusher));
        final ItemStack advLineGrabber = transfer(group, "ADVANCED_LINE_TRANSFER_GRABBER", Material.HAY_BLOCK, "Advanced Line Transfer Grabber",
            line(ADV_GRABBER, false, true, true, 32, 12, 0), advanced(bridge, opticGlass, lineGrabber));
        final ItemStack advLineTransfer = transfer(group, "ADVANCED_LINE_TRANSFER", Material.PISTON, "Advanced Line Transfer",
            line(ADV_TRANSFER, true, true, true, 32, 8, 5000), pair(advLinePusher, opticGlass, advLineGrabber));

        final ItemStack advPlusPusher = transfer(group, "ADVANCED_LINE_TRANSFER_PLUS_PUSHER", Material.LIME_GLAZED_TERRACOTTA, "Advanced Line Transfer Plus Pusher",
            line(ADV_PUSHER, true, false, true, 64, 0, 0), advanced(bridge, opticGlass, plusPusher));
        final ItemStack advPlusMorePusher = transfer(group, "ADVANCED_LINE_TRANSFER_PLUS_MORE_PUSHER", Material.LIME_STAINED_GLASS, "Advanced Line Transfer Plus Enhanced Pusher",
            line(ADV_MORE_PUSHER, true, false, true, 64, 0, 0), advanced(bridge, opticGlass, plusMorePusher));
        final ItemStack advPlusBestPusher = transfer(group, "ADVANCED_LINE_TRANSFER_PLUS_BEST_PUSHER", Material.LIME_STAINED_GLASS, "Advanced Line Transfer Plus Ultimate Pusher",
            line(ADV_BEST_PUSHER, true, false, true, 64, 0, 0), advanced(bridge, opticGlass, plusBestPusher));
        final ItemStack advPlusGrabber = transfer(group, "ADVANCED_LINE_TRANSFER_PLUS_GRABBER", Material.WAXED_COPPER_BLOCK, "Advanced Line Transfer Plus Grabber",
            line(ADV_GRABBER, false, true, true, 64, 12, 0), advanced(bridge, opticGlass, plusGrabber));
        final ItemStack advPlusTransfer = transfer(group, "ADVANCED_LINE_TRANSFER_PLUS", Material.STICKY_PISTON, "Advanced Line Transfer Plus",
            line(ADV_TRANSFER, true, true, true, 64, 8, 5000), pair(advPlusPusher, opticGlass, advPlusGrabber));

        // Point transfers: work on the block they face only
        transfer(group, "TRANSFER_PUSHER", Material.OBSERVER, "Transfer Pusher",
            line(PUSHER, true, false, false, 1, 0, 0), center(linePusher));
        transfer(group, "TRANSFER_MORE_PUSHER", Material.LIME_GLAZED_TERRACOTTA, "Transfer Enhanced Pusher",
            line(MORE_PUSHER, true, false, false, 1, 0, 0), center(lineMorePusher));
        transfer(group, "TRANSFER_BEST_PUSHER", Material.LIME_STAINED_GLASS, "Transfer Ultimate Pusher",
            line(BEST_PUSHER, true, false, false, 1, 0, 0), center(lineBestPusher));
        transfer(group, "TRANSFER_GRABBER", Material.HAY_BLOCK, "Transfer Grabber",
            line(GRABBER, false, true, false, 1, 0, 0), center(lineGrabber));
        transfer(group, "TRANSFER", Material.PISTON, "Transfer",
            line(TRANSFER, true, true, false, 1, 0, 5000), center(lineTransfer));
        transfer(group, "ADVANCED_TRANSFER_PUSHER", Material.OBSERVER, "Advanced Transfer Pusher",
            line(ADV_PUSHER, true, false, true, 1, 0, 0), center(advLinePusher));
        transfer(group, "ADVANCED_TRANSFER_MORE_PUSHER", Material.LIME_GLAZED_TERRACOTTA, "Advanced Transfer Enhanced Pusher",
            line(ADV_MORE_PUSHER, true, false, true, 1, 0, 0), center(advLineMorePusher));
        transfer(group, "ADVANCED_TRANSFER_BEST_PUSHER", Material.LIME_STAINED_GLASS, "Advanced Transfer Ultimate Pusher",
            line(ADV_BEST_PUSHER, true, false, true, 1, 0, 0), center(advLineBestPusher));
        transfer(group, "ADVANCED_TRANSFER_GRABBER", Material.HAY_BLOCK, "Advanced Transfer Grabber",
            line(ADV_GRABBER, false, true, true, 1, 0, 0), center(advLineGrabber));
        transfer(group, "ADVANCED_TRANSFER", Material.STICKY_PISTON, "Advanced Transfer",
            line(ADV_TRANSFER, true, true, true, 1, 0, 5000), center(advLineTransfer));

        // Vanilla line transfers
        final ItemStack vanillaPusher = NetworkSlimefunItems.NETWORK_VANILLA_PUSHER.getItem();
        final ItemStack vanillaGrabber = NetworkSlimefunItems.NETWORK_VANILLA_GRABBER.getItem();
        final ItemStack lineVanillaPusher = transfer(group, "LINE_TRANSFER_VANILLA_PUSHER", Material.OBSERVER, "Line Transfer Vanilla Pusher",
            line(VANILLA_PUSHER, true, false, false, 32, 0, 0, true), vanillaLine(vanillaPusher, cable, opticGlass));
        final ItemStack lineVanillaGrabber = transfer(group, "LINE_TRANSFER_VANILLA_GRABBER", Material.HAY_BLOCK, "Line Transfer Vanilla Grabber",
            line(GRABBER, false, true, false, 32, 12, 0, true), vanillaLine(vanillaGrabber, cable, opticGlass));
        final ItemStack advVanillaPusher = transfer(group, "ADVANCED_LINE_TRANSFER_VANILLA_PUSHER", Material.LIGHT_GRAY_STAINED_GLASS, "Advanced Line Transfer Vanilla Pusher",
            line(ADV_VANILLA_PUSHER, true, false, true, 32, 0, 0, true), cross(star, lineVanillaPusher, pusher));
        final ItemStack advVanillaGrabber = transfer(group, "ADVANCED_LINE_TRANSFER_VANILLA_GRABBER", Material.GRAY_STAINED_GLASS, "Advanced Line Transfer Vanilla Grabber",
            line(ADV_VANILLA_GRABBER, false, true, true, 32, 12, 0, true), cross(star, lineVanillaGrabber, grabber));
        transfer(group, "ADVANCED_LINE_TRANSFER_VANILLA_PLUS_PUSHER", Material.BLUE_STAINED_GLASS, "Advanced Line Transfer Vanilla Plus Pusher",
            line(ADV_VANILLA_PUSHER, true, false, true, 64, 0, 0, true), cross(star, opticGlass, advVanillaPusher));
        transfer(group, "ADVANCED_LINE_TRANSFER_VANILLA_PLUS_GRABBER", Material.BLACK_STAINED_GLASS, "Advanced Line Transfer Vanilla Plus Grabber",
            line(ADV_VANILLA_GRABBER, false, true, true, 64, 12, 0, true), cross(star, opticGlass, advVanillaGrabber));

        // Whitelisted grabbers: the templates are the items they may take
        final ItemStack whitelistGrabber = transfer(group, "WHITELISTED_TRANSFER_GRABBER", Material.PINK_STAINED_GLASS, "Whitelisted Transfer Grabber",
            whitelist(1, false), cross(star, pusher, grabber));
        transfer(group, "WHITELISTED_LINE_TRANSFER_GRABBER", Material.PURPLE_STAINED_GLASS, "Whitelisted Line Transfer Grabber",
            whitelist(32, false), cross(star, whitelistGrabber, grabber));
        final ItemStack whitelistVanillaGrabber = transfer(group, "WHITELISTED_TRANSFER_VANILLA_GRABBER", Material.CYAN_STAINED_GLASS, "Whitelisted Transfer Vanilla Grabber",
            whitelist(1, true), new ItemStack[]{
                opticGlass, cable, opticGlass,
                new ItemStack(Material.HOPPER), whitelistGrabber, new ItemStack(Material.HOPPER),
                opticGlass, cable, opticGlass
            });
        transfer(group, "WHITELISTED_LINE_TRANSFER_VANILLA_GRABBER", Material.YELLOW_STAINED_GLASS, "Whitelisted Line Transfer Vanilla Grabber",
            whitelist(32, true), cross(star, whitelistVanillaGrabber, grabber));

        // Smart pusher and grabber
        add(new SmartTransfer(group, machine(P + "SMART_PUSHER", Material.LIGHTNING_ROD,
            "Network Smart Pusher",
            "Place it on a container with its tip",
            "touching a network block. It fills the",
            "container with the item in its template.",
            "It is not a network block itself."
        ), TYPE, new ItemStack[]{
            opticGlass, advancedBots, opticGlass,
            cable, pusher, cable,
            opticGlass, advancedBots, opticGlass
        }, true));
        add(new SmartTransfer(group, machine(P + "SMART_GRABBER", Material.END_ROD,
            "Network Smart Grabber",
            "Place it on a container with its tip",
            "touching a network block. It moves the",
            "container's items into the network,",
            "only the template item if one is set.",
            "It is not a network block itself."
        ), TYPE, new ItemStack[]{
            opticGlass, simpleBots, opticGlass,
            cable, grabber, cable,
            opticGlass, simpleBots, opticGlass
        }, false));
    }

    private static TransferMachine.Spec line(String[] layout, boolean push, boolean grab, boolean advanced,
                                             int distance, int budget, int power) {
        return line(layout, push, grab, advanced, distance, budget, power, false);
    }

    private static TransferMachine.Spec line(String[] layout, boolean push, boolean grab, boolean advanced,
                                             int distance, int budget, int power, boolean vanilla) {
        return new TransferMachine.Spec(layout, push, grab, vanilla, advanced, false, distance, budget, power);
    }

    private static TransferMachine.Spec whitelist(int distance, boolean vanilla) {
        return new TransferMachine.Spec(VANILLA_PUSHER, false, true, vanilla, false, true, distance, distance > 1 ? 12 : 0, 0);
    }

    private static ItemStack transfer(ItemGroup group, String id, Material material, String name, TransferMachine.Spec spec, ItemStack[] recipe) {
        return transfer(group, id, material, name, spec, TYPE, recipe);
    }

    private static ItemStack transfer(ItemGroup group, String id, Material material, String name, TransferMachine.Spec spec, RecipeType type, ItemStack[] recipe) {
        final List<String> lore = new ArrayList<>();
        if (spec.whitelist()) {
            lore.add("Moves items from the machine it faces into");
            lore.add("the network, only those matching its templates.");
        } else if (spec.push() && spec.grab()) {
            lore.add("Moves items both ways: fills the machine it faces");
            lore.add("with its template items and takes the machine's");
            lore.add("output into the network.");
        } else if (spec.push()) {
            lore.add("Fills the machine it faces with items");
            lore.add("matching its templates from the network.");
        } else {
            lore.add("Moves items from the machine it faces");
            lore.add("into the network.");
        }
        lore.add("");
        lore.add(MessageFormat.format("{0}Works on: {1}{2}", Theme.CLICK_INFO, Theme.PASSIVE,
            spec.vanilla() ? "vanilla containers" : "Slimefun machines"));
        lore.add(MessageFormat.format("{0}Reach: {1}{2}", Theme.CLICK_INFO, Theme.PASSIVE,
            spec.maxDistance() <= 1 ? "the block it faces" : "up to " + spec.maxDistance() + " blocks in a line"));
        lore.add(MessageFormat.format("{0}Amount: {1}{2}", Theme.CLICK_INFO, Theme.PASSIVE,
            spec.advanced() ? "1 to " + TransferMachine.ADVANCED_LIMIT + ", with transport modes" : "up to " + TransferMachine.BASIC_LIMIT));
        if (spec.power() > 0) {
            lore.add(MessageFormat.format("{0}Power: {1}{2} per action", Theme.CLICK_INFO, Theme.PASSIVE, spec.power()));
        }

        final SlimefunItemStack stack = Theme.themedSlimefunItemStack(
            P + id, new ItemStack(material), Theme.MACHINE, "Network " + name, lore.toArray(new String[0])
        );
        return add(new TransferMachine(group, stack, type, recipe, spec)).getItem();
    }

    // endregion

    // region Expansion workbench, power and tools

    private static void setupExtras() {
        final ItemGroup group = NetworksItemGroups.NETWORK_ADVANCED;
        final ItemGroup tools = NetworksItemGroups.TOOLS;
        final RecipeType ex = ExpansionWorkbench.TYPE;
        final ItemStack opticGlass = NetworkSlimefunItems.OPTIC_GLASS.getItem();
        final ItemStack cable = NetworkSlimefunItems.OPTIC_CABLE.getItem();
        final ItemStack star = NetworkSlimefunItems.OPTIC_STAR.getItem();
        final ItemStack radStar = NetworkSlimefunItems.RADIOACTIVE_OPTIC_STAR.getItem();
        final ItemStack bridge = NetworkSlimefunItems.NETWORK_BRIDGE.getItem();
        final ItemStack shard = NetworkSlimefunItems.SYNTHETIC_EMERALD_SHARD.getItem();
        final ItemStack pusher = NetworkSlimefunItems.NETWORK_PUSHER.getItem();
        final ItemStack grabber = NetworkSlimefunItems.NETWORK_GRABBER.getItem();
        final ItemStack configurator = NetworkSlimefunItems.NETWORK_CONFIGURATOR.getItem();
        final ItemStack grid = NetworkSlimefunItems.NETWORK_GRID.getItem();
        final ItemStack monitor = NetworkSlimefunItems.NETWORK_MONITOR.getItem();
        final ItemStack capacitor = NetworkSlimefunItems.NETWORK_CAPACITOR_1.getItem();
        final ItemStack q0 = byId("NTW_QUANTUM_STORAGE_0");
        final ItemStack hopper = new ItemStack(Material.HOPPER);
        final ItemStack leather = new ItemStack(Material.LEATHER);

        add(new ExpansionWorkbench(group, machine(P + "WORKBENCH", Material.BAMBOO_BLOCK, "Network Expansion Workbench",
            "A crafting table for the newer",
            "network machines and tools.",
            "Carries a Quantum Storage's contents",
            "into the storage it is upgraded to."
        ), RecipeType.ENHANCED_CRAFTING_TABLE, ring(opticGlass, new ItemStack(Material.CRAFTING_TABLE))));

        add(new NetworkQuantumStorage(group, Theme.themedSlimefunItemStack(
            P + "ADVANCED_QUANTUM_STORAGE", new ItemStack(Material.AMETHYST_BLOCK), Theme.MACHINE,
            "Network Advanced Quantum Storage",
            "Stores " + NumberFormat.getIntegerInstance(Locale.US).format(NetworkQuantumStorage.SIZE_TIER_14) + " items",
            "",
            "Stores items in mass quantities within",
            "a quantum singularity.",
            "Keeps the contents of the storage",
            "it is crafted from."
        ), ex, plus(opticGlass, cable, byId("NTW_QUANTUM_STORAGE_14")), NetworkQuantumStorage.SIZE_TIER_14));

        // Line power outlets: power the machines in a line in front of them
        final String[] wools = {"WHITE", "LIGHT_GRAY", "GRAY", "BLACK", "BROWN", "RED", "ORANGE", "YELLOW", "LIME", "GREEN", "CYAN"};
        final int[] rates = {64, 256, 1024, 4096, 32768, 262144, 2097152, 16777216, 134217728, 1073741824, Integer.MAX_VALUE};
        final ItemStack[][] sides = {
            null, null, null, null,
            {SlimefunItems.ALUMINUM_BRONZE_INGOT.item(), SlimefunItems.SYNTHETIC_SAPPHIRE.item()},
            {SlimefunItems.ALUMINUM_BRASS_INGOT.item(), SlimefunItems.SYNTHETIC_DIAMOND.item()},
            {SlimefunItems.HARDENED_METAL_INGOT.item(), SlimefunItems.SYNTHETIC_EMERALD.item()},
            {SlimefunItems.REINFORCED_ALLOY_INGOT.item(), SlimefunItems.POWER_CRYSTAL.item()},
            {SlimefunItems.CARGO_MOTOR.item(), SlimefunItems.BLISTERING_INGOT_3.item()},
            {SlimefunItems.CARGO_CONNECTOR_NODE.item(), SlimefunItems.BLISTERING_INGOT_3.item()},
            {SlimefunItems.CARGO_MANAGER.item(), SlimefunItems.BLISTERING_INGOT_3.item()}
        };
        final ItemStack outlet1 = NetworkSlimefunItems.NETWORK_POWER_OUTLET_1.getItem();
        ItemStack previous = null;
        for (int i = 0; i < rates.length; i++) {
            final ItemStack[] recipe;
            if (i == 0) {
                recipe = plus(star, outlet1, radStar);
            } else if (sides[i] == null) {
                recipe = new ItemStack[]{opticGlass, cable, opticGlass, cable, previous, cable, opticGlass, capacitor, opticGlass};
            } else {
                recipe = new ItemStack[]{opticGlass, sides[i][0], opticGlass, sides[i][1], previous, sides[i][1], opticGlass, sides[i][0], opticGlass};
            }
            final String rate = NumberFormat.getIntegerInstance(Locale.US).format(rates[i]);
            previous = add(new LinePowerOutlet(group, machine(P + "LINE_POWER_OUTLET_" + (i + 1), Material.valueOf(wools[i] + "_WOOL"),
                "Network Line Power Outlet " + (i + 1),
                "Takes power from the network and gives it",
                "to every machine in a line in front of it.",
                "",
                MessageFormat.format("{0}Rate: {1}{2} J per machine per tick", Theme.CLICK_INFO, Theme.PASSIVE, rate),
                MessageFormat.format("{0}Reach: {1}up to 32 blocks", Theme.CLICK_INFO, Theme.PASSIVE)
            ), ex, recipe, rates[i], 32)).getItem();
        }

        // Information
        add(new NetworkInfoTool(tools, Theme.themedSlimefunItemStack(P + "INFO_TOOL", new ItemStack(Material.FEATHER), Theme.TOOL,
            "Network Info Tool",
            "Right click a network block to see",
            "details about it and its network.",
            "",
            Theme.ERROR + "Admin only."
        ), RecipeType.NULL, new ItemStack[9], true));
        add(new NetworkInfoTool(tools, Theme.themedSlimefunItemStack(P + "STATUS_VIEWER", new ItemStack(Material.CLOCK), Theme.TOOL,
            "Network Status Viewer",
            "Right click a network block to see",
            "a short report on its network."
        ), ex, new ItemStack[]{shard, cable, shard, bridge, bridge, bridge, shard, cable, shard}, false));
        add(new ItemDifferentiator(tools, machine(P + "ITEM_DIFFERENTER", Material.BOOKSHELF, "Network Item Differentiator",
            "Put two items in to see",
            "exactly how they differ."
        ), ex, plus(opticGlass, bridge, opticGlass)));

        // Tools
        add(new CargoNodeQuickTool(tools, Theme.themedSlimefunItemStack(P + "CARGO_NODE_QUICK_TOOL", new ItemStack(Material.BONE), Theme.TOOL,
            "Cargo Node Quick Tool",
            "Copies the settings of a cargo node",
            "and pastes them onto others.",
            "",
            MessageFormat.format("{0}Shift + Right click: {1}copy", Theme.CLICK_INFO, Theme.PASSIVE),
            MessageFormat.format("{0}Right click: {1}paste (uses filter items", Theme.CLICK_INFO, Theme.PASSIVE),
            Theme.PASSIVE + "from your inventory)"
        ), RecipeType.ENHANCED_CRAFTING_TABLE, new ItemStack[]{
            leather, SlimefunItems.SOLAR_PANEL.item(), leather,
            leather, SlimefunItems.ANDROID_MEMORY_CORE.item(), leather,
            SlimefunItems.ADVANCED_CIRCUIT_BOARD.item(), SlimefunItems.SMALL_CAPACITOR.item(), SlimefunItems.ADVANCED_CIRCUIT_BOARD.item()
        }));
        add(new FacingPresetTool(tools, machine(P + "FACING_PRESETTER", Material.GLASS, "Network Facing Preset Tool",
            "Put network machines in and pick a",
            "direction. When placed, they face",
            "that direction right away."
        ), ex, new ItemStack[]{bridge, bridge, bridge, configurator, bridge, configurator, bridge, bridge, bridge}));
        add(new OffsetTool(group, machine(P + "OFFSETTER", Material.GRINDSTONE, "Network Offset Tool",
            "Moves items from the block it is attached",
            "to into the block on its other side,",
            "shifting each item's slot by the offset."
        ), ex, new ItemStack[]{null, cable, null, hopper, monitor, hopper, null, cable, null}));

        // Dual machine
        add(new DualMachine(group, machine(P + "DUE_MACHINE", Material.TARGET, "Network Dual Machine",
            "Set item templates in the top row.",
            "Moves exact batches of the templates",
            "from the input rows to the output rows."
        ), ex, new ItemStack[]{pusher, grabber, pusher, grabber, bridge, grabber, pusher, grabber, pusher}));
        add(new DualMachineConfigurator(tools, Theme.themedSlimefunItemStack(P + "DUE_MACHINE_CONFIGURATOR", new ItemStack(Material.BLAZE_ROD), Theme.TOOL,
            "Network Dual Machine Configurator",
            "Copies the templates of a Dual Machine",
            "and pastes them onto others.",
            "",
            MessageFormat.format("{0}Shift + Right click: {1}copy", Theme.CLICK_INFO, Theme.PASSIVE),
            MessageFormat.format("{0}Right click: {1}paste (uses template items", Theme.CLICK_INFO, Theme.PASSIVE),
            Theme.PASSIVE + "from your inventory)"
        ), ex, plus(q0, bridge, configurator)));

        // Managers and viewers
        add(new QuantumManager(group, machine(P + "QUANTUM_MANAGER", Material.NETHER_WART_BLOCK, "Network Quantum Manager",
            "Lists every Quantum Storage on the",
            "network that a monitor can see.",
            "Click one to open it; shift click to pin it."
        ), ex, new ItemStack[]{bridge, q0, bridge, bridge, q0, bridge, bridge, q0, bridge}));
        add(new ItemFlowViewer(group, machine(P + "ITEM_FLOW_VIEWER", Material.GLOWSTONE, "Network Item Flow Viewer",
            "Shows the items that recently went",
            "into and out of the network."
        ), ex, new ItemStack[]{bridge, grid, bridge, bridge, grid, bridge, bridge, grid, bridge}));

        // New-style grids
        final String[] gridText = {
            "Shows the items in the network.",
            "Four sort orders, a filter that is kept",
            "with the block, and a view of the items",
            "you took most recently."
        };
        final NetworkGridNewStyle gridNew = add(new NetworkGridNewStyle(group, machine(P + "GRID_NEW_STYLE", Material.NOTE_BLOCK,
            "Network Grid (New Style)", gridText
        ), ex, plus(bridge, cable, grid)));
        final ItemStack craftingGrid = NetworkSlimefunItems.NETWORK_CRAFTING_GRID.getItem();
        final NetworkCraftingGridNewStyle craftingNew = add(new NetworkCraftingGridNewStyle(group, machine(P + "CRAFTING_GRID_NEW_STYLE", Material.CRAFTING_TABLE,
            "Network Crafting Grid (New Style)",
            "A Network Crafting Grid with the",
            "new-style sorting, filter and history.",
            "Right click Craft to craft until",
            "the output is full."
        ), ex, new ItemStack[]{bridge, craftingGrid, bridge, bridge, gridNew.getItem(), bridge, bridge, craftingGrid, bridge}));
        // Slimefun only ticks blocks: the grid in the frame's space is a hidden block item
        final HangingGridNewStyle.FrameGrid frameGrid = add(new HangingGridNewStyle.FrameGrid(NetworksItemGroups.DISABLED_ITEMS,
            machine(P + "HANGING_GRID_FRAME", Material.NOTE_BLOCK, "Network Hanging Grid", gridText), RecipeType.NULL, new ItemStack[9]));
        add(new HangingGridNewStyle(group, machine(P + "HANGING_GRID_NEW_STYLE", Material.ITEM_FRAME,
            "Network Hanging Grid",
            "A new-style grid in an item frame.",
            "Hang it on any network block; it joins",
            "that network without using a block.",
            "",
            MessageFormat.format("{0}Right click: {1}open", Theme.CLICK_INFO, Theme.PASSIVE),
            MessageFormat.format("{0}Sneak + Right click: {1}take down", Theme.CLICK_INFO, Theme.PASSIVE)
        ), ex, new ItemStack[]{bridge, gridNew.getItem(), bridge, bridge, gridNew.getItem(), bridge, bridge, gridNew.getItem(), bridge}, frameGrid));
        add(new SmartCraftingGridNewStyle(group, machine(P + "SMART_NETWORK_CRAFTING_GRID_NEW_STYLE", Material.CRAFTER,
            "Smart Network Crafting Grid",
            "Set a recipe with templates (copies);",
            "crafting takes the ingredients straight",
            "from the network.",
            "",
            MessageFormat.format("{0}Right click Craft: {1}craft up to 64 times", Theme.CLICK_INFO, Theme.PASSIVE)
        ), ex, ring(bridge, craftingNew.getItem())));

        // Improved grabber: a whitelisted grabber, crafted from one
        transfer(group, "BETTER_GRABBER", Material.PINK_STAINED_GLASS, "Improved Grabber",
            whitelist(1, false), ex, plus(star, grabber, byId(P + "WHITELISTED_TRANSFER_GRABBER")));
    }

    private static ItemStack byId(String id) {
        for (SlimefunItem item : ITEMS) {
            if (item.getId().equals(id)) {
                return item.getItem();
            }
        }
        throw new IllegalStateException("Item not set up yet: " + id);
    }

    // endregion

    // region Machine blueprints, encoders and auto crafters

    private static void setupCrafting() {
        final ItemGroup group = NetworksItemGroups.NETWORK_ADVANCED;
        final RecipeType ex = ExpansionWorkbench.TYPE;
        final ItemStack opticGlass = NetworkSlimefunItems.OPTIC_GLASS.getItem();
        final ItemStack bridge = NetworkSlimefunItems.NETWORK_BRIDGE.getItem();
        final ItemStack blankBlueprint = NetworkSlimefunItems.CRAFTING_BLUEPRINT.getItem();
        final ItemStack encoder = NetworkSlimefunItems.NETWORK_RECIPE_ENCODER.getItem();
        final ItemStack autoCrafter = NetworkSlimefunItems.NETWORK_AUTO_CRAFTER.getItem();
        final ItemStack autoCrafterWithholding = NetworkSlimefunItems.NETWORK_AUTO_CRAFTER_WITHHOLDING.getItem();
        final ItemStack nanobots = NetworkSlimefunItems.ADVANCED_NANOBOTS.getItem();
        final ItemStack presence = NetworkSlimefunItems.INTERDIMENSIONAL_PRESENCE.getItem();

        // kind, ID part, blueprint dye, encoder, auto, auto withholding, machine item
        final Object[][] kinds = {
            {RecipeKind.MAGIC_WORKBENCH, "MAGIC_WORKBENCH", Material.RED_DYE, Material.LODESTONE, Material.BOOKSHELF, Material.CHISELED_BOOKSHELF, SlimefunItems.MAGIC_WORKBENCH.item()},
            {RecipeKind.ARMOR_FORGE, "ARMOR_FORGE", Material.ORANGE_DYE, Material.FLETCHING_TABLE, Material.SMITHING_TABLE, Material.CARTOGRAPHY_TABLE, SlimefunItems.ARMOR_FORGE.item()},
            {RecipeKind.SMELTERY, "SMELTERY", Material.YELLOW_DYE, Material.SHROOMLIGHT, Material.FURNACE, Material.BLAST_FURNACE, SlimefunItems.SMELTERY.item()},
            {RecipeKind.QUANTUM_WORKBENCH, "QUANTUM_WORKBENCH", Material.LIME_DYE, Material.WET_SPONGE, Material.BRAIN_CORAL_BLOCK, Material.DRIED_KELP_BLOCK, NetworkSlimefunItems.NETWORK_QUANTUM_WORKBENCH.getItem()},
            {RecipeKind.ANCIENT_ALTAR, "ANCIENT_ALTAR", Material.CYAN_DYE, Material.BEACON, Material.ENCHANTING_TABLE, Material.CALIBRATED_SCULK_SENSOR, SlimefunItems.ANCIENT_ALTAR.item()},
            {RecipeKind.EXPANSION_WORKBENCH, "EXPANSION_WORKBENCH", Material.BROWN_DYE, Material.SEA_LANTERN, Material.FIRE_CORAL_BLOCK, Material.HORN_CORAL_BLOCK, byId(P + "WORKBENCH")},
            {RecipeKind.COMPRESSOR, "COMPRESSOR", Material.PINK_DYE, Material.PISTON, Material.COMPOSTER, Material.JUKEBOX, SlimefunItems.COMPRESSOR.item()},
            {RecipeKind.GRIND_STONE, "GRIND_STONE", Material.MAGENTA_DYE, Material.LOOM, Material.DROPPER, Material.DISPENSER, SlimefunItems.GRIND_STONE.item()},
            {RecipeKind.JUICER, "JUICER", Material.LIGHT_BLUE_DYE, Material.VERDANT_FROGLIGHT, Material.MOSS_BLOCK, Material.MUD, SlimefunItems.JUICER.item()},
            {RecipeKind.ORE_CRUSHER, "ORE_CRUSHER", Material.GRAY_DYE, Material.CAULDRON, Material.RAW_IRON_BLOCK, Material.RAW_GOLD_BLOCK, SlimefunItems.ORE_CRUSHER.item()},
            {RecipeKind.PRESSURE_CHAMBER, "PRESSURE_CHAMBER", Material.LIGHT_GRAY_DYE, Material.STICKY_PISTON, Material.SMOOTH_STONE, Material.SMOOTH_SANDSTONE, SlimefunItems.PRESSURE_CHAMBER.item()},
        };

        for (Object[] row : kinds) {
            final RecipeKind kind = (RecipeKind) row[0];
            final String id = (String) row[1];
            final String name = kind.getDisplayName();
            final ItemStack machineItem = (ItemStack) row[6];

            final SlimefunItemStack blueprintStack = Theme.themedSlimefunItemStack(P + id + "_BLUEPRINT", new ItemStack((Material) row[2]), Theme.TOOL,
                name + " Blueprint",
                "Holds one " + name + " recipe for the",
                "network auto crafters. Blank until",
                "written by a " + name + " Recipe Encoder."
            );
            final TypedBlueprint blueprint = add(new TypedBlueprint(group, blueprintStack, ex,
                new ItemStack[]{null, blankBlueprint, null, blankBlueprint, machineItem, blankBlueprint, null, blankBlueprint, null},
                StackUtils.getAsQuantity(blueprintStack.item(), 4), kind));
            final ItemStack bp = blueprint.getItem();

            final TypedEncoder typedEncoder = add(new TypedEncoder(group, machine(P + id + "_RECIPE_ENCODER", (Material) row[3],
                name + " Recipe Encoder",
                "Writes a " + name + " recipe onto",
                "a blank " + name + " Blueprint.",
                "Uses network power."
            ), ex, new ItemStack[]{opticGlass, machineItem, opticGlass, bp, encoder, bp, opticGlass, machineItem, opticGlass}, kind));

            final TypedAutoCrafter auto = add(new TypedAutoCrafter(group, machine(P + "AUTO_" + id, (Material) row[4],
                "Network Auto " + name,
                "Crafts the " + name + " recipe on its",
                "blueprint with items from the network.",
                "The output goes into the network."
            ), ex, new ItemStack[]{opticGlass, bp, opticGlass, machineItem, autoCrafter, machineItem, opticGlass, bp, opticGlass}, kind, 64, false, false));
            final TypedAutoCrafter autoWithholding = add(new TypedAutoCrafter(group, machine(P + "AUTO_" + id + "_WITHHOLDING", (Material) row[5],
                "Network Auto " + name + " (Withholding)",
                "Crafts the " + name + " recipe on its",
                "blueprint with items from the network.",
                "Keeps the output for cargo to take."
            ), ex, new ItemStack[]{opticGlass, bp, opticGlass, machineItem, autoCrafterWithholding, machineItem, opticGlass, bp, opticGlass}, kind, 128, true, false));

            add(new TypedAutoCrafter(group, machine(P + "ADVANCED_AUTO_" + id, (Material) row[4],
                "Network Advanced Auto " + name,
                "Stack identical blueprints to set the",
                "batch: up to 64 crafts each cycle,",
                "stopping at one full output stack.",
                "The output goes into the network."
            ), ex, new ItemStack[]{auto.getItem(), nanobots, auto.getItem(), nanobots, presence, nanobots, auto.getItem(), typedEncoder.getItem(), auto.getItem()},
                kind, 64, false, true));
            add(new TypedAutoCrafter(group, machine(P + "ADVANCED_AUTO_" + id + "_WITHHOLDING", (Material) row[5],
                "Network Advanced Auto " + name + " (Withholding)",
                "Stack identical blueprints to set the",
                "batch: up to 64 crafts each cycle,",
                "stopping at one full output stack.",
                "Keeps the output for cargo to take."
            ), ex, new ItemStack[]{autoWithholding.getItem(), nanobots, autoWithholding.getItem(), nanobots, presence, nanobots, autoWithholding.getItem(), typedEncoder.getItem(), autoWithholding.getItem()},
                kind, 128, true, true));
        }

        // Crafting table recipes, from the Network Crafting Blueprint
        add(new TypedAutoCrafter(group, machine(P + "ADVANCED_AUTO_CRAFTING", Material.CRAFTING_TABLE,
            "Network Advanced Auto Crafter",
            "Uses Network Crafting Blueprints.",
            "Stack identical blueprints to set the",
            "batch: up to 64 crafts each cycle,",
            "stopping at one full output stack."
        ), ex, new ItemStack[]{autoCrafter, nanobots, autoCrafter, nanobots, presence, nanobots, autoCrafter, encoder, autoCrafter}, null, 64, false, true));
        add(new TypedAutoCrafter(group, machine(P + "ADVANCED_AUTO_CRAFTING_WITHHOLDING", Material.CRAFTING_TABLE,
            "Network Advanced Auto Crafter (Withholding)",
            "Uses Network Crafting Blueprints.",
            "Stack identical blueprints to set the",
            "batch: up to 64 crafts each cycle.",
            "Keeps the output for cargo to take."
        ), ex, new ItemStack[]{autoCrafterWithholding, nanobots, autoCrafterWithholding, nanobots, presence, nanobots, autoCrafterWithholding, encoder, autoCrafterWithholding},
            null, 128, true, true));

        add(new CrafterManager(group, machine(P + "CRAFTER_MANAGER", Material.CRAFTING_TABLE,
            "Network Crafter Manager",
            "Lists every auto crafter on the",
            "network and what it makes.",
            "Click one to open it."
        ), ex, new ItemStack[]{bridge, autoCrafter, bridge, bridge, autoCrafter, bridge, bridge, autoCrafter, bridge}));
        add(new BlueprintDecoder(group, machine(P + "BLUEPRINT_DECODER", Material.DEEPSLATE_TILES,
            "Network Blueprint Decoder",
            "Shows the recipe stored on any",
            "network blueprint."
        ), ex, ring(encoder, new ItemStack(Material.DIAMOND))));
    }

    // endregion

    // region Cargo Storage Units

    private static final String[] UNIT_SKINS = {
        "f2cda05ea5d9cca70207a8b29fde1c9696c7527c62e599e3da2d275f20e0ba9b",
        "4a627255431665fe1dbbb49c82165d699f3066208495ea3569bdfe0d0b57007d",
        "debf6be82e823e582ff8f45e01cf51751734d9a776cff514e88ea26d4973bbf0",
        "8e4ebefefa8cb3c5860ac8412659e123ba154d4b7096c3b123c0d1fca63c9799",
        "d548046dd6fa07730c3fbb4ecbe5c1a340629744806f8814653d6aa75a9032c4",
        "57b8324d1b29efd667bfbd69134e7d8917110791b81baf80fdb6e2c207afe181",
        "5f561b8112b64fb01d9b65ebdd3bc985572d02306b42afe89cc82b9a5c65c37d",
        "696b6c77f2c1133f6df736ef2d8c52d47f58487c23e8480ef79e0d60a289f58",
        "6f568dd80820657554f9b45db031d22cd9b7d161c1982773b1b35854c9939824",
        "45e15d15d608a86372bb5c3d10b06e628c87ed31009ad3891c5922b3fbd86771",
        "eca4130f68c71172be032b2fcb2d0ace7ffb143f375709a7f5a2bc84f6f9fbd3",
        "2544b09d559cebb406b722700f3bd37cb16d28d2f6814b583c64270084bc68b3",
        "e7bc251a6cb0d6d9f05c5711911a6ec24b209dbe64267901a4b03761debcf738"
    };

    /**
     * A player head with a texture from textures.minecraft.net, through Paper's profile API
     * (dough's skin helper no longer loads on 26.3).
     */
    private static ItemStack texturedHead(String hash) {
        final ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        final org.bukkit.inventory.meta.SkullMeta meta = (org.bukkit.inventory.meta.SkullMeta) head.getItemMeta();
        final com.destroystokyo.paper.profile.PlayerProfile profile = org.bukkit.Bukkit.createProfile(
            java.util.UUID.nameUUIDFromBytes(hash.getBytes(java.nio.charset.StandardCharsets.UTF_8)), "NetworksUnit");
        final String json = "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + hash + "\"}}}";
        profile.setProperty(new com.destroystokyo.paper.profile.ProfileProperty("textures",
            java.util.Base64.getEncoder().encodeToString(json.getBytes(java.nio.charset.StandardCharsets.UTF_8))));
        meta.setPlayerProfile(profile);
        head.setItemMeta(meta);
        return head;
    }

    private static void setupStorage() {
        final ItemGroup group = NetworksItemGroups.NETWORK_QUANTUMS;
        final RecipeType ex = ExpansionWorkbench.TYPE;
        final RecipeType up = StorageUpgradeTable.TYPE;
        final ItemStack cable = NetworkSlimefunItems.OPTIC_CABLE.getItem();
        final ItemStack opticGlass = NetworkSlimefunItems.OPTIC_GLASS.getItem();
        final ItemStack bridge = NetworkSlimefunItems.NETWORK_BRIDGE.getItem();
        final ItemStack nanobots = NetworkSlimefunItems.SIMPLE_NANOBOTS.getItem();
        final ItemStack star = NetworkSlimefunItems.OPTIC_STAR.getItem();
        final ItemStack radStar = NetworkSlimefunItems.RADIOACTIVE_OPTIC_STAR.getItem();
        final ItemStack q1 = NetworkSlimefunItems.NETWORK_QUANTUM_STORAGE_1.getItem();
        final ItemStack q2 = NetworkSlimefunItems.NETWORK_QUANTUM_STORAGE_2.getItem();
        final ItemStack q3 = NetworkSlimefunItems.NETWORK_QUANTUM_STORAGE_3.getItem();
        final ItemStack q4 = NetworkSlimefunItems.NETWORK_QUANTUM_STORAGE_4.getItem();
        final ItemStack q5 = NetworkSlimefunItems.NETWORK_QUANTUM_STORAGE_5.getItem();
        final ItemStack q6 = NetworkSlimefunItems.NETWORK_QUANTUM_STORAGE_6.getItem();
        final ItemStack q7 = NetworkSlimefunItems.NETWORK_QUANTUM_STORAGE_7.getItem();
        final ItemStack q8 = NetworkSlimefunItems.NETWORK_QUANTUM_STORAGE_8.getItem();
        final ItemStack q9 = byId("NTW_QUANTUM_STORAGE_9");
        final ItemStack q10 = byId("NTW_QUANTUM_STORAGE_10");

        add(new StorageUpgradeTable(group, machine(P + "STORAGE_UPGRADE_TABLE", Material.SMITHING_TABLE,
            "Network Storage Upgrade Table",
            "Upgrades Cargo Storage Units.",
            "The unit in the middle of a recipe",
            "keeps its contents."
        ), ex, new ItemStack[]{opticGlass, nanobots, opticGlass, nanobots, NetworkSlimefunItems.NETWORK_QUANTUM_WORKBENCH.getItem(), nanobots, opticGlass, nanobots, opticGlass}));

        // Each tier: {side items, corner items}; the previous unit goes in the middle
        final ItemStack[][] materials = {
            {null, null},
            {opticGlass, q9},
            {opticGlass, q10},
            {SlimefunItems.BOOSTED_URANIUM.item(), q1},
            {SlimefunItems.NETHER_ICE.item(), q2},
            {SlimefunItems.FUEL_BUCKET.item(), q3},
            {star, q3},
            {radStar, q3},
            {opticGlass, q4},
            {opticGlass, q4},
            {opticGlass, q5},
            {q8, q6},
            {q8, q7}
        };
        final NumberFormat format = NumberFormat.getIntegerInstance(Locale.US);
        ItemStack previous = null;
        for (StorageUnitTier tier : StorageUnitTier.values()) {
            final int n = tier.getNumber();
            final String[] lore = {
                "Holds " + tier.getTypes() + " item types,",
                "up to " + format.format(tier.getMaxEach()) + " of each.",
                "Point a Network Monitor at it to",
                "use it from the network.",
                "Keeps its contents when broken."
            };
            final ItemStack[] recipe = n == 1
                ? new ItemStack[]{cable, cable, cable, q1, bridge, q1, cable, cable, cable}
                : cross(materials[n - 1][1], materials[n - 1][0], previous);
            final CargoStorageUnit unit = add(new CargoStorageUnit(group, machine(P + "CARGO_STORAGE_UNIT_" + n, Material.CHISELED_BOOKSHELF,
                "Network Cargo Storage Unit " + n, lore), up, recipe, tier));
            final ItemStack head = texturedHead(UNIT_SKINS[n - 1]);
            add(new CargoStorageUnit(group, Theme.themedSlimefunItemStack(P + "CARGO_STORAGE_UNIT_" + n + "_MODEL", head, Theme.MACHINE,
                "Network Cargo Storage Unit " + n + " (Model)", lore), ex, ring(cable, unit.getItem()), tier));
            previous = unit.getItem();
        }

        final ItemStack unit1 = byId(P + "CARGO_STORAGE_UNIT_1");
        add(new DrawerManager(NetworksItemGroups.NETWORK_ADVANCED, machine(P + "DRAWER_MANAGER", Material.WARPED_WART_BLOCK,
            "Network Drawer Manager",
            "Lists every Cargo Storage Unit on the",
            "network that a monitor can see.",
            "Click one to open it; shift click to pin it."
        ), ex, new ItemStack[]{bridge, unit1, bridge, bridge, unit1, bridge, bridge, unit1, bridge}));

        final ItemStack moverBase = new ItemStack(Material.DEBUG_STICK);
        final ItemMeta moverMeta = moverBase.getItemMeta();
        moverMeta.setMaxStackSize(1);
        moverBase.setItemMeta(moverMeta);
        add(new ItemMover(NetworksItemGroups.TOOLS, Theme.themedSlimefunItemStack(P + "ITEM_MOVER", moverBase, Theme.TOOL,
            "Network Item Mover",
            "Carries one item type in any amount,",
            "to move whole contents between Cargo",
            "Storage Units and Quantum Storages.",
            "",
            MessageFormat.format("{0}Sneak + Right click: {1}take from a storage", Theme.CLICK_INFO, Theme.PASSIVE),
            MessageFormat.format("{0}Right click: {1}put into a storage", Theme.CLICK_INFO, Theme.PASSIVE)
        ), ex, new ItemStack[]{q8, byId(P + "ADVANCED_IMPORT"), q8, byId(P + "ADVANCED_EXPORT"),
            NetworkSlimefunItems.NETWORK_WIRELESS_CONFIGURATOR.getItem(), byId(P + "ADVANCED_EXPORT"), q8, byId(P + "ADVANCED_IMPORT"), q8}));

        final ItemStack monitor = NetworkSlimefunItems.NETWORK_MONITOR.getItem();
        add(new SwitchingMonitor(NetworksItemGroups.NETWORK_ADVANCED, machine(P + "SWITCHING_MONITOR", Material.ITEM_FRAME,
            "Network Switching Monitor",
            "Hang it on a network block: it shows",
            "one item and how many the network has.",
            "",
            MessageFormat.format("{0}Right click with an item: {1}show that item", Theme.CLICK_INFO, Theme.PASSIVE),
            MessageFormat.format("{0}Right click, empty hand: {1}take a stack", Theme.CLICK_INFO, Theme.PASSIVE),
            MessageFormat.format("{0}Right click holding it: {1}put it in", Theme.CLICK_INFO, Theme.PASSIVE),
            MessageFormat.format("{0}Sneak: {1}fill / empty your inventory", Theme.CLICK_INFO, Theme.PASSIVE),
            MessageFormat.format("{0}Sneak + hit: {1}take it down", Theme.CLICK_INFO, Theme.PASSIVE)
        ), ex, new ItemStack[]{monitor, monitor, monitor, bridge, NetworkSlimefunItems.NETWORK_GRID.getItem(), bridge, monitor, monitor, monitor}));
    }

    // endregion

    // region Helpers

    private static <T extends SlimefunItem> T add(@Nonnull T item) {
        ITEMS.add(item);
        return item;
    }

    private static SlimefunItemStack machine(String id, Material material, String name, String... lore) {
        return Theme.themedSlimefunItemStack(id, new ItemStack(material), Theme.MACHINE, name, lore);
    }

    private static String title(String color) {
        final StringBuilder builder = new StringBuilder();
        for (String word : color.split("_")) {
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(word.charAt(0)).append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return builder.toString();
    }

    private static ItemStack[] ring(ItemStack outer, ItemStack center) {
        return new ItemStack[]{outer, outer, outer, outer, center, outer, outer, outer, outer};
    }

    private static ItemStack[] nine(ItemStack item) {
        return ring(item, item);
    }

    private static ItemStack[] center(ItemStack item) {
        return new ItemStack[]{null, null, null, null, item, null, null, null, null};
    }

    private static ItemStack[] plus(ItemStack corner, ItemStack side, ItemStack center) {
        return new ItemStack[]{corner, side, corner, side, center, side, corner, side, corner};
    }

    private static ItemStack[] cross(ItemStack corner, ItemStack side, ItemStack center) {
        return plus(corner, side, center);
    }

    private static ItemStack[] advanced(ItemStack bridge, ItemStack glass, ItemStack item) {
        return new ItemStack[]{bridge, item, bridge, glass, glass, glass, bridge, item, bridge};
    }

    private static ItemStack[] pair(ItemStack first, ItemStack filler, ItemStack last) {
        return new ItemStack[]{first, filler, filler, filler, filler, filler, filler, filler, last};
    }

    private static ItemStack[] vanillaLine(ItemStack corner, ItemStack cable, ItemStack glass) {
        return new ItemStack[]{corner, cable, corner, glass, glass, glass, corner, cable, corner};
    }

    // endregion
}
