import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.Random;

/**
 * 练 4：直接调用 vs 反射调用，同一个方法 100 万次
 *
 * 对比四档：
 *   ① 直接调用           target.add(x)
 *   ② 反射（Method 缓存）method.invoke(target, x)
 *   ③ 反射（每次查找）   class.getDeclaredMethod(...).invoke(...)   ← 最慢
 *   ④ MethodHandle       mh.invokeExact(target, x)                  ← 现代化反射
 *
 * 写基准测试的三个坑（本文件都踩过并修好了）：
 *   坑1 死代码消除：结果没人用 → JIT 把整个循环删掉，测出 0 ns
 *   坑2 常量折叠：输入是 1..N 的等差数列 → JIT 直接算公式，同样近似 0 ns
 *   坑3 跨调用 CSE：同一个方法连着测几次、参数完全一样 → JIT 复用上次结果
 * 对策：输入用随机数组 + 每轮改变实例字段 bias（让每次调用都"不一样"）+ 结果写进 volatile
 */
public class ReflectBench {

    static class Calc {
        int bias;                       // 每轮改一次，阻止跨调用复用
        int add(int x) { return x + bias; }
    }

    static final int N = 1_000_000;
    static final int[] DATA = new int[N];
    static volatile int SINK;           // 消费结果，防止被优化掉

    static {
        Random r = new Random(42);
        for (int i = 0; i < N; i++) DATA[i] = r.nextInt(1000);
    }

    public static void main(String[] args) throws Throwable {
        Calc target = new Calc();
        Method m = Calc.class.getDeclaredMethod("add", int.class);
        m.setAccessible(true);
        MethodHandle mh = MethodHandles.lookup()
                .findVirtual(Calc.class, "add", MethodType.methodType(int.class, int.class));

        long best1 = Long.MAX_VALUE, best2 = Long.MAX_VALUE, best3 = Long.MAX_VALUE, best4 = Long.MAX_VALUE;

        for (int round = 1; round <= 5; round++) {
            target.bias = round;        // 每轮不同，避免 CSE
            best1 = Math.min(best1, direct(target));
            best2 = Math.min(best2, reflect(m, target));
            best3 = Math.min(best3, reflectLookup(target));
            best4 = Math.min(best4, handle(mh, target));
        }

        System.out.printf("① 直接调用          : %7.2f ms%n", best1 / 1e6);
        System.out.printf("② 反射(缓存 Method) : %7.2f ms   慢 %.1f 倍%n", best2 / 1e6, (double) best2 / best1);
        System.out.printf("③ 反射(每次查找)    : %7.2f ms   慢 %.1f 倍%n", best3 / 1e6, (double) best3 / best1);
        System.out.printf("④ MethodHandle      : %7.2f ms   慢 %.1f 倍%n", best4 / 1e6, (double) best4 / best1);
        System.out.println("（5 轮取最小值；sink=" + SINK + "，已消费结果防优化）");
    }

    static long direct(Calc t) {
        long start = System.nanoTime();
        int sum = 0;
        for (int i = 0; i < N; i++) sum += t.add(DATA[i]);
        long cost = System.nanoTime() - start;
        SINK = sum;
        return cost;
    }

    static long reflect(Method m, Calc t) throws Exception {
        long start = System.nanoTime();
        int sum = 0;
        for (int i = 0; i < N; i++) sum += (int) m.invoke(t, DATA[i]);
        long cost = System.nanoTime() - start;
        SINK = sum;
        return cost;
    }

    static long reflectLookup(Calc t) throws Exception {
        long start = System.nanoTime();
        int sum = 0;
        for (int i = 0; i < N; i++) {
            Method each = Calc.class.getDeclaredMethod("add", int.class);
            each.setAccessible(true);
            sum += (int) each.invoke(t, DATA[i]);
        }
        long cost = System.nanoTime() - start;
        SINK = sum;
        return cost;
    }

    static long handle(MethodHandle mh, Calc t) throws Throwable {
        long start = System.nanoTime();
        int sum = 0;
        for (int i = 0; i < N; i++) sum += (int) mh.invokeExact(t, DATA[i]);
        long cost = System.nanoTime() - start;
        SINK = sum;
        return cost;
    }
}
