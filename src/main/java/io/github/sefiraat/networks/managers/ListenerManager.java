package io.github.sefiraat.networks.managers;

import io.github.sefiraat.networks.Networks;
import io.github.sefiraat.networks.listeners.ExplosiveToolListener;
import io.github.sefiraat.networks.listeners.SyncListener;

import org.bukkit.event.Listener;

public class ListenerManager {

    public ListenerManager() {
        addListener(new ExplosiveToolListener());
        addListener(new SyncListener());
        addListener(new io.github.sefiraat.networks.slimefun.network.expansion.FacingPresetTool.PlaceListener());
        addListener(new io.github.sefiraat.networks.slimefun.network.grid.HangingGridNewStyle.FrameListener());
        addListener(new io.github.sefiraat.networks.slimefun.network.storage.SwitchingMonitor.FrameListener());
    }

    private void addListener(Listener listener) {
        Networks.getPluginManager().registerEvents(listener, Networks.getInstance());
    }
}
