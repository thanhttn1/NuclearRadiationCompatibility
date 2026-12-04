package me.thanhtnt2.nrcompat.core.command;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import java.util.Locale;

import me.thanhtnt2.nrcompat.api.CompatModule;
import me.thanhtnt2.nrcompat.compat.alexscaves.AlexsCavesBridge;
import me.thanhtnt2.nrcompat.compat.potr.PotrFallout;
import me.thanhtnt2.nrcompat.compat.sqnuclear.SqNuclearBridge;
import me.thanhtnt2.nrcompat.compat.createnuclear.CreateNuclearBridge;
import me.thanhtnt2.nrcompat.compat.crowns.CrownsBridge;
import me.thanhtnt2.nrcompat.compat.curios.CuriosBridge;
import me.thanhtnt2.nrcompat.compat.gregtech.GregTechBridge;
import me.thanhtnt2.nrcompat.compat.nukes.NukeFalloutBridge;
import me.thanhtnt2.nrcompat.compat.hbm.HbmRadiationBridge;
import me.thanhtnt2.nrcompat.compat.hbm.HbmRadiationTakeover;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.module.ModuleRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class NrcCommands {
    private static final String[] MIXINS = {"HbmRadiationSystemMixin", "HbmRadImmuneMixin", "MekRadiationLevelMixin", "MekRadiationEntityMixin", "CrownsAssemblyTickMixin", "AcIrradiatedEffectMixin", "FalloutFurnaceMixin", "FalloutCampfireMixin", "FalloutFireMixin", "AcRadioactiveItemMixin", "AcRadioactiveBlockItemMixin", "GtHazardMixin", "NrHudCuriosMixin",
            "ArmorGuardMixin", "BurntFireHooksMixin", "SqSicknessMixin", "BurntAdditionsFireMixin", "BurntAdditionsEruptionMixin",
            "NrNearbyRadiusCapMixin", "NrMutationThrottleMixin", "NrEntityIgnoreMixin"};

    private NrcCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("nrc")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> status(ctx.getSource()))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("reenable")
                        .then(Commands.argument("module", StringArgumentType.word()).executes(ctx -> reenable(ctx.getSource(), StringArgumentType.getString(ctx, "module")))))
                .then(Commands.literal("detonate")
                        .then(Commands.argument("blastRadius", DoubleArgumentType.doubleArg(1.0D, 1000.0D))
                                .executes(ctx -> detonate(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "blastRadius")))))
                .then(Commands.literal("radstatus").executes(ctx -> radiation(ctx.getSource()))));
    }

    private static int status(CommandSourceStack source) {
        ModuleRegistry.describe().forEach(line -> reply(source, line));
        for (String mixin : MIXINS) {
            String state = MixinLedger.isApplied(mixin) ? "applied, " + MixinLedger.hits(mixin) + " calls" : "not applied: " + MixinLedger.skipReason(mixin);
            reply(source, "mixin " + mixin + ": " + state);
        }
        return 1;
    }

    private static int reenable(CommandSourceStack source, String id) {
        CompatModule module = ModuleRegistry.find(id).orElse(null);
        if (!(module instanceof GuardedModule guarded)) {
            reply(source, "unknown module: " + id);
            return 0;
        }
        guarded.reenable();
        reply(source, id + ": " + guarded.status());
        return 1;
    }

    // lets pack makers test the fallout without building a bomb
    private static int detonate(CommandSourceStack source, double blastRadius) {
        boolean created = NukeFalloutBridge.INSTANCE.detonate(source.getLevel(), BlockPos.containing(source.getPosition()), blastRadius, "command", 1.0D);
        reply(source, created ? "Fallout created, " + NukeFalloutBridge.INSTANCE.spotCount() + " hot spots alive" : "No fallout: " + NukeFalloutBridge.ID + " is " + NukeFalloutBridge.INSTANCE.status());
        return created ? 1 : 0;
    }

    private static int radiation(CommandSourceStack source) {
        HbmRadiationBridge bridge = HbmRadiationBridge.INSTANCE;
        HbmRadiationTakeover takeover = HbmRadiationTakeover.INSTANCE;
        reply(source, "hbm_radiation_bridge: " + bridge.status() + ", mirrors " + bridge.mirrorCount() + ", top-ups " + bridge.topUpCount());
        reply(source, "hbm_radiation_takeover: " + takeover.status() + ", sections " + takeover.sectionCount());
        reply(source, "crowns_bridge: " + CrownsBridge.INSTANCE.status() + ", assemblies " + CrownsBridge.INSTANCE.assemblyCount()
                + String.format(Locale.ROOT, ", total %.3e Bq", CrownsBridge.INSTANCE.totalBq()));
        GregTechBridge.INSTANCE.describe().forEach(line -> reply(source, line));
        reply(source, "curios_bridge: " + CuriosBridge.INSTANCE.status() + ", worn Geiger Counters " + CuriosBridge.INSTANCE.wornCount());
        ServerPlayer player = source.getPlayer();
        if (player == null) return 1;
        bridge.describeAround(player).forEach(line -> reply(source, line));
        takeover.describeAround(player).forEach(line -> reply(source, line));
        CreateNuclearBridge.INSTANCE.describeAround(player).forEach(line -> reply(source, line));
        AlexsCavesBridge.INSTANCE.describeAround(player).forEach(line -> reply(source, line));
        SqNuclearBridge.INSTANCE.describeAround(player).forEach(line -> reply(source, line));
        PotrFallout.INSTANCE.describeAround(player).forEach(line -> reply(source, line));
        NukeFalloutBridge.INSTANCE.describeAround(player).forEach(line -> reply(source, line));
        return 1;
    }

    private static void reply(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
    }
}
