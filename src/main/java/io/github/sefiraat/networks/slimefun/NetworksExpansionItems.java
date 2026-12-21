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
import io.github.sefiraat.networks.slimefun.network.transfer.SmartTransfer;
import io.github.sefiraat.networks.slimefun.network.transfer.TransferMachine;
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

    // Menu layouts (see TransferMachine.Spec)
    private static final String[] PUSHER = {"BBBBBBBBB", "BBnBBuBTB", "BwBeBBttt", "BBsBBdBBB", "BBBBBBBBB"};
    private static final String[] MORE_PUSHER = {"BBBBBBBBB", "BBnBBuBTB", "BwBeBBttt", "BBsBBdttt", "BBBBBBttt"};
    private static final String[] BEST_PUSHER = {"BBBBBBBTB", "BBnBButtt", "BwBeBBttt", "BBsBBdttt", "BBBBBBttt"};
    private static final String[] GRABBER = {"BBBBBBBBB", "BBBnBBuBB", "BBwBeBBBB", "BBBsBBdBB", "BBBBBBBBB"};
    private static final String[] TRANSFER = {"BnuTttttt", "wBeTttttt", "BsdTttttt", "BBBTttttt", "BBBTttttt", "BBBTttttt"};
    private static final String[] ADV_PUSHER = {"BBBBBBBBB", "BBnBBuBTB", "BwBeBBttt", "oBsBBdBBB", "pqrBBBBBB"};
    private static final String[] ADV_MORE_PUSHER = {"BBBBBBBBB", "BBnBBuBTB", "BwBeBBttt", "oBsBBdttt", "pqrBBBttt"};
    private static final String[] ADV_BEST_PUSHER = {"BBBBBBBTB", "BBnBButtt", "BwBeBBttt", "oBsBBdttt", "pqrBBBttt"};
    private static final String[] ADV_GRABBER = {"BBBBBBBBB", "BBBnBBuBB", "BBwBeBBBB", "oBBsBBdBB", "pqrBBBBBB"};
    private static final String[] ADV_TRANSFER = {"BnuTttttt", "wBeTttttt", "BsdTttttt", "BBBTttttt", "oBBTttttt", "pqrTttttt"};
    private static final String[] VANILLA_PUSHER = {"BBBBBBBBB", "BBnBBuBBB", "BwBeBBttt", "BBsBBdBBB", "BBBBBBBBB"};
    private static final String[] ADV_VANILLA_GRABBER = {"BBBBBBBBB", "BBnBBuBBB", "BwBeBBBBB", "oBsBBdBBB", "pqrBBBBBB"};
    private static final String[] ADV_VANILLA_PUSHER = {"BnuBBBBBB", "wBeBTTTTT", "BsdBTtttT", "BBBBTtttT", "oBBBTTTTT", "pqrBBBBBB"};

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
        return add(new TransferMachine(group, stack, TYPE, recipe, spec)).getItem();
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
