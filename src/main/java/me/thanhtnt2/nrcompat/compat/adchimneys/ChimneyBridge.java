package me.thanhtnt2.nrcompat.compat.adchimneys;

import java.util.List;
import java.util.Map;

import me.thanhtnt2.nrcompat.compat.potr.PotrFallout;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public final class ChimneyBridge extends GuardedModule {
    public static final String ID = "adchimneys_bridge";
    public static final ChimneyBridge INSTANCE = new ChimneyBridge();
    private static final String MODID = "adchimneys";

    private ChimneyBridge() {
        super(ID, new String[] {MODID, "adpother", "nuclear_radiation"}, PotrFallout.ID);
    }

    @Override
    protected boolean configEnabled() {
        return Settings.chimEnabled;
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of(MODID, List.of("11."));
    }

    @Override
    protected void probe() {
        if (!BuiltInRegistries.BLOCK.containsKey(ResourceLocation.fromNamespaceAndPath(MODID, "stone_chimney"))) {
            throw new ApiMismatchException("block adchimneys:stone_chimney is not registered");
        }
    }

    // the c:chimneys tag also lists furnaces, so chimney blocks are told apart by their id
    private static boolean isChimney(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals(MODID) && id.getPath().endsWith("chimney");
    }

    public BlockPos releasePoint(ServerLevel level, BlockPos origin) {
        if (!isActive()) return origin;
        BlockPos top = origin;
        for (int i = 0; i < Settings.chimMaxScan; i++) {
            BlockPos above = top.above();
            if (!isChimney(level.getBlockState(above))) break;
            top = above;
        }
        return top;
    }
}
