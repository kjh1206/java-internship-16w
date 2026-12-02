import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * 练 4：FileInputStream.read() 逐字节 vs BufferedInputStream 读 10MB
 *
 * 为什么差这么多：
 *    FileInputStream.read() 每调一次就是一次 **系统调用**（syscall），10MB = 1000 万次 syscall
 *    BufferedInputStream 一次读 8KB 放进内存缓冲区，之后 8KB-1 次读都命中缓冲区
 *      → syscall 次数从 1000 万降到 ~1280 次
 *
 * 结论先行：差距通常在 **50~200 倍**，取决于磁盘/缓存与 JVM 实现。
 * 还有一个隐藏结论：即使用了 BufferedInputStream，逐字节 read() 仍然比 read(byte[]) 慢，
 * 因为每次 read() 都是一次方法调用 + 缓冲区指针维护。
 */
public class IoBench {

    static final int SIZE = 10 * 1024 * 1024;      // 10 MB

    public static void main(String[] args) throws IOException {
        Path file = Path.of("big10mb.bin");
        ensureFile(file);

        System.out.println("文件大小 = " + Files.size(file) + " 字节（10MB）");
        System.out.println("缓冲区默认大小 = 8192 字节 → 预计 syscall 约 " + (SIZE / 8192) + " 次");

        long t1 = Long.MAX_VALUE, t2 = Long.MAX_VALUE, t3 = Long.MAX_VALUE;
        for (int round = 0; round < 3; round++) {
            t1 = Math.min(t1, bareRead(file));
            t2 = Math.min(t2, bufferedRead(file));
            t3 = Math.min(t3, bulkRead(file));
        }

        System.out.printf("① FileInputStream 逐字节     : %8.2f ms%n", t1 / 1e6);
        System.out.printf("② BufferedInputStream 逐字节 : %8.2f ms   快 %.1f 倍%n", t2 / 1e6, (double) t1 / t2);
        System.out.printf("③ BufferedInputStream 批量   : %8.2f ms   比①快 %.1f 倍%n", t3 / 1e6, (double) t1 / t3);
        System.out.println("\n注：②仍比③慢，因为 1000 万次 read() 方法调用本身有开销（虽然不再 syscall）。");
    }

    /** ① 裸 FileInputStream，一次读 1 字节 */
    static long bareRead(Path file) throws IOException {
        long start = System.nanoTime();
        long sum = 0;
        try (InputStream in = new FileInputStream(file.toFile())) {
            int b;
            while ((b = in.read()) != -1) sum += b;
        }
        long cost = System.nanoTime() - start;
        if (sum == -1) System.out.println();      // 防优化
        return cost;
    }

    /** ② 套一层 BufferedInputStream，仍一次读 1 字节 */
    static long bufferedRead(Path file) throws IOException {
        long start = System.nanoTime();
        long sum = 0;
        try (InputStream in = new BufferedInputStream(new FileInputStream(file.toFile()))) {
            int b;
            while ((b = in.read()) != -1) sum += b;
        }
        long cost = System.nanoTime() - start;
        if (sum == -1) System.out.println();
        return cost;
    }

    /** ③ 批量读（真正生产写法）*/
    static long bulkRead(Path file) throws IOException {
        long start = System.nanoTime();
        long sum = 0;
        byte[] buf = new byte[8192];
        try (InputStream in = new BufferedInputStream(new FileInputStream(file.toFile()))) {
            int n;
            while ((n = in.read(buf)) != -1) {
                for (int i = 0; i < n; i++) sum += buf[i];
            }
        }
        long cost = System.nanoTime() - start;
        if (sum == -1) System.out.println();
        return cost;
    }

    /** 生成 10MB 随机文件（存在则跳过） */
    static void ensureFile(Path file) throws IOException {
        if (Files.exists(file) && Files.size(file) == SIZE) return;
        byte[] buf = new byte[SIZE];
        new Random(42).nextBytes(buf);
        Files.write(file, buf);
        System.out.println("[已生成] " + file.toAbsolutePath());
    }
}
