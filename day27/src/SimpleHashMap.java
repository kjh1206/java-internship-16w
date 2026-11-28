import java.util.Objects;

/**
 * Day 27 产出：手写简化版 HashMap（数组 + 链表 + 扩容 + 树化阈值判断）。
 *
 * <p>只保留 5 个骨架，不做红黑树（树化只打印提示）：
 * <ol>
 *   <li>存储：Node[] table，Node 有 hash/key/value/next</li>
 *   <li>定位：index = (n - 1) & hash，n 必须是 2 的幂</li>
 *   <li>冲突：桶内链表尾插；hash 相同且 equals 为 true 时覆盖 value</li>
 *   <li>扩容：size + 1 > threshold 时容量翻倍，所有节点重算下标</li>
 *   <li>树化：链表长度 >= 8 且容量 < 64 先扩容；容量 >= 64 时提示"该树化了"</li>
 * </ol>
 *
 * <p>复杂度：put/get/remove 平均 O(1)，最坏 O(n)（全撞一个桶）。
 */
public class SimpleHashMap<K, V> {

    /** 桶节点：单向链表。 */
    static class Node<K, V> {
        final int hash;
        final K key;
        V value;
        Node<K, V> next;

        Node(int hash, K key, V value, Node<K, V> next) {
            this.hash = hash;
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private Node<K, V>[] table;          // 桶数组，懒初始化
    private int size;                    // 键值对个数
    private int threshold;               // 扩容阈值 = 容量 × 0.75

    private static final float LOAD_FACTOR = 0.75f;
    private static final int DEFAULT_CAP = 16;
    private static final int TREEIFY_THRESHOLD = 8;    // 链表长度达到 8 考虑树化
    private static final int MIN_TREEIFY_CAP = 64;     // 但容量至少 64

    // ---------------- 核心：hash 与下标 ----------------

    /** 扰动函数：把高 16 位异或到低 16 位，减少碰撞。 */
    static int hash(Object key) {
        int h;
        return (key == null) ? 0 : (h = key.hashCode()) ^ (h >>> 16);
    }

    /** 下标 = (容量 - 1) & hash，等价于 hash % 容量（前提容量是 2 的幂）。 */
    private int index(int hash, int cap) {
        return (cap - 1) & hash;
    }

    // ---------------- put ----------------

    /**
     * 放入键值对。返回旧值（新增返回 null）。
     */
    public V put(K key, V value) {
        if (table == null) {
            resize();                                    // ① 懒初始化到 16
        }
        int hash = hash(key);
        int i = index(hash, table.length);
        Node<K, V> p = table[i];

        if (p == null) {                                 // ② 桶空：直接放
            table[i] = new Node<>(hash, key, value, null);
        } else {
            Node<K, V> e = p;
            int chainLen = 1;
            while (true) {
                if (e.hash == hash && Objects.equals(e.key, key)) {   // ③ 覆盖
                    V old = e.value;
                    e.value = value;
                    return old;                          // 覆盖不算新增，不改 size
                }
                chainLen++;
                if (e.next == null) {                    // ④ 尾插
                    e.next = new Node<>(hash, key, value, null);
                    if (chainLen >= TREEIFY_THRESHOLD) {
                        treeifyOrGrow(i);                // ⑤ 树化判断
                    }
                    break;
                }
                e = e.next;
            }
        }
        if (++size > threshold) {                        // ⑥ 超阈值扩容
            resize();
        }
        return null;
    }

    // ---------------- get ----------------

    public V get(Object key) {
        if (table == null) {
            return null;
        }
        int hash = hash(key);
        for (Node<K, V> e = table[index(hash, table.length)]; e != null; e = e.next) {
            if (e.hash == hash && Objects.equals(e.key, key)) {
                return e.value;
            }
        }
        return null;
    }

    // ---------------- remove ----------------

    public V remove(Object key) {
        if (table == null) {
            return null;
        }
        int hash = hash(key);
        int i = index(hash, table.length);
        Node<K, V> e = table[i];
        Node<K, V> prev = null;
        while (e != null) {
            if (e.hash == hash && Objects.equals(e.key, key)) {
                if (prev == null) {
                    table[i] = e.next;               // 删的是桶头
                } else {
                    prev.next = e.next;              // 删中间或尾部
                }
                e.next = null;                       // 断开引用，利于 GC
                size--;
                return e.value;
            }
            prev = e;
            e = e.next;
        }
        return null;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    /** 暴露容量，仅用于测试观察扩容行为。 */
    int capacity() {
        return table == null ? 0 : table.length;
    }

    int threshold() {
        return threshold;
    }

    // ---------------- 扩容 ----------------

    @SuppressWarnings("unchecked")
    private void resize() {
        Node<K, V>[] oldTab = table;
        int oldCap = (oldTab == null) ? 0 : oldTab.length;
        int newCap = (oldCap == 0) ? DEFAULT_CAP : oldCap << 1;   // 翻倍
        Node<K, V>[] newTab = (Node<K, V>[]) new Node[newCap];
        threshold = (int) (newCap * LOAD_FACTOR);

        if (oldTab != null) {
            for (int j = 0; j < oldCap; j++) {
                Node<K, V> e = oldTab[j];
                if (e == null) {
                    continue;
                }
                oldTab[j] = null;                     // 老桶置空，帮 GC
                if (e.next == null) {
                    newTab[index(e.hash, newCap)] = e;            // 单节点直接放
                } else {
                    while (e != null) {                           // 链表：重算下标头插
                        Node<K, V> next = e.next;
                        int idx = index(e.hash, newCap);
                        e.next = newTab[idx];
                        newTab[idx] = e;
                        e = next;
                    }
                }
            }
        }
        table = newTab;
    }

    // ---------------- 树化判断 ----------------

    private void treeifyOrGrow(int bucketIndex) {
        if (table.length < MIN_TREEIFY_CAP) {
            resize();                                  // 容量不够：先扩容，不谈树化
        } else {
            System.out.println("[提示] 桶 " + bucketIndex + " 链表已达 8，该树化了（简化版仍用链表）");
        }
    }

    // ---------------- 测试 ----------------

    /** 测试用的 key：hashCode 恒为 1，必然撞同一个桶。 */
    static class BadKey {
        final int id;

        BadKey(int id) {
            this.id = id;
        }

        @Override
        public int hashCode() {
            return 1;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof BadKey && ((BadKey) o).id == this.id;
        }

        @Override
        public String toString() {
            return "BadKey(" + id + ")";
        }
    }

    static int pass = 0;
    static int fail = 0;

    static void check(String name, boolean ok) {
        if (ok) {
            pass++;
            System.out.println("[OK]   " + name);
        } else {
            fail++;
            System.out.println("[FAIL] " + name);
        }
    }

    public static void main(String[] args) {
        // ① 新增 + 读取
        SimpleHashMap<String, Integer> m = new SimpleHashMap<>();
        m.put("a", 1);
        check("新增后 get", m.get("a") == 1);
        check("size = 1", m.size() == 1);
        check("首次 put 容量 16", m.capacity() == 16);
        check("阈值 = 12", m.threshold() == 12);

        // ② 覆盖：返回旧值，size 不变
        check("覆盖返回旧值", m.put("a", 2) == 1);
        check("覆盖后 size 不变", m.size() == 1);
        check("覆盖后值更新", m.get("a") == 2);

        // ③ 冲突：hashCode 相同的两个 key
        SimpleHashMap<BadKey, Integer> c = new SimpleHashMap<>();
        c.put(new BadKey(1), 100);
        c.put(new BadKey(2), 200);
        check("冲突 key1", c.get(new BadKey(1)) == 100);
        check("冲突 key2", c.get(new BadKey(2)) == 200);
        check("冲突后 size = 2", c.size() == 2);

        // ④ 扩容：塞 40 个，全部能取回
        SimpleHashMap<String, Integer> g = new SimpleHashMap<>();
        for (int i = 0; i < 40; i++) {
            g.put("k" + i, i);
        }
        boolean allOk = true;
        for (int i = 0; i < 40; i++) {
            if (g.get("k" + i) != i) {
                allOk = false;
            }
        }
        check("扩容后 40 个全部可取", allOk);
        check("40 个后容量 >= 64", g.capacity() >= 64);
        check("40 个后 size = 40", g.size() == 40);

        // ⑤ 删除：删桶头、删中间、删不存在
        SimpleHashMap<String, Integer> r = new SimpleHashMap<>();
        r.put("x", 1);
        r.put("y", 2);
        check("删除返回旧值", r.remove("x") == 1);
        check("删除后 size = 1", r.size() == 1);
        check("删除不存在的 key", r.remove("zzz") == null);

        // ⑥ 1000 个随机 key
        SimpleHashMap<Integer, Integer> big = new SimpleHashMap<>();
        for (int i = 0; i < 1000; i++) {
            big.put(i, i * 2);
        }
        check("1000 个 key size = 1000", big.size() == 1000);
        check("1000 个 key 抽查", big.get(999) == 1998 && big.get(0) == 0);
        System.out.println("       最终容量 = " + big.capacity() + "，阈值 = " + big.threshold());

        // ⑦ 树化分支：往同一个桶塞 9 个，看是扩容还是提示树化
        System.out.println("\n--- 树化分支实验（往同一个桶塞 9 个）---");
        SimpleHashMap<BadKey, Integer> t = new SimpleHashMap<>();
        for (int i = 0; i < 9; i++) {
            t.put(new BadKey(i), i);
            System.out.println("  放入第 " + (i + 1) + " 个：容量=" + t.capacity()
                    + "，size=" + t.size());
        }

        System.out.println("\n结果：通过 " + pass + " 项，失败 " + fail + " 项");
    }
}
