import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 练 3：Files.readAllLines 统计行数、最长行、出现最多的单词
 *
 * 考点：
 *  1. Files.readAllLines 会把整个文件读进 List<String> —— 方便，但文件大时占内存（见末尾说明）
 *  2. 分词要用正则 strip 掉标点（"hello," 和 "hello" 必须算同一个词）
 *  3. 出现次数相同时的处理要明确（这里保留"先出现的"）
 */
public class TextStats {

    public static void main(String[] args) throws IOException {
        Path file = Path.of("sample.txt");
        ensureSample(file);                       // 没有样例文件就先造一个

        // ① 一次读全部行（UTF-8）
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);

        int lineCount = lines.size();
        System.out.println("行数 = " + lineCount);

        // ② 最长行（注意中文按字符数，不是字节数）
        String longest = "";
        int longestNo = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).length() > longest.length()) {
                longest = lines.get(i);
                longestNo = i + 1;
            }
        }
        System.out.println("最长行 = 第 " + longestNo + " 行（" + longest.length() + " 字符）：" + longest);

        // ③ 词频
        Map<String, Integer> freq = new LinkedHashMap<>();
        int totalWords = 0;
        for (String line : lines) {
            for (String w : tokenize(line)) {
                freq.merge(w, 1, Integer::sum);
                totalWords++;
            }
        }

        String topWord = null;
        int topCount = 0;
        for (Map.Entry<String, Integer> e : freq.entrySet()) {
            if (e.getValue() > topCount) {      // 严格大于 → 并列时保留先出现的
                topWord = e.getKey();
                topCount = e.getValue();
            }
        }
        System.out.println("总词数 = " + totalWords + "，不同词 = " + freq.size());
        System.out.println("出现最多 = \"" + topWord + "\"（" + topCount + " 次）");

        // ④ 顺带：Top3
        System.out.println("Top3 = " + top3(freq));
    }

    /** 切词：小写化 + 只保留字母/数字/中文，其余当分隔符 */
    static List<String> tokenize(String line) {
        List<String> out = new ArrayList<>();
        for (String w : line.toLowerCase(Locale.ROOT).split("[^\\p{IsAlphabetic}\\p{IsDigit}]+")) {
            if (!w.isEmpty()) out.add(w);
        }
        return out;
    }

    static List<String> top3(Map<String, Integer> freq) {
        return freq.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(3)
                .map(e -> e.getKey() + "=" + e.getValue())
                .toList();
    }

    /** 造一个样例文件（只有不存在时才写） */
    static void ensureSample(Path file) throws IOException {
        if (Files.exists(file)) return;
        List<String> text = List.of(
                "Spring makes java java Java development easier,",
                "but Spring is built on reflection and annotations.",
                "Annotations are metadata; they do nothing by themselves.",
                "The framework reads annotations at runtime and acts on them.",
                "This is the same trick behind @Route and @RequestMapping.",
                "Java java JAVA appears many times in this sample.");
        Files.write(file, text, StandardCharsets.UTF_8);
        System.out.println("[已生成样例文件] " + file.toAbsolutePath());
    }
}
