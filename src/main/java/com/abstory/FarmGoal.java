package com.abstory;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/** Thu hoạch cây đã chín quanh nhà và trồng lại. */
public class FarmGoal extends WorkGoal {
    public FarmGoal(CompanionEntity b) {
        super(b);
    }

    private boolean mature(BlockPos p) {
        BlockState s = world().getBlockState(p);
        return s.getBlock() instanceof CropBlock crop && crop.isMature(s);
    }

    @Override
    protected BlockPos find(BlockPos home) {
        return BlockPos.findClosest(home, 12, 3, this::mature).orElse(null);
    }

    @Override
    protected boolean stillValid() {
        return mature(target);
    }

    @Override
    protected boolean work() {
        BlockState s = world().getBlockState(target);
        CropBlock crop = (CropBlock) s.getBlock();
        List<ItemStack> drops = Block.getDroppedStacks(s, world(), target, null, b, ItemStack.EMPTY);
        b.swingHand(Hand.MAIN_HAND);
        world().breakBlock(target, false);
        for (ItemStack drop : drops) {
            if (drop.isOf(crop.asItem())) {
                drop.decrement(1);
                world().setBlockState(target, crop.getDefaultState());
                break;
            }
        }
        drops.forEach(b::store);
        b.announce("harvest");
        return true;
    }
}
