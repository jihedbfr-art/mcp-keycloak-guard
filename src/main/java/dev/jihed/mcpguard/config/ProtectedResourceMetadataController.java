package dev.jihed.mcpguard.config;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Protected resource metadata (RFC 9728): tells an MCP client which authorization server issues the
 * tokens this server accepts. Public on purpose; it carries no secret. The resource identifier comes
 * from configuration, never from the request, so a forged Host header cannot change it.
 */
@RestController
public class ProtectedResourceMetadataController {

  static final String PATH = "/.well-known/oauth-protected-resource";

  private final String resource;
  private final String issuer;

  ProtectedResourceMetadataController(
      @Value("${mcp-guard.public-url:http://localhost:${server.port:8081}}") String resource,
      @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer) {
    this.resource = resource;
    this.issuer = issuer;
  }

  @GetMapping(PATH)
  Map<String, Object> metadata() {
    return Map.of(
        "resource", resource,
        "authorization_servers", List.of(issuer),
        "bearer_methods_supported", List.of("header"));
  }
}
