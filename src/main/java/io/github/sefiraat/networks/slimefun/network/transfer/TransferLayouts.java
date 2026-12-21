package io.github.sefiraat.networks.slimefun.network.transfer;

import lombok.experimental.UtilityClass;

/**
 * Menu layouts of the transfer machines, one string of 9 characters per row.
 * B background, T template background, t template, n s e w u d directions,
 * p minus, q amount, r plus, o transport mode (see {@link TransferMachine.Spec}).
 */
@UtilityClass
public class TransferLayouts {

    public static final String[] PUSHER = {"BBBBBBBBB", "BBnBBuBTB", "BwBeBBttt", "BBsBBdBBB", "BBBBBBBBB"};
    public static final String[] MORE_PUSHER = {"BBBBBBBBB", "BBnBBuBTB", "BwBeBBttt", "BBsBBdttt", "BBBBBBttt"};
    public static final String[] BEST_PUSHER = {"BBBBBBBTB", "BBnBButtt", "BwBeBBttt", "BBsBBdttt", "BBBBBBttt"};
    public static final String[] GRABBER = {"BBBBBBBBB", "BBBnBBuBB", "BBwBeBBBB", "BBBsBBdBB", "BBBBBBBBB"};
    public static final String[] TRANSFER = {"BnuTttttt", "wBeTttttt", "BsdTttttt", "BBBTttttt", "BBBTttttt", "BBBTttttt"};
    public static final String[] ADV_PUSHER = {"BBBBBBBBB", "BBnBBuBTB", "BwBeBBttt", "oBsBBdBBB", "pqrBBBBBB"};
    public static final String[] ADV_MORE_PUSHER = {"BBBBBBBBB", "BBnBBuBTB", "BwBeBBttt", "oBsBBdttt", "pqrBBBttt"};
    public static final String[] ADV_BEST_PUSHER = {"BBBBBBBTB", "BBnBButtt", "BwBeBBttt", "oBsBBdttt", "pqrBBBttt"};
    public static final String[] ADV_GRABBER = {"BBBBBBBBB", "BBBnBBuBB", "BBwBeBBBB", "oBBsBBdBB", "pqrBBBBBB"};
    public static final String[] ADV_TRANSFER = {"BnuTttttt", "wBeTttttt", "BsdTttttt", "BBBTttttt", "oBBTttttt", "pqrTttttt"};
    public static final String[] VANILLA_PUSHER = {"BBBBBBBBB", "BBnBBuBBB", "BwBeBBttt", "BBsBBdBBB", "BBBBBBBBB"};
    public static final String[] ADV_VANILLA_GRABBER = {"BBBBBBBBB", "BBnBBuBBB", "BwBeBBBBB", "oBsBBdBBB", "pqrBBBBBB"};
    public static final String[] ADV_VANILLA_PUSHER = {"BnuBBBBBB", "wBeBTTTTT", "BsdBTtttT", "BBBBTtttT", "oBBBTTTTT", "pqrBBBBBB"};
}
