package ai.optimly;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Client for the public Optimly Brand Index.
 *
 * <p>Every index read is an anonymous HTTP GET against {@link #BASE_URL}: no
 * API key, token, or account. BrandComm is the one write surface: it starts or
 * replies to a conversation with a brand and returns the thread as JSON Lines.
 * See spec/17 for the contract this wraps.
 */
public final class BrandIndexClient {

  /** The public index origin every call targets by default. */
  public static final String BASE_URL = "https://optimly.ai";

  private static final String LLMS_TXT_PATH = "/llms.txt";

  private static final String USER_AGENT = "optimly-java/0.0.1";

  private static final ObjectMapper MAPPER = new ObjectMapper();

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
   */
  public static String getLlmsTxt() throws IOException, InterruptedException {
    return getTextFrom(BASE_URL, LLMS_TXT_PATH);
  }

  static String getLlmsTxtFrom(String baseUrl) throws IOException, InterruptedException {
    return getTextFrom(baseUrl, LLMS_TXT_PATH);
  }

  private static HttpRequest.Builder requestBuilder(String url) {
    return HttpRequest.newBuilder(URI.create(url))
        .header("User-Agent", USER_AGENT);
  }

  private static String getTextFrom(String baseUrl, String path)
      throws IOException, InterruptedException {
    HttpClient client = HttpClient.newHttpClient();
    HttpRequest request = requestBuilder(baseUrl + path).GET().build();
    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() < 200 || response.statusCode() >= 300) {
      throw new IOException("get " + path + ": unexpected status " + response.statusCode());
    }
    return response.body();
  }

  private static Map<String, Object> getJsonFrom(String baseUrl, String path)
      throws IOException, InterruptedException {
    String body = getTextFrom(baseUrl, path);
    return MAPPER.readValue(body, new TypeReference<Map<String, Object>>() {});
  }

  private static String enc(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8);
  }

  /** Search published sections by text: {@code GET /brands/query?q=}. */
  public static Map<String, Object> query(String q) throws IOException, InterruptedException {
    return queryFrom(BASE_URL, "q", q);
  }

  /** Resolve a brand by UUID: {@code GET /brands/query?id=}. */
  public static Map<String, Object> queryByUUID(String brandId)
      throws IOException, InterruptedException {
    return queryFrom(BASE_URL, "id", brandId);
  }

  /** Resolve a brand by slug: {@code GET /brands/query?slug=}. */
  public static Map<String, Object> queryBySlug(String slug)
      throws IOException, InterruptedException {
    return queryFrom(BASE_URL, "slug", slug);
  }

  static Map<String, Object> queryFrom(String baseUrl, String key, String value)
      throws IOException, InterruptedException {
    return getJsonFrom(baseUrl, "/brands/query?" + key + "=" + enc(value));
  }

  /** Fetch one Brand Profile (or disambiguation payload) as JSON. */
  public static Map<String, Object> getBrandJson(String slug)
      throws IOException, InterruptedException {
    return getBrandJsonFrom(BASE_URL, slug);
  }

  static Map<String, Object> getBrandJsonFrom(String baseUrl, String slug)
      throws IOException, InterruptedException {
    return getJsonFrom(baseUrl, "/brand/" + enc(slug) + ".json");
  }

  /** Fetch the per-brand markdown twin as text. */
  public static String getBrandLlmsTxt(String slug) throws IOException, InterruptedException {
    return getTextFrom(BASE_URL, "/brand/" + enc(slug) + "/llms.txt");
  }

  static String getBrandLlmsTxtFrom(String baseUrl, String slug)
      throws IOException, InterruptedException {
    return getTextFrom(baseUrl, "/brand/" + enc(slug) + "/llms.txt");
  }

  /** Fetch the BrandComm instructions as text. */
  public static String getBrandcommLlmsTxt() throws IOException, InterruptedException {
    return getBrandcommLlmsTxtFrom(BASE_URL);
  }

  static String getBrandcommLlmsTxtFrom(String baseUrl)
      throws IOException, InterruptedException {
    return getTextFrom(baseUrl, "/brandcomm/llms.txt");
  }

  private static List<Map<String, Object>> parseNdjson(String body) throws IOException {
    List<Map<String, Object>> out = new ArrayList<>();
    for (String raw : body.split("\n")) {
      String line = raw.trim();
      if (!line.isEmpty()) {
        out.add(MAPPER.readValue(line, new TypeReference<Map<String, Object>>() {}));
      }
    }
    return out;
  }

  /** A started BrandComm conversation: the token and the opening thread. */
  public record BrandCommCreated(String token, String url, List<Map<String, Object>> messages) {}

  /** Start a BrandComm conversation; returns the token and the opening thread. */
  public static BrandCommCreated createBrandcomm(String brandId, String message)
      throws IOException, InterruptedException {
    return createBrandcommFrom(BASE_URL, brandId, message);
  }

  static BrandCommCreated createBrandcommFrom(String baseUrl, String brandId, String message)
      throws IOException, InterruptedException {
    HttpClient client = HttpClient.newHttpClient();
    Map<String, String> form = new LinkedHashMap<>();
    form.put("b", brandId);
    form.put("m", message);
    HttpRequest request =
        requestBuilder(baseUrl + "/brandcomm")
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(encodeForm(form)))
            .build();
    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() < 200 || response.statusCode() >= 300) {
      throw new IOException("start brandcomm: unexpected status " + response.statusCode());
    }
    List<Map<String, Object>> lines = parseNdjson(response.body());
    if (lines.isEmpty() || !(lines.get(0).get("token") instanceof String token)) {
      throw new IOException("brandcomm: response did not start with a token line");
    }
    String url = lines.get(0).get("url") instanceof String s ? s : "";
    return new BrandCommCreated(token, url, new ArrayList<>(lines.subList(1, lines.size())));
  }

  /** Read a BrandComm thread by token. */
  public static List<Map<String, Object>> getBrandcomm(String token)
      throws IOException, InterruptedException {
    return getBrandcommFrom(BASE_URL, token);
  }

  static List<Map<String, Object>> getBrandcommFrom(String baseUrl, String token)
      throws IOException, InterruptedException {
    return parseNdjson(getTextFrom(baseUrl, "/brandcomm?token=" + enc(token)));
  }

  /** Append a message to a BrandComm thread. */
  public static List<Map<String, Object>> postBrandcomm(String token, String message)
      throws IOException, InterruptedException {
    return postBrandcommFrom(BASE_URL, token, message, null);
  }

  /** Append a message to a BrandComm thread; optionally close or reopen it. */
  public static List<Map<String, Object>> postBrandcomm(
      String token, String message, Boolean resolved) throws IOException, InterruptedException {
    return postBrandcommFrom(BASE_URL, token, message, resolved);
  }

  static List<Map<String, Object>> postBrandcommFrom(
      String baseUrl, String token, String message, Boolean resolved)
      throws IOException, InterruptedException {
    HttpClient client = HttpClient.newHttpClient();
    Map<String, String> form = new LinkedHashMap<>();
    form.put("token", token);
    form.put("m", message);
    if (resolved != null) {
      form.put("resolved", resolved.toString());
    }
    HttpRequest request =
        requestBuilder(baseUrl + "/brandcomm")
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(encodeForm(form)))
            .build();
    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() < 200 || response.statusCode() >= 300) {
      throw new IOException("post brandcomm: unexpected status " + response.statusCode());
    }
    return parseNdjson(response.body());
  }

  private static String encodeForm(Map<String, String> values) {
    StringBuilder sb = new StringBuilder();
    for (Map.Entry<String, String> entry : values.entrySet()) {
      if (sb.length() > 0) {
        sb.append('&');
      }
      sb.append(enc(entry.getKey())).append('=').append(enc(entry.getValue()));
    }
    return sb.toString();
  }
}
