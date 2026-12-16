package com.abstory;

import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;

/** Thỉnh thoảng chủ động tìm A, không bám theo liên tục. */
public class VisitPlayerGoal extends Goal {
    private final CompanionEntity b;
    private PlayerEntity player;
    private int ticks;

    public VisitPlayerGoal(CompanionEntity b) {
        this.b = b;
        setControls(EnumSet.of(Control.MOVE));
    }

    @Override
    public boolean canStart() {
        if (b.getRandom().nextInt(300) != 0) return false;
        player = b.getWorld().getClosestPlayer(b, 48);
        return player != null && b.squaredDistanceTo(player) > 64;
    }

    @Override
    public void start() {
        ticks = 300;
    }

    @Override
    public boolean shouldContinue() {
        return ticks > 0 && player.isAlive() && b.squaredDistanceTo(player) > 9;
    }

    @Override
    public void tick() {
        if (ticks-- % 10 == 0) b.getNavigation().startMovingTo(player, 1.0);
    }
}
