package com.abstory;

import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Lời thoại soạn sẵn, tránh lặp các câu vừa dùng. */
public final class Dialogue {
    private static final Map<String, List<String>> LINES = Map.ofEntries(
        Map.entry("hello", List.of("A, bạn đây rồi! Mình là B.")),
        Map.entry("day", List.of("Hôm nay mình đi khám phá đi?", "Trời đẹp nhỉ.", "Bạn đang làm gì thế?",
                "Mình thấy hình như phía kia có hang.", "Nhà mình còn thiếu gì không nhỉ?", "Đói thì nhớ ăn nhé.")),
        Map.entry("night", List.of("Tối rồi, mình về nhà thôi.", "Cẩn thận creeper đấy.", "Bạn ngủ chưa?",
                "Ban đêm yên tĩnh thật.")),
        Map.entry("rain", List.of("Mưa rồi!", "Mình thích nghe tiếng mưa.", "Vào nhà trú chút đi.")),
        Map.entry("flower", List.of("Cho mình á? Cảm ơn bạn.", "Đẹp quá, mình sẽ nhớ.", "Bạn biết mình thích hoa mà.")),
        Map.entry("manyflowers", List.of("Bạn tặng mình nhiều hoa lắm rồi đấy.", "Khu vườn của mình sắp đủ màu rồi.")),
        Map.entry("seeflower", List.of("Ở đây có hoa này.", "Màu này đẹp ghê.")),
        Map.entry("respawn", List.of("Ui, ban nãy đau thật. Mình về rồi.", "Lại tỉnh dậy ở nhà.")),
        Map.entry("danger", List.of("Coi chừng!", "Để mình lo!")),
        Map.entry("hungry", List.of("Mình hơi đói rồi.", "Bạn còn gì ăn không?")),
        Map.entry("food", List.of("Cảm ơn, mình cất để ăn.", "Ngon đấy, cảm ơn nhé.")),
        Map.entry("armor", List.of("Vừa khít luôn!", "Trông mình ổn không?")),
        Map.entry("sleep", List.of("Ưm... để mình ngủ thêm chút.", "Sáng rồi hẵng đi nhé.")),
        Map.entry("harvest", List.of("Lúa chín rồi, mình gặt nhé.", "Được mùa này.")),
        Map.entry("wood", List.of("Thêm ít gỗ cho nhà mình.", "Cây này chắc đấy.")),
        Map.entry("build", List.of("Mình dựng nhà cho hai đứa nhé!")),
        Map.entry("built", List.of("Xong rồi! Hai giường, mỗi đứa một cái.")),
        Map.entry("confused", List.of("Sao mình lại ở đây nhỉ?", "Mình vừa làm gì ấy... quên rồi.")),
        Map.entry("greet", List.of("Chào bạn!", "Mình đây.", "A, bạn gọi mình hả?")),
        Map.entry("close", List.of("Có bạn ở đây vui thật.", "Mình quen có bạn bên cạnh rồi.", "Nhà này là của hai đứa mình.")),
        Map.entry("howareyou", List.of("Mình ổn. Còn bạn?", "Bình thường thôi, đừng lo.")),
        Map.entry("home", List.of("Mình thích căn nhà này.", "Tối nhớ về nhà nhé.")),
        Map.entry("norecall", List.of("Mình với bạn còn chưa có nhiều kỷ niệm. Làm thêm nhé?")),
        Map.entry("saved", List.of("Cảm ơn nhé, suýt thì mình tiêu.", "Bạn đỡ cho mình kìa!")),
        Map.entry("hurt", List.of("Ui! Sao lại đánh mình?", "Đau đấy...")),
        Map.entry("unknown", List.of("Ừm, mình nghe đây.", "Vậy à?", "Mình chưa hiểu lắm."))
    );

    private static final Random RANDOM = new Random();

    public static String pick(String topic, Deque<String> recent) {
        List<String> all = LINES.getOrDefault(topic, Arrays.asList("..."));
        List<String> fresh = all.stream().filter(l -> !recent.contains(l)).toList();
        List<String> pool = fresh.isEmpty() ? all : fresh;
        String line = pool.get(RANDOM.nextInt(pool.size()));
        recent.addLast(line);
        while (recent.size() > 12) recent.removeFirst();
        return line;
    }
}
