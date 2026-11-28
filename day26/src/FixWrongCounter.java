import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * day26 练习 1（改错）：这个"线程安全计数器"错在哪？
 *
 * <pre>
 * ConcurrentHashMap&lt;String, Integer&gt; cnt = new ConcurrentHashMap&lt;&gt;();
 * void inc(String k) {
 *     Integer v = cnt.get(k);
 *     cnt.put(k, v == null ? 1 : v + 1);
 * }
 * </pre>
 *
 * <p>错误原因：<b>get 和 put 是两个独立操作，中间没有任何保护</b>。
 * 两个线程可能同时读到 v = 5，然后都写 6 —— 一次自增被吃掉。<br>
 * 换成 CHM 只保证"单次 get / 单次 put"是线程安全的，
 * 保证不了"读-改-写"这个复合操作。
 *
 * <p>正确做法有三种，本文件都实测一遍：
 * <ol>
 *   <li>merge —— 最简单</li>
 *   <li>compute / computeIfPresent —— 更灵活</li>
 *   <li>值换成 LongAdder —— 高并发下最快</li>
 * </ol>
 */
public class FixWrongCounter {

    static final int THREADS = 8;
    static final int PER_THREAD = 50_000;
    static final int KEYS = 1000;

    public static void main(String[] args) {
        System.out.println("每个 key 期望计数 = " + (THREADS * PER_THREAD / KEYS));

        // ---------- 错误写法 ----------
        Map<String, Integer> wrong = new ConcurrentHashMap<>();
        runCount(THREADS, PER_THREAD, KEYS, k -> {
            Integer v = wrong.get(k);
            wrong.put(k, v == null ? 1 : v + 1);       // 读-改-写，非原子
        });
        long sum1 = wrong.values().stream().mapToLong(Integer::longValue).sum();
        System.out.println("[错误写法]    总和 = " + sum1 + "，期望 " + (long) THREADS * PER_THREAD
                + "，丢 " + (THREADS * (long) PER_THREAD - sum1));

        // ---------- 正确写法 1：merge ----------
        Map<String, Integer> m2 = new ConcurrentHashMap<>();
        runCount(THREADS, PER_THREAD, KEYS, k -> m2.merge(k, 1, Integer::sum));
        long sum2 = m2.values().stream().mapToLong(Integer::longValue).sum();
        System.out.println("[merge]       总和 = " + sum2 + "，丢 " + (THREADS * (long) PER_THREAD - sum2));

        // ---------- 正确写法 2：compute ----------
        Map<String, Integer> m3 = new ConcurrentHashMap<>();
        runCount(THREADS, PER_THREAD, KEYS, k -> m3.compute(k, (key, v) -> v == null ? 1 : v + 1));
        long sum3 = m3.values().stream().mapToLong(Integer::longValue).sum();
        System.out.println("[compute]     总和 = " + sum3 + "，丢 " + (THREADS * (long) PER_THREAD - sum3));

        // ---------- 正确写法 3：LongAdder ----------
        ConcurrentHashMap<String, LongAdder> m4 = new ConcurrentHashMap<>();
        runCount(THREADS, PER_THREAD, KEYS, k -> m4.computeIfAbsent(k, x -> new LongAdder()).increment());
        long sum4 = m4.values().stream().mapToLong(LongAdder::sum).sum();
        System.out.println("[LongAdder]   总和 = " + sum4 + "，丢 " + (THREADS * (long) PER_THREAD - sum4));

        System.out.println("\n结论：错误写法丢的是自增，不是数据丢失 —— key 还在，值少了。");
    }

    interface Inc {
        void inc(String key);
    }

    /** 8 个线程，每个线程做 perThread 次自增，key 分散在 keys 个 key 上。 */
    static void runCount(int threads, int perThread, int keys, Inc inc) {
        Thread[] ts = new Thread[threads];
        for (int t = 0; t < threads; t++) {
            final int seed = t;
            ts[t] = new Thread(() -> {
                java.util.Random r = new java.util.Random(seed);
                for (int i = 0; i < perThread; i++) {
                    inc.inc("k" + r.nextInt(keys));
                }
            });
        }
        for (Thread th : ts) th.start();
        for (Thread th : ts) {
            try {
                th.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
