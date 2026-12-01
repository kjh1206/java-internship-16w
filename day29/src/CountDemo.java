import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 练 2：统计 target 在 list 中出现的次数
 *
 * 两个版本对比：
 *  count(List<T>, T)            —— 最直白，但要求"列表元素类型"和"目标类型"完全一致
 *  count(List<? extends T>, T)  —— 列表元素可以是 T 的子类型，更宽松（也符合 List.equals 的语义）
 *
 * 为什么第二个版本能接受更多调用：
 *   List<Integer> 传给 List<? extends Number> 合法（Integer extends Number）
 *   但 List<Integer> 传给 List<Number> 非法（泛型不协变）
 */
public class CountDemo {

    /** 版本一：元素类型必须与 target 类型一致 */
    public static <T> int count(List<T> list, T target) {
        int c = 0;
        for (T e : list) {
            if (target == null ? e == null : target.equals(e)) {
                c++;
            }
        }
        return c;
    }

    /**
     * 版本二：元素类型可以是 T 的子类型。
     * 例：countWild(listOfIntegers, (Number) 3) 合法；
     *     但 count(listOfIntegers, (Number) 3) 通不过编译（List<Integer> 不是 List<Number>）。
     */
    public static <T> int countWild(List<? extends T> list, T target) {
        int c = 0;
        for (T e : list) {                  // 注意：? extends T 读出来可以当 T 用（生产/读取）
            if (target == null ? e == null : target.equals(e)) {
                c++;
            }
        }
        return c;
    }

    public static void main(String[] args) {
        List<Integer> ints = Arrays.asList(1, 2, 3, 2, 4, 2);
        System.out.println("count(ints, 2)        = " + count(ints, 2));          // 3
        System.out.println("count(ints, 5)        = " + count(ints, 5));          // 0

        // 关键差异：target 声明成 Number，而列表是 List<Integer>
        Number target = 2;
        System.out.println("countWild(ints, 2)    = " + countWild(ints, target)); // 3
        // count(ints, target);  // ← 编译错误：需要的类型 Number 与 Integer 不兼容

        List<String> strs = new ArrayList<>(List.of("a", "b", "a"));
        System.out.println("count(strs, \"a\")      = " + count(strs, "a"));       // 2

        // 空列表与 null 元素
        List<String> withNull = new ArrayList<>(Arrays.asList("x", null, "x"));
        System.out.println("count(withNull, null) = " + count(withNull, (String) null)); // 1
        System.out.println("count(empty, x)       = " + count(new ArrayList<String>(), "x")); // 0
    }
}
