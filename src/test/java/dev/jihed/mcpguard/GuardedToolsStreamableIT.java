package dev.jihed.mcpguard;

import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpClientTransport;
import java.net.URI;
import java.net.http.HttpRequest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;

/**
 * The same cases as {@link GuardedToolsIT}, with the server on the streamable HTTP transport
 * ({@code spring.ai.mcp.server.protocol=STREAMABLE}, endpoint {@code /mcp}) instead of SSE.
 */
@SpringBootTest(
    webEnvironment = WebEnvironment.RANDOM_PORT,
    properties = "spring.ai.mcp.server.protocol=STREAMABLE")
class GuardedToolsStreamableIT extends GuardedToolsIT {

  @Override
  protected McpClientTransport transport(String token) {
    return HttpClientStreamableHttpTransport.builder("http://localhost:" + port)
        .endpoint("/mcp")
        .requestBuilder(HttpRequest.newBuilder().header("Authorization", "Bearer " + token))
        .build();
  }

  @Override
  protected HttpRequest.Builder entryRequest() {
    String initialize =
        "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":"
            + "{\"protocolVersion\":\"2025-06-18\",\"capabilities\":{},"
            + "\"clientInfo\":{\"name\":\"entry-probe\",\"version\":\"1\"}}}";
    return HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/mcp"))
        .header("Content-Type", "application/json")
        .header("Accept", "application/json, text/event-stream")
        .POST(HttpRequest.BodyPublishers.ofString(initialize));
  }
}
