import java.util.Arrays;
import java.util.List;

/**
 * 练 3：List<? extends Number> 求和
 *
 * 三个考点：
 *  1. 为什么用 ? extends Number 而不是 List<Number>（泛型不协变：List<Integer> 不能传给 List<Number>）
 *  2. ? extends Number 是"只读"视角：可以 get 出来当 Number 用，但不能 add（编译器不知道具体是哪个子类）
 *  3. 返回 double 而不是 Number：避免调用方还要自己拆箱/转换
 */
public class SumDemo {

    public static double sum(List<? extends Number> list) {
        double total = 0;
        for (Number n : list) {      // 只能读：元素至少是 Number
            total += n.doubleValue();  // 统一转 double，避免 int/long 溢出与精度不一致
        }
        return total;
    }

    /** 顺手对比：long 场景先累加 long 再加，避免大整数丢失精度（double 只有 53 位有效位） */
    public static long sumLong(List<? extends Number> list) {
        long total = 0;
        for (Number n : list) {
            total += n.longValue();
        }
        return total;
    }

    public static void main(String[] args) {
        List<Integer> ints = Arrays.asList(1, 2, 3, 4);
        List<Double> doubles = Arrays.asList(1.5, 2.5, 3.0);
        List<Long> longs = Arrays.asList(1_000_000_000L, 2_000_000_000L, 3_000_000_000L);

        System.out.println("List<Integer> 求和 = " + sum(ints));     // 10.0
        System.out.println("List<Double>  求和 = " + sum(doubles));  // 7.0
        System.out.println("List<Long>    求和 = " + sum(longs));    // 6.0E9

        System.out.println("long 版（无精度问题）= " + sumLong(longs));        // 6000000000
        System.out.println("double 版在大数上的精度 = " + (long) sum(longs));  // 6000000000 这里刚好没丢

        // 但不能往里写 —— 这正是不用 List<Number> 也安全的原因
        // list.add(1);                    // 编译错误：列表元素类型未知，可能是 Double
        List<? extends Number> readOnly = ints;
        Number first = readOnly.get(0);
        System.out.println("get(0) = " + first + "，类型 " + first.getClass().getSimpleName());

        // 反例：如果写成 sum(List<Number>)，下面三行全部编译不过
        // sum(ints);  // 需要 List<Number>，提供的是 List<Integer>
    }
}
