package me.thanhtnt2.nrcompat.compat.hbm;

import java.lang.reflect.Method;

import me.thanhtnt2.nrcompat.core.guard.Reflect;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

final class HbmAccess {
    private final Method radAt;
    private final Method raise;
    private final Method ambientFloor;

    HbmAccess() {
        Class<?> system = Reflect.cls("com.hbm.handler.radiation.RadiationSystemNT");
        radAt = Reflect.staticMethod(system, "getRadForCoord", ServerLevel.class, BlockPos.class);
        raise = Reflect.staticMethod(system, "incrementRad", ServerLevel.class, BlockPos.class, double.class, double.class);
        // The ambient floor is how HBM models space and nether radiation. Older builds do not have it, then it counts as 0.
        Method floor = null;
        if (Reflect.exists("com.hbm.api.environment.Environment")) {
            floor = Reflect.staticMethod(Reflect.cls("com.hbm.api.environment.Environment"), "ambientRadiationFloor", Level.class, BlockPos.class, LivingEntity.class);
        }
        ambientFloor = floor;
    }

    double radAt(ServerLevel level, BlockPos pos) throws ReflectiveOperationException {
        return ((Number) radAt.invoke(null, level, pos)).doubleValue();
    }

    void raise(ServerLevel level, BlockPos pos, double amount, double max) throws ReflectiveOperationException {
        raise.invoke(null, level, pos, amount, max);
    }

    double ambientFloor(ServerLevel level, BlockPos pos, LivingEntity entity) throws ReflectiveOperationException {
        return ambientFloor == null ? 0.0D : ((Number) ambientFloor.invoke(null, level, pos, entity)).doubleValue();
    }
}
