package me.thanhtnt2.nrcompat.compat.gregtech.guard;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class GtApi {
    private static final String ROOT = "com.gregtechceu.gtceu.";
    private static final double BUCKET_UNITS = 1000.0D / 144.0D; // a bucket holds about seven ingots of fluid
    private static final TagKey<Item> PPE_ARMOR = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("gtceu", "ppe_armor"));

    private final Method validHazardMaterial;
    private final Method getProperty;
    private final Object hazardKey;
    private final Object nullMaterial;
    private final Field conditionField;
    private final Field conditionNameField;
    private final Field triggerField;
    private final Method triggerName;
    private final Field derivativesField;
    private final Field multiplierField;
    private final Method materialEntry;
    private final Method entryPrefix;
    private final Method prefixAmount;
    private final long unitAmount;
    private final Class<?> armorComponentItem;
    private final Method armorLogic;
    private final Method logicIsPpe;
    private final Object configGameplay;
    private final Field hazardsEnabled;
    private final Field universalHazards;

    public GtApi() {
        Class<?> material = Reflect.cls(ROOT + "api.material.material.Material");
        Class<?> propertyKey = Reflect.cls(ROOT + "api.material.material.properties.PropertyKey");
        Class<?> hazardProperty = Reflect.cls(ROOT + "api.material.material.properties.HazardProperty");
        Class<?> trigger = Reflect.cls(ROOT + "api.material.material.properties.HazardProperty$HazardTrigger");
        Class<?> condition = Reflect.cls(ROOT + "api.medicalcondition.MedicalCondition");
        Class<?> chemicalHelper = Reflect.cls(ROOT + "api.material.ChemicalHelper");
        Class<?> entry = Reflect.cls(ROOT + "api.material.material.stack.MaterialEntry");
        Class<?> prefix = Reflect.cls(ROOT + "api.tag.TagPrefix");
        Class<?> values = Reflect.cls(ROOT + "api.GTValues");
        Class<?> materials = Reflect.cls(ROOT + "data.material.GTMaterials");
        Class<?> logic = Reflect.cls(ROOT + "api.item.armor.IArmorLogic");
        Class<?> config = Reflect.cls(ROOT + "config.ConfigHolder");
        armorComponentItem = Reflect.cls(ROOT + "api.item.armor.ArmorComponentItem");

        validHazardMaterial = Reflect.staticMethod(hazardProperty, "getValidHazardMaterial", ItemStack.class);
        getProperty = Reflect.method(material, "getProperty", propertyKey);
        hazardKey = staticValue(propertyKey, "HAZARD");
        nullMaterial = staticValue(materials, "NULL");
        conditionField = Reflect.field(hazardProperty, "condition");
        conditionNameField = Reflect.field(condition, "name");
        triggerField = Reflect.field(hazardProperty, "hazardTrigger");
        triggerName = Reflect.method(trigger, "name");
        derivativesField = Reflect.field(hazardProperty, "applyToDerivatives");
        multiplierField = Reflect.field(hazardProperty, "progressionMultiplier");
        materialEntry = Reflect.staticMethod(chemicalHelper, "getMaterialEntry", net.minecraft.world.level.ItemLike.class);
        entryPrefix = Reflect.method(entry, "tagPrefix");
        prefixAmount = Reflect.method(prefix, "getMaterialAmount", material);
        unitAmount = ((Number) read(Reflect.field(values, "M"), null)).longValue();
        armorLogic = Reflect.method(armorComponentItem, "getArmorLogic");
        logicIsPpe = Reflect.method(logic, "isPPE");
        Object holder = read(Reflect.field(config, "INSTANCE"), null);
        configGameplay = read(Reflect.field(config, "gameplay"), holder);
        Class<?> gameplay = Reflect.cls(ROOT + "config.ConfigHolder$GameplayConfigs");
        hazardsEnabled = Reflect.field(gameplay, "hazardsEnabled");
        universalHazards = Reflect.field(gameplay, "universalHazards");
        if (unitAmount <= 0L) throw new ApiMismatchException("GTValues.M is not positive");
    }

    private static Object staticValue(Class<?> owner, String name) {
        return read(Reflect.field(owner, name), null);
    }

    private static Object read(Field field, Object target) {
        try {
            Object value = field.get(target);
            if (value == null) throw new ApiMismatchException("field is null: " + field.getDeclaringClass().getName() + "#" + field.getName());
            return value;
        } catch (IllegalAccessException e) {
            throw new ApiMismatchException("field is not readable: " + field.getName());
        }
    }

    /** GregTech's own decision which material an item is hazardous for, or the null material. */
    public Object hazardMaterialOf(ItemStack stack) throws ReflectiveOperationException {
        return validHazardMaterial.invoke(null, stack);
    }

    public boolean isNullMaterial(Object material) {
        return material == null || material == nullMaterial;
    }

    public Object hazardOf(Object material) throws ReflectiveOperationException {
        return getProperty.invoke(material, hazardKey);
    }

    /** GregTech has no radiation flag. radioactiveHazard() is the only builder that gives a carcinogen for any contact and passes it to derivatives. */
    public boolean isRadioactive(Object hazard) throws ReflectiveOperationException {
        if (hazard == null || !derivativesField.getBoolean(hazard)) return false;
        String condition = (String) conditionNameField.get(conditionField.get(hazard));
        String trigger = (String) triggerName.invoke(triggerField.get(hazard));
        return "carcinogen".equals(condition) && "any".equals(trigger);
    }

    public double multiplierOf(Object hazard) throws ReflectiveOperationException {
        return multiplierField.getFloat(hazard);
    }

    /** Ingots worth of material in the stack, so a nugget counts less than a block. */
    public double unitsOf(ItemStack stack, Object material) throws ReflectiveOperationException {
        if (stack.getItem() instanceof BucketItem) return BUCKET_UNITS;
        Object prefix = entryPrefix.invoke(materialEntry.invoke(null, stack.getItem()));
        if (prefix == null) return 1.0D;
        long amount = ((Number) prefixAmount.invoke(prefix, material)).longValue();
        return amount > 0L ? (double) amount / unitAmount : 1.0D;
    }

    public boolean isProtectiveArmor(ItemStack stack) throws ReflectiveOperationException {
        if (!(stack.getItem() instanceof ArmorItem)) return false;
        if (stack.is(PPE_ARMOR)) return true;
        if (!armorComponentItem.isInstance(stack.getItem())) return false;
        return (Boolean) logicIsPpe.invoke(armorLogic.invoke(stack.getItem()));
    }

    public boolean hazardsEnabled() throws IllegalAccessException {
        return hazardsEnabled.getBoolean(configGameplay);
    }

    public boolean universalHazards() throws IllegalAccessException {
        return universalHazards.getBoolean(configGameplay);
    }

    public Object nullMaterial() {
        return nullMaterial;
    }
}
