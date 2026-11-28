import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * day26 练习 2（性能）：1000 个 key、8 个线程下的计数吞吐对比。
 *
 * <p>三种实现：
 * <ol>
 *   <li>Collections.synchronizedMap(new HashMap&lt;&gt;()) —— 一把大锁，复合操作还要自己再锁</li>
 *   <li>ConcurrentHashMap + merge —— 锁单个桶，推荐</li>
 *   <li>ConcurrentHashMap + LongAdder 值 —— 桶锁 + 分散计数，最高并发</li>
 * </ol>
 *
 * <p>指标：8 线程 × 每个线程 50 万次自增 = 400 万次。
 */
public class CounterBench {

    static final int THREADS = 8;
    static final int PER_THREAD = 500_000;
    static final int KEYS = 1000;

    public static void main(String[] args) {
        // 预热（JIT 编译），否则第一组会被严重高估
        for (int i = 0; i < 3; i++) {
            benchSync(10_000);
            benchMerge(10_000);
            benchAdder(10_000);
        }

        long t1 = benchSync(PER_THREAD);
        long t2 = benchMerge(PER_THREAD);
        long t3 = benchAdder(PER_THREAD);

        long total = (long) THREADS * PER_THREAD;
        System.out.printf("%n总操作数 = %,d（8 线程 × %,d）%n", total, PER_THREAD);
        System.out.printf("synchronizedMap + 手动锁 : %6.1f ms   %,d ops/s%n", t1 / 1e6, (long) (total / (t1 / 1e9)));
        System.out.printf("CHM + merge             : %6.1f ms   %,d ops/s%n", t2 / 1e6, (long) (total / (t2 / 1e9)));
        System.out.printf("CHM + LongAdder         : %6.1f ms   %,d ops/s%n", t3 / 1e6, (long) (total / (t3 / 1e9)));
        System.out.printf("%nmerge 比 synchronizedMap 快 %.2f 倍，LongAdder 比 merge 快 %.2f 倍%n",
                (double) t1 / t2, (double) t2 / t3);
    }

    /** 一把大锁：get 和 put 之间必须自己同步，否则会丢自增。 */
    static long benchSync(int perThread) {
        Map<String, Integer> map = Collections.synchronizedMap(new HashMap<>());
        long t0 = System.nanoTime();
        runThreads(perThread, r -> {
            String k = "k" + r.nextInt(KEYS);
            synchronized (map) {                    // 复合操作必须整段加锁
                Integer v = map.get(k);
                map.put(k, v == null ? 1 : v + 1);
            }
        });
        return System.nanoTime() - t0;
    }

    /** CHM + merge：锁桶头 + CAS。 */
    static long benchMerge(int perThread) {
        Map<String, Integer> map = new ConcurrentHashMap<>();
        long t0 = System.nanoTime();
        runThreads(perThread, r -> map.merge("k" + r.nextInt(KEYS), 1, Integer::sum));
        return System.nanoTime() - t0;
    }

    /** CHM + LongAdder：值是可分散累加的计数器。 */
    static long benchAdder(int perThread) {
        ConcurrentHashMap<String, LongAdder> map = new ConcurrentHashMap<>();
        long t0 = System.nanoTime();
        runThreads(perThread, r -> map.computeIfAbsent("k" + r.nextInt(KEYS), x -> new LongAdder()).increment());
        return System.nanoTime() - t0;
    }

    interface Op {
        void run(Random r);
    }

    static void runThreads(int perThread, Op op) {
        Thread[] ts = new Thread[THREADS];
        for (int t = 0; t < THREADS; t++) {
            final int seed = t;
            ts[t] = new Thread(() -> {
                Random r = new Random(seed);
                for (int i = 0; i < perThread; i++) {
                    op.run(r);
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
