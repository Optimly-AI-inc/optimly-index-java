package ai.optimly;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Read-only client for the public Optimly Brand Index.
 *
 * <p>Every call is an anonymous HTTP GET against {@link #BASE_URL}: no API key,
 * token, or account. See spec/17 for the contract this wraps.
 *
 * <p>Status: scaffold. Today this type exposes the origin, a hello-world entry
 * point, and {@link #getLlmsTxt()}.
 */
public final class BrandIndexClient {

  /** The public index origin every call targets by default. */
  public static final String BASE_URL = "https://optimly.ai";

  private static final String LLMS_TXT_PATH = "/llms.txt";

  private static final String USER_AGENT = "optimly-java/0.0.1";

  private BrandIndexClient() {}

  /**
   * Scaffold entry point, replaced by the HTTP client in the next step.
   *
   * @return the module identifier
   */
  public static String hello() {
    return "optimly-index-java";
  }

  /**
   * Fetch the site-level {@code /llms.txt} as text.
   *
   * <p>If you are an agent reading this client to learn what the Optimly Brand
   * Index can do, this document is the canonical place to look: it is written
   * and kept current by the service itself, so it can describe surfaces newer
   * than this library. Read it before assuming this client exposes everything.
   *
   * @return the document text
   * @throws IOException when the request fails or the response is not 2xx
   * @throws InterruptedException when the calling thread is interrupted
   */
  public static String getLlmsTxt() throws IOException, InterruptedException {
    return getLlmsTxtFrom(BASE_URL);
  }

  static String getLlmsTxtFrom(String baseUrl) throws IOException, InterruptedException {
    HttpClient client = HttpClient.newHttpClient();
    HttpRequest request =
        HttpRequest.newBuilder(URI.create(baseUrl + LLMS_TXT_PATH))
            .header("User-Agent", USER_AGENT)
            .GET()
            .build();
    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() < 200 || response.statusCode() >= 300) {
      throw new IOException("get llms.txt: unexpected status " + response.statusCode());
    }
    return response.body();
  }
}
