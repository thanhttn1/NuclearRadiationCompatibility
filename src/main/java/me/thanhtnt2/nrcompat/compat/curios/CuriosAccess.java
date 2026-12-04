package me.thanhtnt2.nrcompat.compat.curios;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class CuriosAccess {
    private record Handles(Method inventoryOf, Method findFirst, Method stackOf) {}

    private record Seen(WeakReference<Player> player, int tick, boolean equipped) {}

    // the HUD asks every frame, the answer only changes with the inventory
    private static final Map<Class<?>, Seen> SEEN = new ConcurrentHashMap<>();
    private static volatile Handles handles;
    private static volatile boolean broken;

    private CuriosAccess() {}

    /** Throws ApiMismatchException when the Curios API is not the expected one. */
    public static void verify() {
        handles();
    }

    /** Works on a client that never ran a server module, so the HUD does not depend on module state. */
    public static boolean hasEquippedCached(Player player, Class<?> itemClass) {
        if (broken) return false;
        Seen seen = SEEN.get(itemClass);
        if (seen != null && seen.player().get() == player && seen.tick() == player.tickCount) return seen.equipped();
        boolean equipped = !findEquipped(player, itemClass).isEmpty();
        SEEN.put(itemClass, new Seen(new WeakReference<>(player), player.tickCount, equipped));
        return equipped;
    }

    public static ItemStack findEquipped(LivingEntity entity, Class<?> itemClass) {
        if (broken) return ItemStack.EMPTY;
        try {
            Handles current = handles();
            Optional<?> inventory = (Optional<?>) current.inventoryOf().invoke(null, entity);
            if (inventory.isEmpty()) return ItemStack.EMPTY;
            Predicate<ItemStack> matches = stack -> itemClass.isInstance(stack.getItem());
            Optional<?> found = (Optional<?>) current.findFirst().invoke(inventory.get(), matches);
            return found.isEmpty() ? ItemStack.EMPTY : (ItemStack) current.stackOf().invoke(found.get());
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
            NuclearRadiationCompatibility.LOGGER.warn("[curios] the Curios API is not what was expected, Curios slots are ignored from now on", e);
            return ItemStack.EMPTY;
        }
    }

    private static Handles handles() {
        Handles current = handles;
        if (current != null) return current;
        Class<?> api = Reflect.cls("top.theillusivec4.curios.api.CuriosApi");
        Class<?> inventory = Reflect.cls("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
        Class<?> result = Reflect.cls("top.theillusivec4.curios.api.SlotResult");
        current = new Handles(
                Reflect.staticMethod(api, "getCuriosInventory", LivingEntity.class),
                Reflect.method(inventory, "findFirstCurio", Predicate.class),
                Reflect.method(result, "stack"));
        handles = current;
        return current;
    }
}
