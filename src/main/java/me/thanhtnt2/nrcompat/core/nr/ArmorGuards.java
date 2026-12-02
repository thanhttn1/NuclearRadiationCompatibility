package me.thanhtnt2.nrcompat.core.nr;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ArmorGuards {
    private static final Map<String, Map<Item, Predicate<ItemStack>>> BY_OWNER = new ConcurrentHashMap<>();
    private static volatile Map<Item, Predicate<ItemStack>> merged = Map.of();
    private static volatile Object noProtection;

    private ArmorGuards() {}

    /** Replaces everything one compat guards. A guarded item protects only while its predicate says "usable". */
    public static synchronized void set(String owner, Map<Item, Predicate<ItemStack>> usable) {
        if (usable.isEmpty()) BY_OWNER.remove(owner);
        else BY_OWNER.put(owner, Map.copyOf(usable));
        Map<Item, Predicate<ItemStack>> all = new HashMap<>();
        BY_OWNER.values().forEach(all::putAll);
        merged = Map.copyOf(all);
    }

    public static void clear(String owner) {
        set(owner, new HashMap<>());
    }

    static void setNone(Object value) {
        noProtection = value;
    }

    public static Object none() {
        return noProtection;
    }

    /** Called from the hot armor lookup of Nuclear Radiation, so the common case is one map miss. */
    public static boolean blocked(ItemStack stack) {
        Predicate<ItemStack> usable = merged.get(stack.getItem());
        return usable != null && !usable.test(stack);
    }
}
