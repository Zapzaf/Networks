package io.github.sefiraat.networks.slimefun.network.crafting;

import io.github.sefiraat.networks.slimefun.network.grid.AbstractNewStyleGrid;
import io.github.sefiraat.networks.utils.Keys;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.attributes.DistinctiveItem;
import io.github.thebusybiscuit.slimefun4.implementation.items.blocks.UnplaceableBlock;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A blueprint for one machine's recipes. Blank until a matching recipe encoder writes a recipe to it;
 * identical blueprints stack, which the advanced auto crafters use as their batch size.
 */
public class TypedBlueprint extends UnplaceableBlock implements DistinctiveItem {

    public static final NamespacedKey DATA_KEY = Keys.newKey("typed_blueprint");
    private static final NamespacedKey KIND = Keys.newKey("kind");
    private static final NamespacedKey OUTPUT = Keys.newKey("output");
    private static final NamespacedKey SIZE = Keys.newKey("size");

    private final RecipeKind kind;

    @ParametersAreNonnullByDefault
    public TypedBlueprint(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe, ItemStack recipeOutput, RecipeKind kind) {
        super(itemGroup, item, recipeType, recipe, recipeOutput);
        this.kind = kind;
    }

    @Nonnull
    public RecipeKind getKind() {
        return kind;
    }

    @Override
    public boolean canStack(@Nonnull ItemMeta itemMetaOne, @Nonnull ItemMeta itemMetaTwo) {
        return itemMetaOne.getPersistentDataContainer().equals(itemMetaTwo.getPersistentDataContainer());
    }

    private static NamespacedKey slotKey(int slot) {
        return Keys.newKey("in" + slot);
    }

    /**
     * Writes the recipe to the blueprint, with lore listing it.
     */
    public static void write(@Nonnull ItemStack blueprint, @Nonnull RecipeKind kind, @Nonnull RecipeKind.MachineRecipe recipe) {
        final ItemMeta meta = blueprint.getItemMeta();
        final PersistentDataContainer data = meta.getPersistentDataContainer().getAdapterContext().newPersistentDataContainer();
        data.set(KIND, PersistentDataType.STRING, kind.name());
        data.set(OUTPUT, PersistentDataType.BYTE_ARRAY, recipe.output().serializeAsBytes());
        data.set(SIZE, PersistentDataType.INTEGER, recipe.inputs().length);
        for (int i = 0; i < recipe.inputs().length; i++) {
            final ItemStack input = recipe.inputs()[i];
            if (input != null) {
                data.set(slotKey(i), PersistentDataType.BYTE_ARRAY, input.serializeAsBytes());
            }
        }
        meta.getPersistentDataContainer().set(DATA_KEY, PersistentDataType.TAG_CONTAINER, data);

        final List<String> lore = new ArrayList<>();
        lore.add(Theme.CLICK_INFO + "Encoded " + kind.getDisplayName() + " recipe");
        for (ItemStack input : recipe.inputs()) {
            if (input == null) {
                if (kind.isShaped()) {
                    lore.add(Theme.PASSIVE + "  -");
                }
                continue;
            }
            lore.add(Theme.PASSIVE + "  " + input.getAmount() + " x " + title(input));
        }
        lore.add("");
        lore.add(Theme.CLICK_INFO + "Makes " + Theme.PASSIVE + recipe.output().getAmount() + " x " + title(recipe.output()));
        meta.setLore(lore);
        blueprint.setItemMeta(meta);
    }

    /**
     * The recipe on a blueprint of the given kind, or null if blank, of another kind, or unreadable.
     */
    @Nullable
    public static RecipeKind.MachineRecipe read(@Nullable ItemStack blueprint, @Nonnull RecipeKind kind) {
        if (blueprint == null || !blueprint.hasItemMeta() || !(SlimefunItem.getByItem(blueprint) instanceof TypedBlueprint typed) || typed.kind != kind) {
            return null;
        }
        final PersistentDataContainer data = blueprint.getItemMeta().getPersistentDataContainer().get(DATA_KEY, PersistentDataType.TAG_CONTAINER);
        if (data == null || !kind.name().equals(data.get(KIND, PersistentDataType.STRING))) {
            return null;
        }
        try {
            final byte[] output = data.get(OUTPUT, PersistentDataType.BYTE_ARRAY);
            final Integer size = data.get(SIZE, PersistentDataType.INTEGER);
            if (output == null || size == null || size < 1 || size > 9) {
                return null;
            }
            final ItemStack[] inputs = new ItemStack[size];
            for (int i = 0; i < size; i++) {
                final byte[] bytes = data.get(slotKey(i), PersistentDataType.BYTE_ARRAY);
                inputs[i] = bytes == null ? null : ItemStack.deserializeBytes(bytes);
            }
            return new RecipeKind.MachineRecipe(inputs, ItemStack.deserializeBytes(output));
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Nonnull
    private static String title(@Nonnull ItemStack item) {
        final String name = AbstractNewStyleGrid.nameOf(item);
        final StringBuilder builder = new StringBuilder();
        for (String word : name.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        }
        return builder.toString();
    }
}
