package com.abstory;

import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;

/** Khung chung: tìm một khối gần nhà, đi tới, rồi làm việc. */
public abstract class WorkGoal extends Goal {
    protected final CompanionEntity b;
    protected BlockPos target;
    private int timeout;
    private long nextSearch;

    protected WorkGoal(CompanionEntity b) {
        this.b = b;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    protected ServerWorld world() {
        return (ServerWorld) b.getWorld();
    }

    protected abstract BlockPos find(BlockPos home);
    protected abstract boolean stillValid();
    /** Trả về true khi đã xong việc. */
    protected abstract boolean work();

    @Override
    public boolean canStart() {
        if (world().isNight() || world().getTime() < nextSearch) return false;
        if (!world().getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) return false;
        nextSearch = world().getTime() + 200 + b.getRandom().nextInt(400);
        target = find(StoryState.get(b.getServer()).home);
        return target != null;
    }

    @Override
    public void start() {
        timeout = 400;
    }

    @Override
    public boolean shouldContinue() {
        return timeout > 0 && !world().isNight() && stillValid();
    }

    @Override
    public void tick() {
        timeout--;
        b.getLookControl().lookAt(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);
        double dx = target.getX() + 0.5 - b.getX();
        double dz = target.getZ() + 0.5 - b.getZ();
        if (dx * dx + dz * dz < 6 && Math.abs(target.getY() - b.getY()) < 6) {
            b.getNavigation().stop();
            if (timeout % 20 == 0 && work()) timeout = 0;
        } else if (b.getNavigation().isIdle()) {
            b.getNavigation().startMovingTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0.9);
        }
    }
}
