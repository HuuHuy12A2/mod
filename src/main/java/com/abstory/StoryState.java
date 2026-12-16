package com.abstory;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

/** Trí nhớ của B, lưu theo thế giới nên không mất khi B chết hoặc khi thoát game. */
public class StoryState extends PersistentState {
    public boolean spawned;
    public long respawnAt;
    public BlockPos home = BlockPos.ORIGIN;
    public int flowers;
    public int deaths;
    public long[] memorySpots = new long[0];
    public int memoriesRead;
    public boolean memorial;
    public int clues;
    public BlockPos roomAt;
    public int chapter = 1;
    public long chapterDay = -1;
    public boolean disconnected;
    public boolean dossier;
    public long endAt;
    public BlockPos houseAt;
    public int houseStep;
    public boolean houseDone;
    public NbtCompound savedB;
    public int affection = 10;
    public int pending = -1;
    public long pendingUntil;
    public final Map<Integer, Long> askedDay = new HashMap<>();
    public final Deque<String> recentLines = new ArrayDeque<>();
    private NbtList memories = new NbtList();

    public void addAffection(int amount) {
        affection = Math.max(0, Math.min(100, affection + amount));
        markDirty();
    }

    /** Giữ tối đa 60 ký ức gần nhất. */
    public void remember(String type, String detail, long day) {
        NbtCompound m = new NbtCompound();
        m.putString("type", type);
        m.putString("detail", detail);
        m.putLong("day", day);
        memories.add(m);
        while (memories.size() > 60) memories.remove(0);
        markDirty();
    }

    /** Một câu nhắc lại kỷ niệm, hoặc null nếu chưa có. */
    public String recall(Random random, long today) {
        if (memories.isEmpty()) return null;
        NbtCompound m = memories.getCompound(random.nextInt(memories.size()));
        long ago = today - m.getLong("day");
        String when = ago <= 0 ? "Hôm nay" : ago == 1 ? "Hôm qua" : "Mấy hôm trước";
        String d = m.getString("detail");
        return when + switch (m.getString("type")) {
            case "flower" -> " bạn tặng mình hoa, mình vẫn nhớ.";
            case "food" -> " bạn cho mình đồ ăn. Ngon lắm.";
            case "armor" -> " bạn đưa giáp cho mình, mình thấy yên tâm hẳn.";
            case "saved" -> " bạn đã đỡ cho mình một phen đấy.";
            case "likes" -> " bạn bảo thích: " + d + ". Mình để ý rồi.";
            case "color" -> " bạn chọn hoa: " + d + ".";
            case "promise" -> " mình rủ bạn đi chơi, bạn nói: " + d + ".";
            case "house" -> " mình với bạn có nhà chung rồi đấy.";
            default -> " mình với bạn đã ở cùng nhau.";
        };
    }

    public static StoryState get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager()
                .getOrCreate(StoryState::read, StoryState::new, "abstory");
    }

    private static StoryState read(NbtCompound nbt) {
        StoryState s = new StoryState();
        s.spawned = nbt.getBoolean("spawned");
        s.respawnAt = nbt.getLong("respawnAt");
        s.home = BlockPos.fromLong(nbt.getLong("home"));
        s.flowers = nbt.getInt("flowers");
        s.deaths = nbt.getInt("deaths");
        s.affection = nbt.contains("affection") ? nbt.getInt("affection") : 10;
        s.memories = nbt.getList("memories", NbtElement.COMPOUND_TYPE);
        NbtCompound asked = nbt.getCompound("asked");
        for (String k : asked.getKeys()) s.askedDay.put(Integer.parseInt(k), asked.getLong(k));
        for (NbtElement e : nbt.getList("recent", NbtElement.STRING_TYPE)) s.recentLines.add(e.asString());
        if (nbt.contains("chapter")) {
            s.chapter = nbt.getInt("chapter");
            s.chapterDay = nbt.getLong("chapterDay");
        }
        s.disconnected = nbt.getBoolean("disconnected");
        s.dossier = nbt.getBoolean("dossier");
        s.endAt = nbt.getLong("endAt");
        if (nbt.contains("houseAt")) s.houseAt = BlockPos.fromLong(nbt.getLong("houseAt"));
        s.houseStep = nbt.getInt("houseStep");
        s.houseDone = nbt.getBoolean("houseDone");
        if (nbt.contains("savedB")) s.savedB = nbt.getCompound("savedB");
        s.clues = nbt.getInt("clues");
        if (nbt.contains("roomAt")) s.roomAt = BlockPos.fromLong(nbt.getLong("roomAt"));
        s.memorySpots = nbt.getLongArray("memorySpots");
        s.memoriesRead = nbt.getInt("memoriesRead");
        s.memorial = nbt.getBoolean("memorial");
        return s;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        nbt.putBoolean("spawned", spawned);
        nbt.putLong("respawnAt", respawnAt);
        nbt.putLong("home", home.asLong());
        nbt.putInt("flowers", flowers);
        nbt.putInt("deaths", deaths);
        nbt.putInt("affection", affection);
        nbt.put("memories", memories.copy());
        NbtCompound asked = new NbtCompound();
        askedDay.forEach((k, v) -> asked.putLong(String.valueOf(k), v));
        nbt.put("asked", asked);
        NbtList recent = new NbtList();
        recentLines.forEach(l -> recent.add(NbtString.of(l)));
        nbt.put("recent", recent);
        nbt.putInt("chapter", chapter);
        nbt.putLong("chapterDay", chapterDay);
        nbt.putBoolean("disconnected", disconnected);
        nbt.putBoolean("dossier", dossier);
        nbt.putLong("endAt", endAt);
        if (houseAt != null) nbt.putLong("houseAt", houseAt.asLong());
        nbt.putInt("houseStep", houseStep);
        nbt.putBoolean("houseDone", houseDone);
        if (savedB != null) nbt.put("savedB", savedB);
        nbt.putInt("clues", clues);
        if (roomAt != null) nbt.putLong("roomAt", roomAt.asLong());
        nbt.putLongArray("memorySpots", memorySpots);
        nbt.putInt("memoriesRead", memoriesRead);
        nbt.putBoolean("memorial", memorial);
        return nbt;
    }
}
