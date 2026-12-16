package com.abstory;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

/** Chương 6: hoa ký ức, hồi tưởng và dấu tưởng nhớ. */
public final class Epilogue {
    private static final Block[] FLOWERS = {Blocks.DANDELION, Blocks.POPPY, Blocks.CORNFLOWER,
            Blocks.OXEYE_DAISY, Blocks.WHITE_TULIP};
    private static final int[][] OFFSETS = {{3, 0}, {-6, 5}, {7, -7}, {-9, -8}, {0, 9}};
    private static final String[][] MEMORIES = {
        {"Hồi nhỏ, sân nhà mình có một khóm hoa vàng.", "Mẹ bảo thổi một cái là điều ước bay đi.",
         "Mình thổi mãi, chỉ ước được đi thật xa."},
        {"Bố hay để một bông hoa đỏ trên bàn ăn.", "Sau này nhà không còn ai, mình vẫn nhớ màu đó."},
        {"Phòng điều trị không được mang hoa vào.", "Mình đếm ô trần nhà. Một trăm bốn mươi tư ô."},
        {"Người ta hỏi mình có muốn tham gia không.", "Mình hỏi: ở đó có trời không? Họ bảo có.",
         "Thế là mình đồng ý."},
        {"Rồi mình gặp bạn.", "Mình đã định chỉ ngắm trời thôi, ai ngờ lại có cả bạn."}
    };

    private static BlockPos spot(ServerWorld world, BlockPos home, int i) {
        BlockPos p = home.add(OFFSETS[i][0], 0, OFFSETS[i][1]);
        world.getChunk(p);
        return world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, p);
    }

    /** Trồng 5 bông hoa ký ức, ghi lại vị trí. */
    public static void plant(ServerWorld world, StoryState s) {
        s.memorySpots = new long[FLOWERS.length];
        for (int i = 0; i < FLOWERS.length; i++) {
            BlockPos p = spot(world, s.home, i);
            // Cỏ và hoa cần đất bên dưới
            if (!FLOWERS[i].getDefaultState().canPlaceAt(world, p)) {
                if (!world.getBlockState(p).isReplaceable()) p = p.up();
                world.setBlockState(p.down(), Blocks.GRASS_BLOCK.getDefaultState());
            }
            world.setBlockState(p, FLOWERS[i].getDefaultState());
            s.memorySpots[i] = p.asLong();
        }
        s.markDirty();
        world.getPlayers().forEach(p -> p.sendMessage(
                Text.literal("Quanh nhà có vài bông hoa vừa nở.").formatted(Formatting.GRAY), false));
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (hand != Hand.MAIN_HAND || !(player instanceof ServerPlayerEntity p)) return ActionResult.PASS;
            StoryState s = StoryState.get(p.getServer());
            if (s.chapter < 6 || world != p.getServer().getOverworld()) return ActionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            for (int i = 0; i < s.memorySpots.length; i++) {
                if (s.memorySpots[i] != pos.asLong()) continue;
                for (String line : MEMORIES[i]) say(p, line);
                if (i == 4 && s.flowers > 0) say(p, "Bạn đã tặng mình " + s.flowers + " bông hoa. Mình đếm đấy.");
                s.memoriesRead |= 1 << i;
                s.markDirty();
                if (s.memoriesRead == 31 && !s.memorial) {
                    p.sendMessage(Text.literal("(Gần nhà, cầm hoa, cúi người và chuột phải lên mặt đất "
                            + "để để lại một dấu ghi nhớ.)"), false);
                }
                return ActionResult.SUCCESS;
            }
            BlockPos above = pos.up();
            if (!s.memorial && s.memoriesRead == 31 && p.isSneaking()
                    && p.getMainHandStack().isIn(ItemTags.FLOWERS)
                    && pos.isWithinDistance(s.home, 12) && world.getBlockState(above).isReplaceable()
                    && Blocks.LANTERN.getDefaultState().canPlaceAt(world, above)) {
                world.setBlockState(above, Blocks.LANTERN.getDefaultState());
                if (!p.getAbilities().creativeMode) p.getMainHandStack().decrement(1);
                s.memorial = true;
                s.markDirty();
                p.sendMessage(Text.literal("B từng ở đây.").formatted(Formatting.GOLD), false);
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
    }

    private static void say(ServerPlayerEntity p, String line) {
        p.sendMessage(Text.literal(line).formatted(Formatting.GRAY, Formatting.ITALIC), false);
    }
}
