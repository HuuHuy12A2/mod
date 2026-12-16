package com.abstory;

import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.BlockPos;

/** Trời tối hoặc sắp hết máu thì về nhà. */
public class GoHomeGoal extends Goal {
    private final CompanionEntity b;

    public GoHomeGoal(CompanionEntity b) {
        this.b = b;
        setControls(EnumSet.of(Control.MOVE));
    }

    private BlockPos home() {
        return StoryState.get(b.getServer()).home;
    }

    @Override
    public boolean canStart() {
        return (b.getWorld().isNight() || b.getHealth() < 8)
                && !b.getBlockPos().isWithinDistance(home(), 4);
    }

    @Override
    public boolean shouldContinue() {
        return canStart();
    }

    @Override
    public void tick() {
        if (b.getNavigation().isIdle()) {
            BlockPos h = home();
            b.getNavigation().startMovingTo(h.getX() + 0.5, h.getY(), h.getZ() + 0.5, 1.0);
        }
    }
}
