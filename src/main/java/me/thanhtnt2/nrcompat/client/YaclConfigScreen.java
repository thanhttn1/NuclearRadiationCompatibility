package me.thanhtnt2.nrcompat.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.LabelOption;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionFlag;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.CyclingListControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.core.config.CompatCatalog;
import me.thanhtnt2.nrcompat.core.config.NrcConfig;
import me.thanhtnt2.nrcompat.core.config.NrcConfig.Entry;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.event.ServerEvents;
import me.thanhtnt2.nrcompat.core.module.ModuleRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class YaclConfigScreen {
    private YaclConfigScreen() {}

    public static Screen create(Screen parent) {
        Map<String, ConfigCategory.Builder> categories = new LinkedHashMap<>();
        Map<String, OptionGroup.Builder> groups = new LinkedHashMap<>();
        for (Entry entry : NrcConfig.ENTRIES) {
            try {
                place(entry, categories, groups);
            } catch (Throwable t) {
                NuclearRadiationCompatibility.LOGGER.warn("Config option {}.{} skipped in the YACL screen", entry.section(), entry.key(), t);
            }
        }
        ConfigCategory.Builder compat = categories.get("compat");
        if (compat != null) groups.values().forEach(group -> compat.group(group.collapsed(true).build()));
        YetAnotherConfigLib.Builder screen = YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("nuclearradiationcompatibility.config.title"))
                .save(YaclConfigScreen::save);
        categories.values().forEach(category -> screen.category(category.build()));
        return screen.build().generateScreen(parent);
    }

    // radiation and logging are flat tabs, every compat becomes one collapsed group inside the compat tab
    private static void place(Entry entry, Map<String, ConfigCategory.Builder> categories, Map<String, OptionGroup.Builder> groups) {
        String[] path = entry.section().split("\\.");
        ConfigCategory.Builder category = categories.computeIfAbsent(path[0], YaclConfigScreen::category);
        if (!path[0].equals("compat")) {
            category.option(build(entry, "", true, false));
            return;
        }
        CompatCatalog.Group group = CompatCatalog.of(path[1]);
        String subsection = path.length > 2 ? path[2] : "";
        boolean restart = group.needsRestart() && subsection.isEmpty() && entry.key().equals("enabled");
        groups.computeIfAbsent(path[1], id -> groupBuilder(group)).option(build(entry, subsection, group.installed(), restart));
    }

    private static OptionGroup.Builder groupBuilder(CompatCatalog.Group group) {
        boolean installed = group.installed();
        String suffix = installed ? "" : "  [not installed]";
        return OptionGroup.createBuilder()
                .name(Component.literal(group.title() + suffix))
                .description(OptionDescription.of(statusLine(group)))
                .option(LabelOption.create(statusLine(group)));
    }

    // a missing mod greys the whole group out, the real module states only exist while a world is running
    private static Component statusLine(CompatCatalog.Group group) {
        List<String> missing = group.missingMods();
        if (!missing.isEmpty()) return Component.literal("Not installed: " + String.join(", ", missing) + ". These options cannot be edited.").withStyle(ChatFormatting.GRAY);
        if (!ServerEvents.isServerRunning()) return Component.literal("Installed. Module state shows once a world is open.").withStyle(ChatFormatting.GREEN);
        List<String> states = new ArrayList<>();
        for (String moduleId : group.moduleIds()) {
            ModuleRegistry.find(moduleId).ifPresent(module -> states.add(moduleId + ": " + module.status()));
        }
        return Component.literal("Installed. " + String.join(", ", states)).withStyle(ChatFormatting.GREEN);
    }

    private static ConfigCategory.Builder category(String name) {
        ConfigCategory.Builder builder = ConfigCategory.createBuilder().name(Component.literal(pretty(name)));
        if (name.equals("compat")) builder.tooltip(Component.literal("One group per supported mod. Mods that are not installed are greyed out. Switching a compat with mixins on or off needs a restart."));
        return builder;
    }

    private static Option<?> build(Entry entry, String subsection, boolean available, boolean restart) {
        ModConfigSpec.ConfigValue<?> value = entry.value();
        if (value instanceof ModConfigSpec.BooleanValue bool) return typed(entry, subsection, available, restart, bool, o -> TickBoxControllerBuilder.create(o));
        if (value instanceof ModConfigSpec.IntValue integer) {
            return typed(entry, subsection, available, restart, integer, o -> IntegerFieldControllerBuilder.create(o).range(entry.min().intValue(), entry.max().intValue()));
        }
        if (value instanceof ModConfigSpec.DoubleValue decimal) {
            return typed(entry, subsection, available, restart, decimal, o -> DoubleFieldControllerBuilder.create(o).range(entry.min().doubleValue(), entry.max().doubleValue()));
        }
        @SuppressWarnings("unchecked")
        ModConfigSpec.ConfigValue<String> text = (ModConfigSpec.ConfigValue<String>) value;
        if (entry.choices() != null) {
            return typed(entry, subsection, available, restart, text, o -> CyclingListControllerBuilder.create(o).values(entry.choices()).valueFormatter(v -> Component.literal(v == null ? "" : v)));
        }
        return typed(entry, subsection, available, restart, text, o -> StringControllerBuilder.create(o));
    }

    private static <T> Option<T> typed(Entry entry, String subsection, boolean available, boolean restart, ModConfigSpec.ConfigValue<T> value,
            java.util.function.Function<Option<T>, dev.isxander.yacl3.api.controller.ControllerBuilder<T>> controller) {
        return Option.<T>createBuilder()
                .name(Component.literal((subsection.isEmpty() ? "" : pretty(subsection) + ": ") + pretty(entry.key())))
                .description(OptionDescription.of(Component.literal(entry.comment())))
                .binding(value.getDefault(), safeGet(value), safeSet(value))
                .controller(controller)
                .available(available)
                .flags(restart ? List.of(OptionFlag.GAME_RESTART) : List.of())
                .build();
    }

    private static <T> Supplier<T> safeGet(ModConfigSpec.ConfigValue<T> value) {
        return () -> {
            try {
                return value.get();
            } catch (Throwable t) {
                return value.getDefault();
            }
        };
    }

    private static <T> Consumer<T> safeSet(ModConfigSpec.ConfigValue<T> value) {
        return v -> {
            try {
                value.set(v);
            } catch (Throwable t) {
                NuclearRadiationCompatibility.LOGGER.warn("Cannot set {}", value.getPath(), t);
            }
        };
    }

    // one save writes the whole spec file
    private static void save() {
        NrcConfig.LOG_LEVEL.save();
        Settings.reload();
        if (ServerEvents.isServerRunning()) ModuleRegistry.refreshAll();
    }

    private static String pretty(String key) {
        StringBuilder out = new StringBuilder();
        for (char c : key.replace('_', ' ').toCharArray()) {
            if (Character.isUpperCase(c)) out.append(' ');
            out.append(out.length() == 0 ? Character.toUpperCase(c) : Character.toLowerCase(c));
        }
        return out.toString().trim();
    }
}
