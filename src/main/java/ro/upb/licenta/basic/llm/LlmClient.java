package ro.upb.licenta.basic.llm;

import ro.upb.licenta.basic.model.LlmParseResponse;
import ro.upb.licenta.basic.util.Utils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * Client abstraction bridging the Java coordinator agent with the Python LLM sidecar (<code>/parse</code>) that
 * translates natural-language music queries into structured {@link ro.upb.licenta.basic.model.TrackFilter} objects.
 */
@FunctionalInterface
public interface LlmClient {
    /**
     * Sends a natural-language user query to the language model and returns the parsed filter together with trace
     * metadata.
     *
     * @param userPrompt
     *            - natural-language query provided by the user.
     * @return an {@link LlmParseResponse} containing the parsed filter and execution telemetry.
     */
    LlmParseResponse parseQuery(String userPrompt);

    /**
     * Creates a default HTTP/JSON {@link LlmClient} targeting the Python sidecar at <code>baseUrl</code>, using a 5s
     * connection timeout and a 180s request timeout.
     *
     * @param baseUrl
     *            - base HTTP URL of the Python LLM sidecar (e.g., <code>http://127.0.0.1:8001</code>).
     * @return an {@link LlmClient} issuing <code>POST /parse</code> requests.
     * @throws IllegalStateException
     *             at call time if the sidecar returns a non-200 status or the HTTP call fails or is interrupted.
     */
    static LlmClient http(String baseUrl) {
        String cleanUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        return userPrompt -> {
            try {
                String body = Utils.toJson(Map.of("prompt", userPrompt));
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(cleanUrl + "/parse"))
                        .timeout(Duration.ofSeconds(180))
                        .header("Content-Type", "application/json; charset=utf-8")
                        .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                        .build();
                HttpResponse<String> response = httpClient.send(
                        request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (response.statusCode() != 200) {
                    throw new IllegalStateException("LLM sidecar HTTP " + response.statusCode() + ": " + response.body());
                }
                return Utils.fromJson(response.body(), LlmParseResponse.class);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted calling LLM sidecar", exception);
            } catch (Exception exception) {
                throw new IllegalStateException("Failed calling Python LLM sidecar at " + cleanUrl, exception);
            }
        };
    }
}
