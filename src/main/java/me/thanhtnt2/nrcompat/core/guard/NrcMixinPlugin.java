package me.thanhtnt2.nrcompat.core.guard;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import me.thanhtnt2.nrcompat.core.guard.TargetShape.Method;

public final class NrcMixinPlugin implements IMixinConfigPlugin {
    private static final String POS = "Lnet/minecraft/core/BlockPos;";
    private static final String ENTITY = "Lnet/minecraft/world/entity/Entity;";
    private static final String LIVING = "Lnet/minecraft/world/entity/LivingEntity;";
    private static final String SERVER_LEVEL = "Lnet/minecraft/server/level/ServerLevel;";

    private static final String HBM_RADIATION = "com.hbm.handler.radiation.RadiationSystemNT";
    private static final String AC_EFFECT = "com.github.alexmodguy.alexscaves.server.potion.IrradiatedEffect";
    private static final String AC_ITEM = "com.github.alexmodguy.alexscaves.server.item.RadioactiveItem";
    private static final String AC_BLOCK_ITEM = "com.github.alexmodguy.alexscaves.server.item.RadioactiveBlockItem";
    private static final String INVENTORY_TICK = "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;" + ENTITY + "IZ)V";
    private static final String ADPOTHER = "com.endertech.minecraft.mods.adpother.AdPother";
    private static final String NR_PROTECTION = "igentuman.nr.api.shielding.ArmorProtectionRegistry";
    private static final String SQ_SICKNESS = "com.sqc.nuclearsq.radiation.RadiationSickness";
    private static final String BURNT_BRIDGE = "net.pixelbank.burnt.compat.AdPotherBridge";
    private static final String FIRE_HOOK_ARGS = "(Lnet/minecraft/world/level/LevelAccessor;" + POS + "Lnet/minecraft/world/level/block/state/BlockState;)V";
    private static final String BA_PACKAGE = "net.pixelbank.burntadditions.block.";
    private static final String BA_FIRES = BA_PACKAGE + "SoulFireBlock|" + BA_PACKAGE + "FlamingTarBlock|" + BA_PACKAGE + "DevilFlamesBlock|" + BA_PACKAGE + "SoulFlamesGroundBlock";
    private static final String BLOCK_TICK = "(Lnet/minecraft/world/level/block/state/BlockState;" + SERVER_LEVEL + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V";
    private static final String NUKE_BAY_BOMB = "com.lorez.nuke_bay.neoforge.files.entity.bullet.TinyNuke";
    private static final String GT_HAZARD = "com.gregtechceu.gtceu.api.material.material.properties.HazardProperty";
    private static final String GT_MATERIAL = "Lcom/gregtechceu/gtceu/api/material/material/Material;";
    private static final String NR_HUD = "igentuman.nr.client.RadiationHudLayer";
    private static final String HUD_QUERY = "(Lnet/minecraft/world/entity/player/Player;Ljava/lang/Class;)Z";
    private static final BooleanSupplier GT_NATIVE = NativeChecks::gregtech;
    private static final String MEK_MANAGER = "mekanism.common.lib.radiation.RadiationManager";

    /** What one mixin needs: switch, target class, required methods and a test for "already done by the original mod". */
    private record Rule(String switchKey, String target, List<Method> methods, BooleanSupplier nativeCompat) {}

    private static final BooleanSupplier HBM_NATIVE = NativeChecks::hbm;
    private static final BooleanSupplier MEK_NATIVE = NativeChecks::mekanism;
    private static final BooleanSupplier CROWNS_NATIVE = NativeChecks::crowns;
    private static final BooleanSupplier NEVER = () -> false;

