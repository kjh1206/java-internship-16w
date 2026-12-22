import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** 并发压测 /life：300 线程 × 4 次，看计数是否丢。 */
public class LoadTest {
    static final String URL = "http://localhost:8080/hello/life";

    public static void main(String[] args) throws Exception {
        int threads = 300, times = 4;
        HttpClient client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger done = new AtomicInteger();

        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    for (int j = 0; j < times; j++) {
                        client.send(HttpRequest.newBuilder(URI.create(URL)).build(),
                                HttpResponse.BodyHandlers.discarding());
                        done.incrementAndGet();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }

        String before = fetch(client);
        start.countDown();
        pool.shutdown();
        pool.awaitTermination(2, TimeUnit.MINUTES);
        String after = fetch(client);

        System.out.println("请求前：" + before);
        System.out.println("请求后：" + after);
        System.out.println("发出 " + done.get() + " 个并发请求");
    }

    static String fetch(HttpClient c) throws Exception {
        return c.send(HttpRequest.newBuilder(URI.create(URL)).build(),
                HttpResponse.BodyHandlers.ofString()).body();
    }
}
