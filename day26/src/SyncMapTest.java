import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * day26 练习 4（对比）：把 LostUpdate 实验改成"用 Collections.synchronizedMap 包一层"。
 *
 * <p>两个实验，结论不同，都必须看懂：
 * <ol>
 *   <li><b>丢数据实验</b>：8 线程对同一个 key 做"读-改-写"（get + put）。
 *       即使包了 synchronizedMap，也<b>照样丢</b>——因为它只保证单次方法调用互斥，
 *       get 和 put 之间别的线程可以插进来。必须自己把整段放进 synchronized(map)。</li>
 *   <li><b>吞吐实验</b>：4 线程各 20 万个<b>不同</b> key 的 put。
 *       synchronizedMap 不丢，但一把大锁让线程排队；CHM 锁桶，快得多。</li>
 * </ol>
 */
public class SyncMapTest {

    static final int WRITE_THREADS = 4;
    static final int WRITE_PER_THREAD = 200_000;

    static final int INC_THREADS = 8;
    static final int INC_PER_THREAD = 200_000;

    public static void main(String[] args) throws Exception {
        // ================= 实验一：同一个 key 的自增 =================
        System.out.println("===== 实验一：8 线程对同一个 key 自增 " + (INC_THREADS * INC_PER_THREAD) + " 次 =====");

        Map<String, Integer> a = Collections.synchronizedMap(new HashMap<>());
        incAll(a, false);
        System.out.println("[synchronizedMap，不加锁] 结果 = " + a.get("cnt")
                + "，期望 " + (INC_THREADS * INC_PER_THREAD) + " → 丢了");

        Map<String, Integer> b = Collections.synchronizedMap(new HashMap<>());
        incAll(b, true);
        System.out.println("[synchronizedMap + 整段锁 ] 结果 = " + b.get("cnt") + " → 不丢");

        Map<String, Integer> c = new ConcurrentHashMap<>();
        runInc(c);   // 不加锁，但用 merge（原子复合操作）
        System.out.println("[CHM + merge            ] 结果 = " + c.get("cnt") + " → 不丢");

        // ================= 实验二：不同 key 的写入吞吐 =================
        System.out.println("\n===== 实验二：4 线程各 20 万个不同 key 的 put =====");
        for (int round = 1; round <= 3; round++) {
            Map<Integer, Integer> sync = Collections.synchronizedMap(new HashMap<>());
            long t0 = System.nanoTime();
            putAll(sync);
            long t1 = System.nanoTime();

            Map<Integer, Integer> chm = new ConcurrentHashMap<>();
            long t2 = System.nanoTime();
            putAll(chm);
            long t3 = System.nanoTime();

            System.out.printf("round %d: synchronizedMap %6.1f ms (size=%d) | CHM %6.1f ms (size=%d) | 慢 %.2f 倍%n",
                    round, (t1 - t0) / 1e6, sync.size(), (t3 - t2) / 1e6, chm.size(),
                    (double) (t1 - t0) / (t3 - t2));
        }

        // ================= 对照：裸 HashMap =================
        System.out.println("\n===== 对照：裸 HashMap（4 线程各 2000 个不同 key，跑 5 轮）=====");
        for (int round = 1; round <= 5; round++) {
            Map<Integer, Integer> m = new HashMap<>();
            Thread[] ts = new Thread[WRITE_THREADS];
            for (int t = 0; t < WRITE_THREADS; t++) {
                final int base = t * 2000;
                ts[t] = new Thread(() -> {
                    for (int i = 0; i < 2000; i++) {
                        m.put(base + i, i);
                    }
                });
            }
            for (Thread t : ts) t.start();
            for (Thread t : ts) t.join();
            System.out.printf("round %d: size = %d（期望 8000）%n", round, m.size());
        }
    }

    /** withLock = true 时给 synchronizedMap 的复合操作整段加锁。 */
    static void incAll(Map<String, Integer> map, boolean withLock) throws InterruptedException {
        Thread[] ts = new Thread[INC_THREADS];
        for (int t = 0; t < INC_THREADS; t++) {
            ts[t] = new Thread(() -> {
                for (int i = 0; i < INC_PER_THREAD; i++) {
                    if (withLock) {
                        synchronized (map) {
                            Integer v = map.get("cnt");
                            map.put("cnt", v == null ? 1 : v + 1);
                        }
                    } else {
                        Integer v = map.get("cnt");        // 读
                        map.put("cnt", v == null ? 1 : v + 1);   // 改 + 写（中间可被插队）
                    }
                }
            });
        }
        for (Thread t : ts) t.start();
        for (Thread t : ts) t.join();
    }

    /** CHM 的原子复合操作：merge。 */
    static void runInc(Map<String, Integer> map) throws InterruptedException {
        Thread[] ts = new Thread[INC_THREADS];
        for (int t = 0; t < INC_THREADS; t++) {
            ts[t] = new Thread(() -> {
                for (int i = 0; i < INC_PER_THREAD; i++) {
                    map.merge("cnt", 1, Integer::sum);
                }
            });
        }
        for (Thread t : ts) t.start();
        for (Thread t : ts) t.join();
    }

    /** 4 线程各写 20 万个不同 key。 */
    static void putAll(Map<Integer, Integer> map) throws InterruptedException {
        Thread[] ts = new Thread[WRITE_THREADS];
        for (int t = 0; t < WRITE_THREADS; t++) {
            final int base = t * WRITE_PER_THREAD;
            ts[t] = new Thread(() -> {
                for (int i = 0; i < WRITE_PER_THREAD; i++) {
                    map.put(base + i, i);
                }
            });
        }
        for (Thread t : ts) t.start();
        for (Thread t : ts) t.join();
    }
}
