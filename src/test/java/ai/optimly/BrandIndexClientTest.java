package ai.optimly;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BrandIndexClientTest {

  private HttpServer server;
  private String baseUrl;
  private int status;
  private String body;
  private String seenMethod;
  private String seenQuery;
  private String seenBody;
  private String seenUserAgent;

  @BeforeEach
  void startServer() throws IOException {
    status = 200;
    body = "# Optimly llms.txt\n";
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          seenMethod = exchange.getRequestMethod();
          seenQuery = exchange.getRequestURI().getQuery();
          seenBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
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
    assertThrows(IOException.class, () -> BrandIndexClient.getLlmsTxtFrom(baseUrl));
  }

  @Test
  void queryUsesTheQueryParameter() throws Exception {
    body = "{\"items\":[]}";
    Map<String, Object> out = BrandIndexClient.queryFrom(baseUrl, "q", "stripe");
    assertEquals(List.of(), out.get("items"));
    assertEquals("q=stripe", seenQuery);
    assertEquals("GET", seenMethod);
  }

  @Test
  void queryByUuidAndSlugUseTheRightParameter() throws Exception {
    body = "{\"items\":[]}";
    BrandIndexClient.queryFrom(baseUrl, "id", "00000000-0000-4000-8000-000000000001");
    assertEquals("id=00000000-0000-4000-8000-000000000001", seenQuery);
    BrandIndexClient.queryFrom(baseUrl, "slug", "stripe");
    assertEquals("slug=stripe", seenQuery);
  }

  @Test
  void getBrandJsonAndLlmsTxtFetchTheExpectedPaths() throws Exception {
    body = "{\"slug\":\"stripe\"}";
    Map<String, Object> data = BrandIndexClient.getBrandJsonFrom(baseUrl, "stripe");
    assertEquals("stripe", data.get("slug"));
    body = "# Stripe\n";
    assertEquals("# Stripe\n", BrandIndexClient.getBrandLlmsTxtFrom(baseUrl, "stripe"));
  }

  @Test
  void getBrandcommLlmsTxtFetchesInstructions() throws Exception {
    body = "# BrandComm\n";
    assertEquals("# BrandComm\n", BrandIndexClient.getBrandcommLlmsTxtFrom(baseUrl));
  }

  @Test
  void createBrandcommParsesTokenAndThread() throws Exception {
    status = 201;
    body =
        "{\"token\":\"bc_test\",\"url\":\"https://optimly.ai/brandcomm?token=bc_test\"}\n"
            + "{\"id\":\"m1\",\"message\":\"Hi\"}\n";
    BrandIndexClient.BrandCommCreated created =
        BrandIndexClient.createBrandcommFrom(baseUrl, "00000000-0000-4000-8000-000000000001", "Hi");
    assertEquals("bc_test", created.token());
    assertEquals(1, created.messages().size());
    assertEquals("POST", seenMethod);
    assertEquals("b=00000000-0000-4000-8000-000000000001&m=Hi", seenBody);
  }

  @Test
  void getAndPostBrandcommParseThread() throws Exception {
    body = "{\"id\":\"m1\",\"message\":\"Hi\"}\n";
    List<Map<String, Object>> messages = BrandIndexClient.getBrandcommFrom(baseUrl, "bc_test");
    assertEquals(1, messages.size());
    assertEquals("token=bc_test", seenQuery);

    body = "{\"id\":\"m2\",\"message\":\"Reply\"}\n";
    List<Map<String, Object>> appended =
        BrandIndexClient.postBrandcommFrom(baseUrl, "bc_test", "Reply", true);
    assertEquals(1, appended.size());
    assertEquals("POST", seenMethod);
    assertEquals("token=bc_test&m=Reply&resolved=true", seenBody);
    assertNotNull(appended.get(0).get("message"));
  }
}
