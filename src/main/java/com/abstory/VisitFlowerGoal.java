package com.abstory;

import java.util.EnumSet;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

/** Sở thích riêng: thỉnh thoảng đi ngắm hoa. */
public class VisitFlowerGoal extends Goal {
    private final CompanionEntity b;
    private BlockPos flower;
    private int ticks;

    public VisitFlowerGoal(CompanionEntity b) {
        this.b = b;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if (b.getWorld().isNight() || b.getRandom().nextInt(400) != 0) return false;
        flower = BlockPos.findClosest(b.getBlockPos(), 12, 3,
                p -> b.getWorld().getBlockState(p).isIn(BlockTags.FLOWERS)).orElse(null);
        return flower != null;
    }

    @Override
    public void start() {
        ticks = 200;
        b.getNavigation().startMovingTo(flower.getX() + 0.5, flower.getY(), flower.getZ() + 0.5, 0.8);
    }

    @Override
    public boolean shouldContinue() {
        return ticks > 0;
    }

    @Override
    public void tick() {
        ticks--;
        b.getLookControl().lookAt(flower.getX() + 0.5, flower.getY(), flower.getZ() + 0.5);
        if (ticks > 1 && b.getBlockPos().isWithinDistance(flower, 2)) {
            if (b.getWorld().getClosestPlayer(b, 8) instanceof ServerPlayerEntity p) b.say(p, "seeflower");
            ticks = 1;
        }
    }
}
