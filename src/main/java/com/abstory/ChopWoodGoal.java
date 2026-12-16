package com.abstory;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/** Chỉ chặt cây tự nhiên (có lá mọc tự nhiên) để không phá nhà của người chơi. */
public class ChopWoodGoal extends WorkGoal {
    public ChopWoodGoal(CompanionEntity b) {
        super(b);
    }

    private boolean isLog(BlockPos p) {
        return world().getBlockState(p).isIn(BlockTags.LOGS);
    }

    private boolean naturalTree(BlockPos base) {
        if (!isLog(base) || !world().getBlockState(base.down()).isIn(BlockTags.DIRT)) return false;
        BlockPos.Mutable p = base.mutableCopy();
        for (int i = 0; i < 8 && isLog(p); i++) p.move(0, 1, 0);
        BlockState top = world().getBlockState(p);
        return top.getBlock() instanceof LeavesBlock && !top.get(LeavesBlock.PERSISTENT);
    }

    @Override
    protected BlockPos find(BlockPos home) {
        if (b.count(ItemTags.LOGS) >= 32) return null;
        return BlockPos.findClosest(home, 20, 6, this::naturalTree).orElse(null);
    }

    @Override
    protected boolean stillValid() {
        return isLog(target);
    }

    @Override
    public void start() {
        super.start();
        b.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
    }

    @Override
    public void stop() {
        b.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    @Override
    protected boolean work() {
        BlockState s = world().getBlockState(target);
        List<ItemStack> drops = Block.getDroppedStacks(s, world(), target, null, b, b.getMainHandStack());
        b.swingHand(Hand.MAIN_HAND);
        world().breakBlock(target, false);
        drops.forEach(b::store);
        target = target.up();
        // Với tới tối đa vài khối phía trên
        boolean done = !isLog(target) || target.getY() - b.getY() >= 6;
        if (done) b.announce("wood");
        return done;
    }
}
