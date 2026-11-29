package me.thanhtnt2.nrcompat.core.nr;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.api.tag.NrcTags;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ContentCatalog {
    private static final double LN2 = Math.log(2.0D);
    public static final double SECONDS_PER_YEAR = 31_557_600.0D;

    /** Element to add. Quality weights are the ones NR uses for its own isotopes. */
    public record IsotopeDef(String id, float xray, float alpha, float beta, float neutron, double halfLifeSeconds) {}

    /** Item path fragment to isotope id. First match wins, so list the long names first. */
    public record Rule(String pathFragment, String isotopeId) {}

    private ContentCatalog() {}

    /** @return how many isotopes were new */
    public static int registerIsotopes(List<IsotopeDef> definitions) throws ReflectiveOperationException {
        Class<?> builder = Reflect.cls("igentuman.nr.api.isotope.IsotopeBuilder");
        Class<?> registry = Reflect.cls("igentuman.nr.api.isotope.IsotopeRegistry");
        Method create = Reflect.staticMethod(builder, "create", String.class);
        Method xray = Reflect.method(builder, "xray", float.class);
        Method alpha = Reflect.method(builder, "alpha", float.class);
        Method beta = Reflect.method(builder, "beta", float.class);
        Method neutron = Reflect.method(builder, "neutron", float.class);
        Method halfLife = Reflect.method(builder, "halfLife", long.class);
        Method quality = Reflect.method(builder, "quality", float.class, float.class, float.class, float.class);
        Method register = Reflect.method(builder, "register");
        Method contains = Reflect.staticMethod(registry, "contains", String.class);
        int added = 0;
        for (IsotopeDef def : definitions) {
            if ((Boolean) contains.invoke(null, def.id())) continue;
            Object b = create.invoke(null, def.id());
            xray.invoke(b, def.xray());
            alpha.invoke(b, def.alpha());
            beta.invoke(b, def.beta());
            neutron.invoke(b, def.neutron());
            halfLife.invoke(b, Math.max(1L, (long) (def.halfLifeSeconds() * 20.0D)));
            quality.invoke(b, 1.0F, 1.0F, 20.0F, 10.0F);
            register.invoke(b);
            added++;
        }
        return added;
    }

    /**
     * Binds every item of the given namespaces that carries HBM radiation to an isotope, using HBM's own hazard value.
     * @return how many bindings were new
     */
    public static int registerHbmItemBindings(Set<String> namespaces, List<Rule> rules) throws ReflectiveOperationException {
        Class<?> hazardSystem = Reflect.cls("com.hbm.hazard.HazardSystem");
        Class<?> hazardRegistry = Reflect.cls("com.hbm.hazard.HazardRegistry");
        Class<?> hazardType = Reflect.cls("com.hbm.hazard.type.IHazardType");
        Object radiation = hazardRegistry.getField("RADIATION").get(null);
        Method hazardLevel = Reflect.staticMethod(hazardSystem, "getHazardLevelFromStack", ItemStack.class, hazardType);
        return registerItemBindings(namespaces, stack -> readHazard(hazardLevel, stack, radiation), Settings.contentItemBqPerRad, Settings.hbmIsotope, rules);
    }

    /**
     * Binds items to isotopes with a value read from another mod. A null namespace set means every item.
     * @return how many bindings were new
     */
    public static int registerItemBindings(Set<String> namespaces, ToDoubleFunction<ItemStack> valueOf, double bqPerValue, String fallbackIsotope, List<Rule> rules)
            throws ReflectiveOperationException {
        Class<?> bindings = Reflect.cls("igentuman.nr.api.binding.Bindings");
        Class<?> bindingBuilder = Reflect.cls("igentuman.nr.api.binding.RadiationBindingBuilder");
        Class<?> isotopeRegistry = Reflect.cls("igentuman.nr.api.isotope.IsotopeRegistry");
        Class<?> isotopeClass = Reflect.cls("igentuman.nr.api.isotope.Isotope");
        Method existing = Reflect.staticMethod(bindings, "getItem", ResourceLocation.class);
        Method rebuild = Reflect.staticMethod(bindings, "rebuild");
        Method create = Reflect.staticMethod(bindingBuilder, "create");
        Method item = Reflect.method(bindingBuilder, "item", ResourceLocation.class);
        Method isotope = Reflect.method(bindingBuilder, "isotope", String.class, double.class);
        Method register = Reflect.method(bindingBuilder, "register");
        Method isotopeGet = Reflect.staticMethod(isotopeRegistry, "get", String.class);
        Method halfLifeTicks = Reflect.method(isotopeClass, "halfLifeTicks");

        int added = 0;
        for (Map.Entry<ResourceKey<Item>, Item> entry : BuiltInRegistries.ITEM.entrySet()) {
            ResourceLocation id = entry.getKey().location();
            if (namespaces != null && !namespaces.contains(id.getNamespace())) continue;
            if (existing.invoke(null, id) != null) continue;
            ItemStack stack = new ItemStack(entry.getValue());
            if (stack.is(NrcTags.Items.BINDING_EXCLUDED)) continue;
            double value = valueOf.applyAsDouble(stack);
            if (value <= 1.0E-4D) continue;
            String isotopeId = isotopeFor(id.getPath(), rules, fallbackIsotope);
            Object resolved = isotopeGet.invoke(null, isotopeId);
            if (resolved == null) {
                isotopeId = fallbackIsotope;
                resolved = isotopeGet.invoke(null, isotopeId);
                if (resolved == null) continue;
            }
            double halfLifeSeconds = Math.max(1.0D, ((Number) halfLifeTicks.invoke(resolved)).longValue() / 20.0D);
            double atoms = Math.min(1.0E30D, value * bqPerValue * halfLifeSeconds / LN2);
            Object binding = create.invoke(null);
            item.invoke(binding, id);
            isotope.invoke(binding, isotopeId, atoms);
            register.invoke(binding);
            added++;
        }
        if (added > 0) rebuild.invoke(null);
        if (Settings.debug) NuclearRadiationCompatibility.LOGGER.info("{} new item bindings in {}", added, namespaces);
        return added;
    }

    private static double readHazard(Method hazardLevel, ItemStack stack, Object radiation) {
        try {
            return ((Number) hazardLevel.invoke(null, stack, radiation)).doubleValue();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0.0D; // some hazards need a world to be read, such an item is simply not bound
        }
    }

    private static String isotopeFor(String itemPath, List<Rule> rules, String fallbackIsotope) {
        String normalized = itemPath.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
        for (Rule rule : rules) {
            if (normalized.contains(rule.pathFragment())) return rule.isotopeId();
        }
        return fallbackIsotope;
    }
}
