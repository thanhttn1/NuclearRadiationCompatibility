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
    private static final String MEK_MANAGER = "mekanism.common.lib.radiation.RadiationManager";

    /** What one mixin needs: switch, target class, required methods and a test for "already done by the original mod". */
    private record Rule(String switchKey, String target, List<Method> methods, BooleanSupplier nativeCompat) {}

    private static final BooleanSupplier HBM_NATIVE = NativeChecks::hbm;
    private static final BooleanSupplier MEK_NATIVE = NativeChecks::mekanism;
    private static final BooleanSupplier CROWNS_NATIVE = NativeChecks::crowns;
    private static final BooleanSupplier NEVER = () -> false;

    private static final Map<String, Rule> RULES = Map.of(
            "HbmRadiationSystemMixin", new Rule(EarlyConfig.HBM_TAKEOVER, HBM_RADIATION, List.of(
                    new Method("getRadForCoord", "(" + SERVER_LEVEL + POS + ")D"),
                    new Method("setRadForCoord", "(" + SERVER_LEVEL + POS + "D)V"),
                    new Method("incrementRad", "(" + SERVER_LEVEL + POS + "DD)V"),
                    new Method("decrementRad", "(" + SERVER_LEVEL + POS + "D)V"),
                    new Method("tickServer", "(Lnet/minecraft/server/MinecraftServer;)V")), HBM_NATIVE),
            "HbmRadImmuneMixin", new Rule(EarlyConfig.HBM_IMMUNITY, "com.hbm.util.ContaminationUtil", List.of(
                    new Method("isRadImmune", "(" + ENTITY + ")Z")), HBM_NATIVE),
            "MekRadiationLevelMixin", new Rule(EarlyConfig.MEKANISM_BRIDGE, MEK_MANAGER, List.of(
                    new Method("getRadiationLevel", "(" + ENTITY + ")D"),
                    new Method("getRadiationLevelAndMaxMagnitude", "(" + ENTITY + ")Lmekanism/common/lib/radiation/LevelAndMaxMagnitude;")), MEK_NATIVE),
            "MekRadiationEntityMixin", new Rule(EarlyConfig.MEKANISM_BRIDGE, "mekanism.common.lib.radiation.capability.RadiationEntity", List.of(
                    new Method("update", "()V")), MEK_NATIVE),
            "CrownsAssemblyTickMixin", new Rule(EarlyConfig.CROWNS_BRIDGE, "com.rae.crowns.content.nuclear.fuel_assembly.AssemblyBlockEntity", List.of(
                    new Method("tick", "()V"),
                    new Method("getRadioactiveActivity", "()F")), CROWNS_NATIVE),
            "NrNearbyRadiusCapMixin", new Rule(EarlyConfig.NR_OPTIMIZATIONS, "igentuman.nr.radiation.simulation.entity.EntityDoseProcessor", List.of(
                    new Method("computeNearbyEntities", "(" + SERVER_LEVEL + LIVING + "DDLigentuman/nr/api/shielding/ArmorProtectionRegistry$Protection;J)"
                            + "Ligentuman/nr/radiation/simulation/entity/EntityDoseProcessor$Dose;")), NEVER),
            "NrMutationThrottleMixin", new Rule(EarlyConfig.NR_OPTIMIZATIONS, "igentuman.nr.recipe.MutationRecipe", List.of(
                    new Method("matchesEntity", "(" + LIVING + ")Z")), NEVER),
            "NrEntityIgnoreMixin", new Rule(EarlyConfig.NR_OPTIMIZATIONS, "igentuman.nr.radiation.simulation.entity.EntityIgnoreFilter", List.of(
                    new Method("shouldSkip", "(" + LIVING + ")Z")), NEVER));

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
            if (!EarlyConfig.get(rule.switchKey())) return reject(simpleName, "early switch '" + rule.switchKey() + "' is off");
            String shapeProblem = TargetShape.firstProblem(rule.target(), rule.methods());
            if (!shapeProblem.isEmpty()) return reject(simpleName, shapeProblem);
            if (rule.nativeCompat().getAsBoolean()) return reject(simpleName, "the original mod already ships this compat");
        } catch (Throwable t) {
            return reject(simpleName, "guard failed: " + t);
        }
        return true;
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
