package com.abstory;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;

/** Chương 1: B dựng căn nhà chung với hai chiếc giường. */
public class BuildGoal extends Goal {
    private final CompanionEntity b;
    private int ticks;

    public BuildGoal(CompanionEntity b) {
        this.b = b;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        ServerWorld world = (ServerWorld) b.getWorld();
        if (world.isNight() || !world.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) return false;
        StoryState s = StoryState.get(b.getServer());
        if (s.chapter != 1 || s.houseDone) return false;
        if (s.houseAt == null) {
            if (b.getRandom().nextInt(100) != 0) return false;
            s.houseAt = Blueprints.findSpot(world, s.home);
            if (s.houseAt == null) return false;
            s.markDirty();
            b.announce("build");
        }
        return true;
    }

    @Override
    public boolean shouldContinue() {
        return !b.getWorld().isNight() && !StoryState.get(b.getServer()).houseDone;
    }

    @Override
    public void tick() {
        StoryState s = StoryState.get(b.getServer());
        BlockPos door = s.houseAt.add(2, 0, -1);
        if (!b.getBlockPos().isWithinDistance(s.houseAt.add(2, 0, 2), 7)) {
            if (b.getNavigation().isIdle()) {
                b.getNavigation().startMovingTo(door.getX() + 0.5, door.getY(), door.getZ() + 0.5, 1.0);
            }
            return;
        }
        if (++ticks % 10 != 0) return;
        List<Blueprints.Part> parts = Blueprints.house(s.houseAt);
        // Đặt cả hai nửa giường cùng một lúc
        int step = s.houseStep >= parts.size() - 4 ? 2 : 1;
        for (int i = 0; i < step && s.houseStep < parts.size(); i++) {
            Blueprints.Part p = parts.get(s.houseStep++);
            if (b.getWorld().getBlockState(p.pos()).isReplaceable()) {
                b.getWorld().setBlockState(p.pos(), p.state(), Blueprints.FLAGS);
            }
        }
        b.swingHand(Hand.MAIN_HAND);
        if (s.houseStep >= parts.size()) {
            s.houseDone = true;
            s.remember("house", "", b.getWorld().getTimeOfDay() / 24000);
            b.announce("built");
        }
        s.markDirty();
    }
}
