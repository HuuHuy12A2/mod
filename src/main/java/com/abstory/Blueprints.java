package com.abstory;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Công trình dựng theo bản thiết kế sẵn. Chỉ xây ở chỗ trống để không phá đồ của người chơi. */
public final class Blueprints {
    public record Part(BlockPos pos, BlockState state) {}

    public static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    public static BlockPos findSpot(ServerWorld world, BlockPos home) {
        int[][] offsets = {{4, -2}, {-9, -2}, {-2, 4}, {-2, -9}, {10, 4}, {-15, 4}, {4, 11}, {4, -16}};
        for (int[] o : offsets) {
            BlockPos base = home.add(o[0], 0, o[1]);
            boolean free = true;
            for (BlockPos p : BlockPos.iterate(base, base.add(4, 3, 4))) {
                if (!world.getBlockState(p).isReplaceable() || !world.getFluidState(p).isEmpty()) free = false;
            }
            for (BlockPos p : BlockPos.iterate(base.down(), base.add(4, -1, 4))) {
                if (!world.getBlockState(p).isSolidBlock(world, p)) free = false;
            }
            if (free) return base;
        }
        return null;
    }

    private static List<Part> room(BlockPos base, BlockState wall, BlockState roof) {
        List<Part> parts = new ArrayList<>();
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    boolean edge = x == 0 || x == 4 || z == 0 || z == 4;
                    boolean door = x == 2 && z == 0 && y < 2;
                    if (y == 3) parts.add(new Part(base.add(x, y, z), roof));
                    else if (edge && !door) parts.add(new Part(base.add(x, y, z), wall));
                }
            }
        }
        return parts;
    }

    private static void bed(List<Part> parts, Block block, BlockPos foot) {
        BlockState state = block.getDefaultState().with(BedBlock.FACING, Direction.SOUTH);
        parts.add(new Part(foot, state.with(BedBlock.PART, BedPart.FOOT)));
        parts.add(new Part(foot.south(), state.with(BedBlock.PART, BedPart.HEAD)));
    }

    public static List<Part> house(BlockPos base) {
        List<Part> parts = room(base, Blocks.OAK_PLANKS.getDefaultState(), Blocks.SPRUCE_PLANKS.getDefaultState());
        bed(parts, Blocks.RED_BED, base.add(1, 0, 2));
        bed(parts, Blocks.WHITE_BED, base.add(3, 0, 2));
        return parts;
    }

    public static void whiteRoom(ServerWorld world, BlockPos base) {
        List<Part> parts = room(base, Blocks.WHITE_CONCRETE.getDefaultState(), Blocks.WHITE_CONCRETE.getDefaultState());
        bed(parts, Blocks.WHITE_BED, base.add(2, 0, 2));
        parts.add(new Part(base.add(2, 3, 2), Blocks.SEA_LANTERN.getDefaultState()));
        for (BlockPos p : BlockPos.iterate(base.down(), base.add(4, -1, 4))) {
            if (world.getBlockState(p).isIn(BlockTags.DIRT)) {
                world.setBlockState(p, Blocks.WHITE_CONCRETE.getDefaultState(), FLAGS);
            }
        }
        parts.forEach(p -> world.setBlockState(p.pos(), p.state(), FLAGS));
    }
}
