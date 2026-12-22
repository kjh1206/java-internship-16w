import java.math.BigDecimal;

public class FloatTrap {
    public static void main(String[] args) {
        double d = 0.1 + 0.2;
        System.out.println("d == 0.3          : " + (d == 0.3));
        System.out.println("d                 : " + d);
        System.out.println("0.1 + 0.2         : " + (0.1 + 0.2));
        System.out.println("0.3               : " + 0.3);

        System.out.println("---- 分别看 0.1 / 0.2 / 0.3 里实际存了什么 ----");
        System.out.println("new BigDecimal(0.1) = " + new BigDecimal(0.1));
        System.out.println("new BigDecimal(0.2) = " + new BigDecimal(0.2));
        System.out.println("new BigDecimal(0.3) = " + new BigDecimal(0.3));
        System.out.println("new BigDecimal(\"0.1\") = " + new BigDecimal("0.1"));

        System.out.println("---- 正确比较方式 1：差值阈值 ----");
        boolean eps = Math.abs(d - 0.3) < 1e-9;
        System.out.println("Math.abs(d - 0.3) < 1e-9 : " + eps);
        System.out.println("|d - 0.3| 实际差值        : " + (d - 0.3));

        System.out.println("---- 正确比较方式 2：BigDecimal ----");
        BigDecimal sum = new BigDecimal("0.1").add(new BigDecimal("0.2"));
        System.out.println("0.1 + 0.2 (BigDecimal)   : " + sum);
        System.out.println("equals 0.3               : " + sum.equals(new BigDecimal("0.3")));
        System.out.println("compareTo 0.3            : " + sum.compareTo(new BigDecimal("0.3")));

        System.out.println("---- float 更惨 ----");
        System.out.println("0.1f + 0.2f       : " + (0.1f + 0.2f));
        System.out.println("(0.1f + 0.2f)==0.3f: " + ((0.1f + 0.2f) == 0.3f));

        System.out.println("---- 整数运算不受影响 ----");
        System.out.println("1 + 2 == 3        : " + (1 + 2 == 3));
        System.out.println("0.5 + 0.25 == 0.75: " + (0.5 + 0.25 == 0.75));
    }
}
