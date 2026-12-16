package com.abstory;

import java.util.EnumSet;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.BlockPos;

/** Ban đêm ngủ trên giường trống gần nhà. */
public class SleepGoal extends Goal {
    private final CompanionEntity b;
    private BlockPos bed;

    public SleepGoal(CompanionEntity b) {
        this.b = b;
        setControls(EnumSet.of(Control.MOVE, Control.JUMP, Control.LOOK));
    }

    private boolean isBedHead(BlockPos p) {
        BlockState s = b.getWorld().getBlockState(p);
        return s.getBlock() instanceof BedBlock && s.get(BedBlock.PART) == BedPart.HEAD;
    }

    @Override
    public boolean canStart() {
        if (!b.getWorld().isNight() || b.getTarget() != null || b.hurtTime > 0) return false;
        BlockPos home = StoryState.get(b.getServer()).home;
        if (!b.getBlockPos().isWithinDistance(home, 32)) return false;
        bed = BlockPos.findClosest(home, 8, 3,
                p -> isBedHead(p) && !b.getWorld().getBlockState(p).get(BedBlock.OCCUPIED)).orElse(null);
        return bed != null;
    }

    @Override
    public boolean shouldContinue() {
        return b.getWorld().isNight() && b.getTarget() == null && b.hurtTime == 0 && isBedHead(bed);
    }

    @Override
    public void tick() {
        if (b.isSleeping()) return;
        if (b.getBlockPos().isWithinDistance(bed, 2.0)) {
            // Người chơi có thể đã nằm vào giường trong lúc B đang đi tới
            if (b.getWorld().getBlockState(bed).get(BedBlock.OCCUPIED)) return;
            b.getNavigation().stop();
            b.sleep(bed);
        } else if (b.getNavigation().isIdle()) {
            b.getNavigation().startMovingTo(bed.getX() + 0.5, bed.getY(), bed.getZ() + 0.5, 0.9);
        }
    }

    @Override
    public void stop() {
        if (b.isSleeping()) b.wakeUp();
    }
}
