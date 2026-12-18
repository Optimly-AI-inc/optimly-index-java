package ai.optimly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BrandIndexClientTest {

  private HttpServer server;
  private String baseUrl;
  private int status;
  private String body;
  private String seenUserAgent;

  @BeforeEach
  void startServer() throws IOException {
    status = 200;
    body = "# Optimly llms.txt\n";
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/llms.txt",
        exchange -> {
          seenUserAgent = exchange.getRequestHeaders().getFirst("User-Agent");
          byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
          exchange.sendResponseHeaders(status, bytes.length);
          try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
          }
        });
    server.start();
    baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
  }

  @AfterEach
  void stopServer() {
    server.stop(0);
  }

  @Test
  void helloIdentifiesTheModule() {
    assertEquals("optimly-index-java", BrandIndexClient.hello());
  }

  @Test
  void baseUrlIsHttps() {
    assertEquals("https://optimly.ai", BrandIndexClient.BASE_URL);
  }

  @Test
  void getLlmsTxtFetchesTheSiteDocument() throws Exception {
    String text = BrandIndexClient.getLlmsTxtFrom(baseUrl);
    assertEquals("# Optimly llms.txt\n", text);
    assertTrue(seenUserAgent != null && seenUserAgent.startsWith("optimly-java/"));
  }

  @Test
  void getLlmsTxtThrowsOnNon200() {
    status = 503;
    IOException error = assertThrows(IOException.class, () -> BrandIndexClient.getLlmsTxtFrom(baseUrl));
    assertTrue(error.getMessage().contains("503"));
  }
}
