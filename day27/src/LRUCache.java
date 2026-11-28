import java.util.HashMap;
import java.util.Map;

/**
 * LC 146 LRU 缓存（手写双向链表版，不用 LinkedHashMap）。
 *
 * <p>结构：HashMap&lt;Integer, Node&gt; + 双向链表（head/tail 两个哨兵）
 * <ul>
 *   <li>head.next 是"最久未使用"——淘汰时删它</li>
 *   <li>tail 的前驱是"最近使用"——每次 get/put 把节点挪到 tail 前面</li>
 * </ul>
 *
 * <p>get 和 put 都是 O(1)：哈希定位 O(1)，链表摘挂 O(1)。
 */
public class LRUCache {

    /** 双向链表节点。 */
    static class Node {
        int key;          // 淘汰时要靠 key 从 map 里删，所以必须存 key
        int value;
        Node prev;
        Node next;

        Node(int key, int value) {
            this.key = key;
            this.value = value;
        }
    }

    private final int capacity;
    private final Map<Integer, Node> map = new HashMap<>();
    private final Node head = new Node(-1, -1);   // 哨兵：head.next = 最久未使用
    private final Node tail = new Node(-1, -1);   // 哨兵：tail.prev = 最近使用

    public LRUCache(int capacity) {
        this.capacity = capacity;
        head.next = tail;
        tail.prev = head;
    }

    public int get(int key) {
        Node node = map.get(key);
        if (node == null) {
            return -1;
        }
        moveToTail(node);      // 访问后变成"最近使用"
        return node.value;
    }

    public void put(int key, int value) {
        Node node = map.get(key);
        if (node != null) {            // 已存在：改值 + 挪到尾部
            node.value = value;
            moveToTail(node);
            return;
        }
        if (map.size() == capacity) {  // 超容量：淘汰 head.next
            Node eldest = head.next;
            removeNode(eldest);
            map.remove(eldest.key);    // 关键：map 里也要删，否则内存泄漏
        }
        Node fresh = new Node(key, value);
        map.put(key, fresh);
        addToTail(fresh);
    }

    /** 从链表中摘下一个节点。 */
    private void removeNode(Node node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    /** 把节点挂到 tail 前面（即"最近使用"位置）。 */
    private void addToTail(Node node) {
        node.prev = tail.prev;
        node.next = tail;
        tail.prev.next = node;
        tail.prev = node;
    }

    /** 摘下来再挂到尾部。 */
    private void moveToTail(Node node) {
        removeNode(node);
        addToTail(node);
    }

    /** 调试用：从头到尾打印链表（最久未使用 -> 最近使用）。 */
    String order() {
        StringBuilder sb = new StringBuilder("[");
        for (Node p = head.next; p != tail; p = p.next) {
            sb.append(p.key).append("=").append(p.value);
            if (p.next != tail) {
                sb.append(", ");
            }
        }
        return sb.append("]").toString();
    }

    // ---------------- 测试 ----------------

    public static void main(String[] args) {
        // 题目示例：capacity = 2
        LRUCache c = new LRUCache(2);
        c.put(1, 1);
        c.put(2, 2);
        System.out.println("put(1,1) put(2,2) -> " + c.order());
        System.out.println("get(1) = " + c.get(1) + "  (期望 1)   -> " + c.order());
        c.put(3, 3);
        System.out.println("put(3,3) -> " + c.order() + "  (淘汰 2)");
        System.out.println("get(2) = " + c.get(2) + "  (期望 -1)");
        c.put(4, 4);
        System.out.println("put(4,4) -> " + c.order() + "  (淘汰 1)");
        System.out.println("get(1) = " + c.get(1) + "  (期望 -1)");
        System.out.println("get(3) = " + c.get(3) + "  (期望 3)");
        System.out.println("get(4) = " + c.get(4) + "  (期望 4)");

        // 边界 1：容量 1
        LRUCache one = new LRUCache(1);
        one.put(1, 1);
        one.put(2, 2);
        System.out.println("\n容量 1 连续 put 两个 -> " + one.order() + "  (期望 [2=2])");

        // 边界 2：反复 put 同一个 key
        LRUCache same = new LRUCache(2);
        same.put(1, 1);
        same.put(1, 11);
        same.put(1, 111);
        System.out.println("同一 key put 三次 -> " + same.order() + "  (期望 [1=111])");

        // 边界 3：get 不存在的 key 不影响顺序
        LRUCache miss = new LRUCache(2);
        miss.put(1, 1);
        miss.put(2, 2);
        miss.get(99);
        System.out.println("get(99) 之后 -> " + miss.order() + "  (期望 [1=1, 2=2])");
    }
}
