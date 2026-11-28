package me.thanhtnt2.nrcompat.core.command;

import com.mojang.brigadier.arguments.StringArgumentType;

import me.thanhtnt2.nrcompat.api.CompatModule;
import me.thanhtnt2.nrcompat.compat.hbm.HbmRadiationBridge;
import me.thanhtnt2.nrcompat.compat.hbm.HbmRadiationTakeover;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.module.ModuleRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class NrcCommands {
    private static final String[] MIXINS = {"HbmRadiationSystemMixin", "HbmRadImmuneMixin", "MekRadiationLevelMixin", "MekRadiationEntityMixin",
            "NrNearbyRadiusCapMixin", "NrMutationThrottleMixin", "NrEntityIgnoreMixin"};

    private NrcCommands() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("nrc")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("reenable")
                        .then(Commands.argument("module", StringArgumentType.word()).executes(ctx -> reenable(ctx.getSource(), StringArgumentType.getString(ctx, "module")))))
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

    private static int radiation(CommandSourceStack source) {
        reply(source, "bridge mirrors: " + HbmRadiationBridge.INSTANCE.mirrorCount() + ", top-ups: " + HbmRadiationBridge.INSTANCE.topUpCount());
        reply(source, "takeover sections: " + HbmRadiationTakeover.INSTANCE.sectionCount());
        return 1;
    }

    private static void reply(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
    }
}
