package me.thanhtnt2.nrcompat.client;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.CyclingListControllerBuilder;
import dev.isxander.yacl3.api.controller.DoubleFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerFieldControllerBuilder;
import dev.isxander.yacl3.api.controller.StringControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.core.config.NrcConfig;
import me.thanhtnt2.nrcompat.core.config.NrcConfig.Entry;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.event.ServerEvents;
import me.thanhtnt2.nrcompat.core.module.ModuleRegistry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class YaclConfigScreen {
    private YaclConfigScreen() {}

    public static Screen create(Screen parent) {
        Map<String, ConfigCategory.Builder> categories = new LinkedHashMap<>();
        for (Entry entry : NrcConfig.ENTRIES) {
            try {
                Option<?> option = build(entry);
                categories.computeIfAbsent(entry.section(), YaclConfigScreen::category).option(option);
            } catch (Throwable t) {
                NuclearRadiationCompatibility.LOGGER.warn("Config option {}.{} skipped in the YACL screen", entry.section(), entry.key(), t);
            }
        }
        YetAnotherConfigLib.Builder screen = YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("nuclearradiationcompatibility.config.title"))
                .save(YaclConfigScreen::save);
        categories.values().forEach(category -> screen.category(category.build()));
        return screen.build().generateScreen(parent);
    }

    private static ConfigCategory.Builder category(String section) {
        return ConfigCategory.createBuilder().name(Component.literal(pretty(section)));
    }

    private static Option<?> build(Entry entry) {
        ModConfigSpec.ConfigValue<?> value = entry.value();
        if (value instanceof ModConfigSpec.BooleanValue bool) return typed(entry, bool, o -> TickBoxControllerBuilder.create(o));
        if (value instanceof ModConfigSpec.IntValue integer) {
            return typed(entry, integer, o -> IntegerFieldControllerBuilder.create(o).range(entry.min().intValue(), entry.max().intValue()));
        }
        if (value instanceof ModConfigSpec.DoubleValue decimal) {
            return typed(entry, decimal, o -> DoubleFieldControllerBuilder.create(o).range(entry.min().doubleValue(), entry.max().doubleValue()));
        }
        @SuppressWarnings("unchecked")
        ModConfigSpec.ConfigValue<String> text = (ModConfigSpec.ConfigValue<String>) value;
        if (entry.choices() != null) {
            return typed(entry, text, o -> CyclingListControllerBuilder.create(o).values(entry.choices()).valueFormatter(v -> Component.literal(v == null ? "" : v)));
        }
        return typed(entry, text, o -> StringControllerBuilder.create(o));
    }

    private static <T> Option<T> typed(Entry entry, ModConfigSpec.ConfigValue<T> value,
            java.util.function.Function<Option<T>, dev.isxander.yacl3.api.controller.ControllerBuilder<T>> controller) {
        return Option.<T>createBuilder()
                .name(Component.literal(pretty(entry.key())))
                .description(OptionDescription.of(Component.literal(entry.comment())))
                .binding(value.getDefault(), safeGet(value), safeSet(value))
                .controller(controller)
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
        NrcConfig.DEBUG.save();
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
