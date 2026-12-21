package io.github.sefiraat.networks.network.barrel;

import io.github.sefiraat.networks.network.stackcaches.BarrelIdentity;
import io.github.sefiraat.networks.network.stackcaches.ItemRequest;
import io.github.sefiraat.networks.slimefun.network.storage.CargoStorageUnit;
import io.github.sefiraat.networks.slimefun.network.storage.StorageUnitData;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * One item type held by a Cargo Storage Unit, as the network sees it.
 * Withdrawals and deposits go by item, never by slot, so a barrel made before the unit changed stays safe.
 */
public class StorageUnitBarrel extends BarrelIdentity {

    private final StorageUnitData data;

    public StorageUnitBarrel(@Nonnull Location location, @Nonnull ItemStack itemStack, int amount, @Nonnull StorageUnitData data) {
        super(location, itemStack, amount, BarrelType.STORAGE_UNIT);
        this.data = data;
    }

    @Nonnull
    public StorageUnitData getData() {
        return data;
    }

    /**
     * The amount held now, not when the barrel was listed: units change many times a tick.
     */
    @Override
    public int getAmount() {
        return data.getAmount(getItemStack());
    }

    @Override
    @Nullable
    public ItemStack requestItem(@Nonnull ItemRequest itemRequest) {
        return data.withdraw(getItemStack(), itemRequest.getAmount());
    }

    @Override
    public void depositItemStack(ItemStack[] itemsToDeposit) {
        for (ItemStack itemStack : itemsToDeposit) {
            data.deposit(itemStack, false);
        }
    }

    @Override
    public int getInputSlot() {
        return CargoStorageUnit.INPUT_SLOT;
    }

    @Override
    public int getOutputSlot() {
        return -1;
    }
}
