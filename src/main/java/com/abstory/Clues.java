package com.abstory;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

/** Đặt các thùng chứa manh mối. B không biết và không nhắc đến chúng. */
public final class Clues {
    public static ItemStack book(String title, String author, String... text) {
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        NbtCompound nbt = stack.getOrCreateNbt();
        nbt.putString("title", title);
        nbt.putString("author", author);
        NbtList pages = new NbtList();
        for (String page : text) pages.add(NbtString.of(Text.Serializer.toJson(Text.literal(page))));
        nbt.put("pages", pages);
        return stack;
    }

    private static BlockPos surface(ServerWorld world, BlockPos p) {
        world.getChunk(p); // bảo đảm khu vực đã được tạo trước khi đo độ cao
        return world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, p);
    }

    private static boolean place(ServerWorld world, BlockPos pos, ItemStack item) {
        if (!world.getBlockState(pos).isReplaceable()) pos = surface(world, pos);
        world.setBlockState(pos, Blocks.BARREL.getDefaultState());
        if (!(world.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) return false;
        barrel.setStack(13, item);
        barrel.markDirty();
        return true;
    }

    private static String where(BlockPos p) {
        return Base64.getEncoder().encodeToString((p.getX() + " " + p.getZ()).getBytes(StandardCharsets.UTF_8));
    }

    public static void tick(MinecraftServer server) {
        ServerWorld world = server.getOverworld();
        StoryState s = StoryState.get(server);
        BlockPos b = s.home.add(-46, 0, 33);
        BlockPos c = s.home.add(55, 0, 61);

        if ((s.clues & 1) == 0 && s.chapter >= 2 && (s.chapter > 2 || s.disconnected)) {
            if (place(world, surface(world, s.home.add(18, 0, -14)), book("Nhật ký bảo trì", "KTV",
                    "Phiên bị ngắt. Hồ sơ đã chuyển vào thư mục kho_luu_tru.",
                    "Mã đối tượng: 4D 4E 2D 30 31 36",
                    "Trạm kế tiếp (x z): " + where(b)))) set(s, 1);
        }
        if ((s.clues & 2) == 0 && s.chapter >= 3) {
            if (place(world, surface(world, b), book("Tờ ghi vội", "KTV",
                    "Đặt mật khẩu theo thứ con bé thích, rồi dịch mỗi chữ tới 3 bậc: KRDWXOLS",
                    "Quy tắc ghép mật khẩu nằm ở trạm cuối: " + where(c)))) set(s, 2);
        }
        if ((s.clues & 4) == 0 && s.chapter >= 3) {
            if (place(world, surface(world, c), book("Quy định hồ sơ", "Lưu trữ",
                    "Mật khẩu tệp = từ khóa (viết hoa, liền) + ba chữ số của mã đối tượng.",
                    "Đọc xong, nhập mã xác nhận trong tệp: /bfile <mã đã giải>"))) set(s, 4);
        }
        if ((s.clues & 8) == 0 && s.chapter >= 4) {
            BlockPos spot = s.roomAt != null ? s.roomAt.add(1, 0, 1) : surface(world, s.home.add(0, 0, 18));
            if (place(world, spot, book("Phiếu trực", "Y tá",
                    "Phụ lục PL-02. Mật khẩu: 54 49 4E 48 49 45 55"))) set(s, 8);
        }
    }

    private static void set(StoryState s, int bit) {
        s.clues |= bit;
        s.markDirty();
    }
}
