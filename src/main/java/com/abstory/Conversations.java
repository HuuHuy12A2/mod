package com.abstory;

import java.util.List;
import java.util.Locale;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Câu hỏi có lựa chọn và trả lời khi người chơi gõ chat. */
public final class Conversations {
    private record Choice(String text, int affection, String reply) {}
    private record Question(String ask, String memory, List<Choice> choices) {}

    private static final List<Question> QUESTIONS = List.of(
        new Question("Bạn thích làm gì nhất ở đây?", "likes", List.of(
            new Choice("Xây nhà", 3, "Vậy mai mình xây thêm nhé!"),
            new Choice("Khám phá", 3, "Mình cũng muốn đi thật xa."),
            new Choice("Không biết nữa", 0, "Từ từ rồi bạn sẽ biết."))),
        new Question("Nếu trồng hoa trước nhà, bạn chọn màu gì?", "color", List.of(
            new Choice("Đỏ", 2, "Đỏ à, ấm áp ghê."),
            new Choice("Vàng", 2, "Vàng giống nắng nhỉ."),
            new Choice("Màu bạn thích", 5, "...Vậy là trắng. Cảm ơn bạn đã hỏi."))),
        new Question("Mai mình đi chơi cùng nhau không?", "promise", List.of(
            new Choice("Đi chứ", 5, "Hứa rồi đó!"),
            new Choice("Để xem đã", 0, "Ừ, khi nào rảnh nhé."),
            new Choice("Mình bận", -2, "Ừm... không sao đâu.")))
    );

    /** B đặt một câu hỏi chưa hỏi trong 3 ngày gần đây. Trả về false nếu không còn câu nào. */
    public static boolean ask(ServerPlayerEntity player, StoryState state) {
        long day = player.getServerWorld().getTimeOfDay() / 24000;
        for (int q = 0; q < QUESTIONS.size(); q++) {
            if (day - state.askedDay.getOrDefault(q, -100L) < 3) continue;
            Question question = QUESTIONS.get(q);
            state.askedDay.put(q, day);
            state.pending = q;
            state.pendingUntil = player.getServerWorld().getTime() + 1200;
            state.markDirty();
            player.sendMessage(Text.literal("<B> " + question.ask()), false);
            MutableText row = Text.literal("  ");
            for (int c = 0; c < question.choices().size(); c++) {
                String command = "/breply " + q + " " + c;
                row.append(Text.literal("[" + question.choices().get(c).text() + "] ")
                        .styled(s -> s.withColor(Formatting.AQUA)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))));
            }
            player.sendMessage(row, false);
            return true;
        }
        return false;
    }

    public static void answer(ServerPlayerEntity player, int q, int c) {
        StoryState state = StoryState.get(player.getServer());
        if (state.pending != q || player.getServerWorld().getTime() > state.pendingUntil
                || q < 0 || q >= QUESTIONS.size()) return;
        Question question = QUESTIONS.get(q);
        if (c < 0 || c >= question.choices().size()) return;
        Choice choice = question.choices().get(c);
        state.pending = -1;
        state.addAffection(choice.affection());
        state.remember(question.memory(), choice.text(), player.getServerWorld().getTimeOfDay() / 24000);
        player.sendMessage(Text.literal("<" + player.getName().getString() + "> " + choice.text()), false);
        player.sendMessage(Text.literal("<B> " + choice.reply()), false);
    }

    /** Đoán chủ đề từ câu người chơi gõ. */
    public static String topicOf(String message) {
        String m = message.toLowerCase(Locale.ROOT);
        if (m.contains("chào") || m.contains("hello") || m.equals("hi")) return "greet";
        if (m.contains("nhớ") || m.contains("kỷ niệm")) return "recall";
        if (m.contains("khỏe") || m.contains("sao rồi")) return "howareyou";
        if (m.contains("nhà")) return "home";
        if (m.contains("hoa")) return "seeflower";
        return "unknown";
    }
}
