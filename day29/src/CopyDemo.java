import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 练 4：PECS —— copy(List<? super T> dest, List<? extends T> src)
 *
 * Producer Extends, Consumer Super（生产者用 extends，消费者用 super）
 *  src 是"生产者"：我们只从它读 → ? extends T
 *  dest 是"消费者"：我们只往它写 → ? super T
 *
 * 关键验证：dest 用 List<Number>、src 用 List<Integer> 能通过编译。
 * 换成不用通配符的写法 copy(List<T> dest, List<T> src) 就通不过（List<Integer> 不是 List<Number>）。
 */
public class CopyDemo {

    public static <T> void copy(List<? super T> dest, List<? extends T> src) {
        for (int i = 0; i < src.size(); i++) {
            dest.add(src.get(i));        // 读 src 得到 T（或 T 的子类），写 dest 接受 T（或父类）
        }
    }

    /**
     * 反例：把 src 里的元素"反向"写回去是不行的 —— dest 只能 add，不能 get 出具体类型。
     * 这也是 PECS 的边界：dest 是生产者的话就该换签名。
     */
    public static void main(String[] args) {
        // 场景 1：dest = List<Number>，src = List<Integer>（题目要求的验证）
        List<Number> destNum = new ArrayList<>();
        List<Integer> srcInt = Arrays.asList(1, 2, 3);
        copy(destNum, srcInt);
        System.out.println("List<Number> <- List<Integer> : " + destNum + "（" + destNum.get(0).getClass().getSimpleName() + "）");

        // 场景 2：dest = List<Object>，src = List<String>
        List<Object> destObj = new ArrayList<>();
        copy(destObj, List.of("a", "b"));
        System.out.println("List<Object> <- List<String> : " + destObj);

        // 场景 3：dest 和 src 同类型（最普通的用法）
        List<Integer> d = new ArrayList<>();
        copy(d, List.of(7, 8, 9));
        System.out.println("List<Integer> <- List<Integer> : " + d);

        // 场景 4：追加到已有元素后面（dest 不清空）
        List<Number> tail = new ArrayList<>(List.of(100));
        copy(tail, List.of(1.5, 2.5));
        System.out.println("追加到已有列表 : " + tail);

        // ---- 以下两行编译错误，去掉注释即可看到提示 ----
        // copy(new ArrayList<Integer>(), List.of(1.5));   // T=Integer? src 是 Double，不匹配
        // copy(new ArrayList<String>(), List.of(1));      // T=String，src 是 Integer
    }
}
