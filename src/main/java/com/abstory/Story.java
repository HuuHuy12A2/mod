package com.abstory;

import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

/** Điều khiển các chương truyện. Được gọi mỗi giây. */
public final class Story {
    public static long day(ServerWorld world) {
        return world.getTimeOfDay() / 24000;
    }

    /** 0: bình thường, 1: quên nhẹ, 2: suy giảm rõ, 3: cuối. */
    public static int decline(StoryState s, long today) {
        if (s.chapter == 2 && s.disconnected) return 1;
        if (s.chapter == 3 || s.chapter == 4) return 1;
        if (s.chapter == 5) return today - s.chapterDay >= 2 ? 3 : 2;
        return 0;
    }

    public static void setChapter(MinecraftServer server, int chapter) {
        StoryState s = StoryState.get(server);
        ServerWorld world = server.getOverworld();
        s.chapter = chapter;
        s.chapterDay = day(world);
        s.markDirty();
        String[] titles = {"Người bạn mới", "Những điều bất thường", "Hồ sơ bị thất lạc",
                "Sự thật về B", "Căn phòng cuối cùng", "Những ký ức còn lại"};
        world.getPlayers().forEach(p -> p.sendMessage(
                Text.literal("Chương " + chapter + ": " + titles[chapter - 1]).formatted(Formatting.GOLD), false));
    }

    public static void tick(MinecraftServer server) {
        ServerWorld world = server.getOverworld();
        if (world.getPlayers().isEmpty()) return;
        ServerPlayerEntity player = world.getPlayers().get(0);
        StoryState s = StoryState.get(server);
        List<? extends CompanionEntity> found = world.getEntitiesByType(AbStory.COMPANION, e -> e.isAlive());
        if (s.chapter >= 6 || found.isEmpty()) return;
        CompanionEntity b = found.get(0);
        long today = day(world);
        long passed = today - s.chapterDay;
        boolean near = player.getServerWorld() == world && b.squaredDistanceTo(player) <= 144;

        // Cứu B khi bị kẹt hoặc đi quá xa, chỉ khi người chơi không ở gần để nhìn thấy
        boolean stuck = b.isInLava() || b.isInsideWall() || b.getY() < world.getBottomY()
                || !b.getBlockPos().isWithinDistance(s.home, 128);
        if (stuck && b.squaredDistanceTo(player) > 576) {
            BlockPos h = s.home;
            if (!world.getBlockState(h).getCollisionShape(world, h).isEmpty()) {
                h = world.getTopPosition(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, h);
            }
            b.getNavigation().stop();
            b.requestTeleport(h.getX() + 0.5, h.getY(), h.getZ() + 0.5);
        }

        int decline = decline(s, today);
        b.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED).setBaseValue(0.3 - 0.035 * decline);
        if (decline >= 2 && b.getRandom().nextInt(60) == 0) {
            b.stall(60 + 40 * decline);
            b.playSound(SoundEvents.BLOCK_BEACON_DEACTIVATE, 0.3f, 1.6f);
        }

        if (s.chapter == 1 && passed >= 5) {
            setChapter(server, 2);
        } else if (s.chapter == 2 && !s.disconnected && passed >= 2 && near && !b.isSleeping()) {
            s.disconnected = true;
            world.getPlayers().forEach(p -> p.sendMessage(
                    Text.literal("B đã thoát khỏi trò chơi").formatted(Formatting.YELLOW), false));
            s.savedB = b.writeNbt(new NbtCompound());
            s.respawnAt = world.getTime() + 1200;
            s.markDirty();
            b.discard();
        } else if (s.chapter == 2 && s.disconnected && passed >= 4) {
            setChapter(server, 3);
        } else if (s.chapter == 4 && passed >= 3) {
            setChapter(server, 5);
        } else if (s.chapter == 5 && passed >= 4 && near && s.endAt == 0
                && player.getBlockPos().isWithinDistance(s.home, 48)) {
            s.endAt = world.getTime() + 320;
            s.markDirty();
            b.script("Mình... hơi buồn ngủ.", "Cảm ơn bạn vì những ngày ở đây.",
                    "Nhà của mình vui lắm.", "Bạn nhớ tưới hoa nhé.");
        } else if (s.chapter == 5 && s.endAt > 0 && world.getTime() >= s.endAt) {
            end(server, world, b);
        }
    }

    /** A hỏi B về hồ sơ. */
    public static void confront(CompanionEntity b) {
        MinecraftServer server = b.getServer();
        ServerWorld world = server.getOverworld();
        setChapter(server, 4);
        StoryState s = StoryState.get(server);
        BlockPos room = Blueprints.findSpot(world, s.home.add(0, 0, 14));
        if (room != null) Blueprints.whiteRoom(world, room);
        s.roomAt = room;
        s.markDirty();
        b.script("...Bạn tìm thấy nó rồi à.", "Mình không nghĩ bạn sẽ tìm được.",
                "Ừ. Đó là hồ sơ của mình.", "Mình có tham gia một chương trình nghiên cứu.",
                "Mình ở đây với bạn, còn cơ thể mình thì ở ngoài kia.",
                "Mình chỉ biết có vậy thôi.",
                room == null ? "Phòng của mình trắng lắm, không giống ở đây."
                        : "Mình muốn bạn xem một căn phòng. Toạ độ " + room.getX() + ", " + room.getZ() + ".");
    }

    private static void end(MinecraftServer server, ServerWorld world, CompanionEntity b) {
        StoryState s = StoryState.get(server);
        b.discard();
        s.respawnAt = 0;
        s.endAt = 0;
        BlockPos home = s.home;
        if (world.getBlockState(home).isReplaceable()
                && Blocks.WHITE_TULIP.getDefaultState().canPlaceAt(world, home)) {
            world.setBlockState(home, Blocks.WHITE_TULIP.getDefaultState());
        }
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        NbtCompound nbt = book.getOrCreateNbt();
        nbt.putString("title", "Gửi A");
        nbt.putString("author", "B");
        NbtList pages = new NbtList();
        for (String page : new String[] {
                "Nếu bạn đọc được cái này thì chắc mình ngủ lâu hơn mọi khi rồi.",
                "Ở đây mình được chạy, được trồng hoa, được có một người bạn.",
                "Đừng đứng chờ mình nhé. Ngoài kia còn nhiều chỗ để khám phá lắm."}) {
            pages.add(NbtString.of(Text.Serializer.toJson(Text.literal(page))));
        }
        nbt.put("pages", pages);
        ItemEntity item = new ItemEntity(world, home.getX() + 0.5, home.getY() + 0.5, home.getZ() + 0.5, book);
        item.setNeverDespawn();
        world.spawnEntity(item);
        setChapter(server, 6);
        Epilogue.plant(world, s);
    }
}
