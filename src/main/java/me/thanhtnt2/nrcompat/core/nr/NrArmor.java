package me.thanhtnt2.nrcompat.core.nr;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import net.minecraft.world.item.Item;

public final class NrArmor {
    private final Constructor<?> protectionConstructor;
    private final Method registerProtection;
    private final Method rebuildProtection;
    private final Object noProtection;

    public NrArmor() {
        Class<?> registry = Reflect.cls("igentuman.nr.api.shielding.ArmorProtectionRegistry");
        Class<?> protection = Reflect.cls("igentuman.nr.api.shielding.ArmorProtectionRegistry$Protection");
        try {
            protectionConstructor = protection.getConstructor(double.class, double.class, double.class, double.class, boolean.class);
        } catch (NoSuchMethodException e) {
            throw new ApiMismatchException("ArmorProtectionRegistry.Protection(double x4, boolean) not found");
        }
        try {
            noProtection = protection.getField("NONE").get(null);
            ArmorGuards.setNone(noProtection);
        } catch (ReflectiveOperationException e) {
            throw new ApiMismatchException("ArmorProtectionRegistry.Protection.NONE not found");
        }
        registerProtection = Reflect.staticMethod(registry, "register", Item.class, protection);
        rebuildProtection = Reflect.staticMethod(registry, "rebuild");
    }

    public void register(Item item, double xray, double alpha, double beta, double neutron, boolean gas) throws ReflectiveOperationException {
        registerProtection.invoke(null, item, protectionConstructor.newInstance(xray, alpha, beta, neutron, gas));
    }

    /** The value NR itself uses for "this item protects against nothing". */
    public Object none() {
        return noProtection;
    }

    public void rebuild() throws ReflectiveOperationException {
        rebuildProtection.invoke(null);
    }
}