    private static final Map<String, Rule> RULES = Map.ofEntries(
            Map.entry("HbmRadiationSystemMixin", new Rule(EarlyConfig.HBM, HBM_RADIATION, List.of(
                    new Method("getRadForCoord", "(" + SERVER_LEVEL + POS + ")D"),
                    new Method("setRadForCoord", "(" + SERVER_LEVEL + POS + "D)V"),
                    new Method("incrementRad", "(" + SERVER_LEVEL + POS + "DD)V"),
                    new Method("decrementRad", "(" + SERVER_LEVEL + POS + "D)V"),
                    new Method("tickServer", "(Lnet/minecraft/server/MinecraftServer;)V")), HBM_NATIVE)),
            Map.entry("HbmRadImmuneMixin", new Rule(EarlyConfig.HBM, "com.hbm.util.ContaminationUtil", List.of(
                    new Method("isRadImmune", "(" + ENTITY + ")Z")), HBM_NATIVE)),
            Map.entry("MekRadiationLevelMixin", new Rule(EarlyConfig.MEKANISM, MEK_MANAGER, List.of(
                    new Method("getRadiationLevel", "(" + ENTITY + ")D"),
                    new Method("getRadiationLevelAndMaxMagnitude", "(" + ENTITY + ")Lmekanism/common/lib/radiation/LevelAndMaxMagnitude;")), MEK_NATIVE)),
            Map.entry("MekRadiationEntityMixin", new Rule(EarlyConfig.MEKANISM, "mekanism.common.lib.radiation.capability.RadiationEntity", List.of(
                    new Method("update", "()V")), MEK_NATIVE)),
            Map.entry("CrownsAssemblyTickMixin", new Rule(EarlyConfig.CROWNS, "com.rae.crowns.content.nuclear.fuel_assembly.AssemblyBlockEntity", List.of(
                    new Method("tick", "()V"),
                    new Method("getRadioactiveActivity", "()F")), CROWNS_NATIVE)),
            Map.entry("NrNearbyRadiusCapMixin", new Rule(EarlyConfig.NR_OPTIMIZATIONS, "igentuman.nr.radiation.simulation.entity.EntityDoseProcessor", List.of(
                    new Method("computeNearbyEntities", "(" + SERVER_LEVEL + LIVING + "DDLigentuman/nr/api/shielding/ArmorProtectionRegistry$Protection;J)"
                            + "Ligentuman/nr/radiation/simulation/entity/EntityDoseProcessor$Dose;")), NEVER)),
            Map.entry("NrMutationThrottleMixin", new Rule(EarlyConfig.NR_OPTIMIZATIONS, "igentuman.nr.radiation.simulation.entity.MutationProcessor", List.of(
                    new Method("tryMutate", "(" + SERVER_LEVEL + LIVING + "Ligentuman/nr/radiation/storage/EntityRadiationData;)V")), NEVER)),
            Map.entry("NrEntityIgnoreMixin", new Rule(EarlyConfig.NR_OPTIMIZATIONS, "igentuman.nr.radiation.simulation.entity.EntityIgnoreFilter", List.of(
                    new Method("shouldSkip", "(" + LIVING + ")Z")), NEVER)),
            Map.entry("AcIrradiatedEffectMixin", new Rule(EarlyConfig.ALEXS_CAVES, AC_EFFECT, List.of(
                    new Method("applyEffectTick", "(" + LIVING + "I)Z")), NEVER)),
            Map.entry("AcRadioactiveItemMixin", new Rule(EarlyConfig.ALEXS_CAVES, AC_ITEM, List.of(
                    new Method("inventoryTick", INVENTORY_TICK)), NEVER)),
            Map.entry("FalloutFurnaceMixin", new Rule(EarlyConfig.POTR, "net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity", List.of(
                    new Method("serverTick", "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;"
                            + "Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;)V")), NEVER)),
            Map.entry("FalloutCampfireMixin", new Rule(EarlyConfig.POTR, "net.minecraft.world.level.block.entity.CampfireBlockEntity", List.of(
                    new Method("cookTick", "(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;"
                            + "Lnet/minecraft/world/level/block/entity/CampfireBlockEntity;)V")), NEVER)),
            Map.entry("FalloutFireMixin", new Rule(EarlyConfig.POTR, "net.minecraft.world.level.block.FireBlock", List.of(
                    new Method("tick", "(Lnet/minecraft/world/level/block/state/BlockState;" + SERVER_LEVEL + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V")), NEVER)),
            Map.entry("ArmorGuardMixin", new Rule(EarlyConfig.ARMOR_GUARD, NR_PROTECTION, List.of(
                    new Method("get", "(Lnet/minecraft/world/item/ItemStack;)L" + NR_PROTECTION.replace('.', '/') + "$Protection;")), NEVER)),
            Map.entry("SqSicknessMixin", new Rule(EarlyConfig.SQ_NUCLEAR, SQ_SICKNESS, List.of(
                    new Method("tick", "(" + SERVER_LEVEL + LIVING + "DJ)V")), NEVER)),
            Map.entry("BurntFireHooksMixin", new Rule(EarlyConfig.BURNT, BURNT_BRIDGE, List.of(
                    new Method("onSmolderingTick", FIRE_HOOK_ARGS),
                    new Method("onBlockIgnited", FIRE_HOOK_ARGS)), NEVER)),
            Map.entry("BurntAdditionsFireMixin", new Rule(EarlyConfig.BURNT_ADDITIONS, BA_FIRES, List.of(new Method("tick", BLOCK_TICK)), NEVER)),
            Map.entry("BurntAdditionsEruptionMixin", new Rule(EarlyConfig.BURNT_ADDITIONS, BA_PACKAGE + "EruptionBlock", List.of(new Method("tick", BLOCK_TICK)), NEVER)),
            Map.entry("GtHazardMixin", new Rule(EarlyConfig.GREGTECH, GT_HAZARD, List.of(
                    new Method("getValidHazardMaterial", "(Lnet/minecraft/world/item/ItemStack;)" + GT_MATERIAL)), GT_NATIVE)),
            Map.entry("NrHudCuriosMixin", new Rule(EarlyConfig.CURIOS, NR_HUD, List.of(
                    new Method("isHeld", HUD_QUERY),
                    new Method("hasInInventory", HUD_QUERY)), NEVER)),
            Map.entry("NukeBayBoomMixin", new Rule(EarlyConfig.NUKES, NUKE_BAY_BOMB, List.of(new Method("boom", "()V")), NEVER)),
            Map.entry("AcRadioactiveBlockItemMixin", new Rule(EarlyConfig.ALEXS_CAVES, AC_BLOCK_ITEM, List.of(
                    new Method("inventoryTick", INVENTORY_TICK)), NEVER)));

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String simpleName = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        Rule rule = RULES.get(simpleName);
        if (rule == null) return reject(simpleName, "no rule registered, refusing to apply an unknown mixin");
        try {
            if (needsAdPother(simpleName) && TargetShape.bytesOf(ADPOTHER) == null) return reject(simpleName, "Pollution of the Realms is not installed");
            if (!anyEnabled(rule.switchKey())) return reject(simpleName, "switched off in the config (" + rule.switchKey() + ")");
            String shapeProblem = TargetShape.firstProblem(shapeTarget(rule, targetClassName), rule.methods());
            if (!shapeProblem.isEmpty()) return reject(simpleName, shapeProblem);
            if (rule.nativeCompat().getAsBoolean()) return reject(simpleName, "the original mod already ships this compat");
        } catch (Throwable t) {
            return reject(simpleName, "guard failed: " + t);
        }
        return true;
    }

    // a rule for a mixin with several targets lists them separated by |, each one is checked on its own
    private static String shapeTarget(Rule rule, String targetClassName) {
        for (String target : rule.target().split("\\|")) {
            if (target.equals(targetClassName)) return target;
        }
        return rule.target().split("\\|")[0];
    }

    // a rule can name several switches separated by |, one of them being on is enough
    private static boolean anyEnabled(String switchKeys) {
        for (String key : switchKeys.split("\\|")) {
            if (EarlyConfig.enabled(key)) return true;
        }
        return false;
    }

    private static boolean needsAdPother(String mixin) {
        return mixin.startsWith("Fallout") || mixin.startsWith("BurntFire");
    }

    private static boolean reject(String mixin, String reason) {
        MixinLedger.skipped(mixin, reason);
        return false;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        MixinLedger.applied(mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1));
    }
}
