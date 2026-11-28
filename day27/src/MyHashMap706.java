/**
 * LC 706 设计哈希映射（不用任何现成的哈希表类）。
 *
 * <p>做法：数组 + 链表（拉链法）。桶数取质数 769。
 * <ul>
 *   <li>桶数用质数：如果桶数是 1000 这种合数，key 末位相同的都会挤在一个桶里</li>
 *   <li>每个桶是一个链表，节点存 {key, value}</li>
 *   <li>put/get/remove 都是 O(1 + 桶内链表长度)</li>
 * </ul>
 */
public class MyHashMap706 {

    /** 链节点。 */
    private static class Entry {
        int key;
        int value;
        Entry next;

        Entry(int key, int value, Entry next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private static final int BUCKETS = 769;       // 质数
    private final Entry[] data = new Entry[BUCKETS];

    public MyHashMap706() {
    }

    private int hash(int key) {
        return key % BUCKETS;
    }

    /** 存在就改值，不存在就头插。 */
    public void put(int key, int value) {
        int i = hash(key);
        for (Entry e = data[i]; e != null; e = e.next) {
            if (e.key == key) {
                e.value = value;      // 已有：只改值
                return;
            }
        }
        data[i] = new Entry(key, value, data[i]);   // 没有：头插
    }

    /** 不存在返回 -1。 */
    public int get(int key) {
        int i = hash(key);
        for (Entry e = data[i]; e != null; e = e.next) {
            if (e.key == key) {
                return e.value;
            }
        }
        return -1;
    }

    /** 不存在就什么都不做。 */
    public void remove(int key) {
        int i = hash(key);
        Entry prev = null;
        for (Entry e = data[i]; e != null; prev = e, e = e.next) {
            if (e.key == key) {
                if (prev == null) {
                    data[i] = e.next;   // 删的是桶头
                } else {
                    prev.next = e.next; // 删中间
                }
                return;
            }
        }
    }

    /** 调试用：统计最长的桶有多长。 */
    int maxChain() {
        int max = 0;
        for (Entry e : data) {
            int len = 0;
            for (Entry p = e; p != null; p = p.next) {
                len++;
            }
            if (len > max) {
                max = len;
            }
        }
        return max;
    }

    // ---------------- 测试 ----------------

    public static void main(String[] args) {
        MyHashMap706 m = new MyHashMap706();
        m.put(1, 1);
        m.put(2, 2);
        System.out.println("get(1) = " + m.get(1) + "  (期望 1)");
        System.out.println("get(3) = " + m.get(3) + "  (期望 -1)");
        m.put(2, 1);
        System.out.println("put(2,1) 后 get(2) = " + m.get(2) + "  (期望 1)");
        m.remove(2);
        System.out.println("remove(2) 后 get(2) = " + m.get(2) + "  (期望 -1)");

        // 覆盖 key % 769 相同的两个 key（0 和 769）
        MyHashMap706 collide = new MyHashMap706();
        collide.put(0, 100);
        collide.put(769, 200);
        collide.put(1538, 300);
        System.out.println("\n0/769/1538 同桶：get(0)=" + collide.get(0)
                + " get(769)=" + collide.get(769)
                + " get(1538)=" + collide.get(1538)
                + "  最长链=" + collide.maxChain() + "（期望 3）");

        // 删中间节点：删 769，剩下 0 和 1538 仍可访问
        collide.remove(769);
        System.out.println("删中间后：get(769)=" + collide.get(769)
                + " get(0)=" + collide.get(0)
                + " get(1538)=" + collide.get(1538));

        // 规模测试：10 万次 put + get
        MyHashMap706 big = new MyHashMap706();
        long t0 = System.nanoTime();
        for (int i = 0; i < 100_000; i++) {
            big.put(i, i * 3);
        }
        long t1 = System.nanoTime();
        boolean ok = true;
        for (int i = 0; i < 100_000; i++) {
            if (big.get(i) != i * 3) {
                ok = false;
            }
        }
        long t2 = System.nanoTime();
        System.out.printf("%n10 万 put = %.0f ms，10 万 get = %.0f ms，全部正确 = %b，最长链 = %d%n",
                (t1 - t0) / 1e6, (t2 - t1) / 1e6, ok, big.maxChain());
    }
}
