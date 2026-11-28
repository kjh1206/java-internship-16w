import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * day26 练习 3（设计）：带过期时间的本地缓存（TTL 5 秒），并发安全。
 *
 * <p>核心思路：值不直接存数据，而是存一个 {@code Entry{value, expireAt}}。
 * <ul>
 *   <li>put：写入 value + 过期时间戳（now + ttl）</li>
 *   <li>get：读到后先判断是否过期，过期就删掉并返回 null（惰性删除）</li>
 *   <li>并发安全靠 ConcurrentHashMap：单次读写原子，惰性删除用 remove(k, entry) 做 CAS</li>
 * </ul>
 *
 * <p>为什么不用"定时任务扫全表"？因为全表扫描是 O(n)，而惰性删除只在访问时付出代价；
 * 生产环境通常两者结合（后台低频扫描 + 访问时惰性检查）。
 */
public class ExpiringCache<K, V> {

    /** 缓存条目：值 + 过期时间点（System.nanoTime 的毫秒）。 */
    private static class Entry<V> {
        final V value;
        final long expireAt;

        Entry(V value, long expireAt) {
            this.value = value;
            this.expireAt = expireAt;
        }

        boolean expired() {
            return System.currentTimeMillis() > expireAt;
        }
    }

    private final ConcurrentHashMap<K, Entry<V>> map = new ConcurrentHashMap<>();
    private final long ttlMillis;

    public ExpiringCache(long ttlMillis) {
        this.ttlMillis = ttlMillis;
    }

    /** 写：覆盖旧值，重新计时。 */
    public void put(K key, V value) {
        map.put(key, new Entry<>(value, System.currentTimeMillis() + ttlMillis));
    }

    /** 读：过期就删并返回 null。 */
    public V get(K key) {
        Entry<V> e = map.get(key);
        if (e == null) {
            return null;
        }
        if (e.expired()) {
            // remove(k, e)：只有当前仍是这个 entry 才删，避免误删刚被 put 覆盖的新值
            map.remove(key, e);
            return null;
        }
        return e.value;
    }

    /** 只有 key 存在且未过期才返回 true。 */
    public boolean containsKey(K key) {
        return get(key) != null;
    }

    public int size() {
        return map.size();          // 注意：包含已过期但还没被访问的条目
    }

    /** 主动清理：低频调用即可，返回清掉的条数。 */
    public int purgeExpired() {
        int removed = 0;
        for (Map.Entry<K, Entry<V>> e : map.entrySet()) {
            if (e.getValue().expired() && map.remove(e.getKey(), e.getValue())) {
                removed++;
            }
        }
        return removed;
    }

    // ---------------- 测试 ----------------

    public static void main(String[] args) throws Exception {
        ExpiringCache<String, String> cache = new ExpiringCache<>(500);   // 测试用 0.5 秒

        cache.put("token", "abc123");
        System.out.println("刚写入 get(token) = " + cache.get("token"));        // abc123
        Thread.sleep(300);
        System.out.println("300ms 后 get(token) = " + cache.get("token"));      // abc123
        Thread.sleep(300);
        System.out.println("600ms 后 get(token) = " + cache.get("token"));      // null
        System.out.println("过期后 size() = " + cache.size() + "（惰性删除已把它删掉）");

        // 覆盖会重新计时
        cache.put("k", "v1");
        Thread.sleep(300);
        cache.put("k", "v2");          // 重新计时
        Thread.sleep(300);
        System.out.println("覆盖后再等 300ms get(k) = " + cache.get("k"));      // v2 还在

        // 并发测试：8 线程各写各的 key，同时读
        ExpiringCache<Integer, Integer> cc = new ExpiringCache<>(5_000);
        Thread[] ts = new Thread[8];
        for (int t = 0; t < ts.length; t++) {
            final int base = t * 1000;
            ts[t] = new Thread(() -> {
                for (int i = 0; i < 1000; i++) {
                    cc.put(base + i, i);
                }
                for (int i = 0; i < 1000; i++) {
                    if (cc.get(base + i) == null) {
                        System.out.println("读不到 " + (base + i));
                    }
                }
            });
        }
        for (Thread t : ts) t.start();
        for (Thread t : ts) t.join();
        System.out.println("并发 8×1000 写入并读回：size = " + cc.size() + "（期望 8000）");

        // 过期清理
        ExpiringCache<String, String> c2 = new ExpiringCache<>(100);
        for (int i = 0; i < 100; i++) {
            c2.put("k" + i, "v" + i);
        }
        Thread.sleep(150);
        System.out.println("全部过期后 purgeExpired() 清掉 = " + c2.purgeExpired() + " 条，剩余 size = " + c2.size());
    }
}
