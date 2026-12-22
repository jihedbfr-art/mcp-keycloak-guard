package dev.jihed.mcpguard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import dasniko.testcontainers.keycloak.KeycloakContainer;
import dev.jihed.mcpguard.tools.GuardedTools;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.spec.McpClientTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * End-to-end proof that per-tool authorization actually works: a real Keycloak-issued JWT, run
 * through {@link JwtAuthenticationConverter}, gates real {@code @PreAuthorize} checks on {@link
 * GuardedTools}. No mocks — a reader token can call the read-only tool but is rejected on the
 * admin tool; an admin token can call both.
 */
@Testcontainers
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class GuardedToolsIT {

  /** SSE here; {@link GuardedToolsStreamableIT} runs the same cases over streamable HTTP. */
  protected McpClientTransport transport(String token) {
    return HttpClientSseClientTransport.builder("http://localhost:" + port)
        .requestBuilder(HttpRequest.newBuilder().header("Authorization", "Bearer " + token))
        .build();
  }

  /** The request that opens a tool session on this transport; the credential is added by the caller. */
  protected HttpRequest.Builder entryRequest() {
    return HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/sse")).GET();
  }


  private static final String KEYCLOAK_IMAGE =
      System.getProperty("keycloak.container.image", "quay.io/keycloak/keycloak:26.7.1");

  @Container
  private static final KeycloakContainer KEYCLOAK =
      new KeycloakContainer(KEYCLOAK_IMAGE)
          .withRealmImportFiles("mcp-guard-test-realm.json", "mcp-guard-other-realm.json");

  private static final String PUBLIC_URL = "https://mcp.example.test";
  private static final RestTemplate REST_TEMPLATE = new RestTemplate();
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  @DynamicPropertySource
  static void configureKeycloakProperties(DynamicPropertyRegistry registry) {
    registry.add(
        "spring.security.oauth2.resourceserver.jwt.issuer-uri",
        () -> KEYCLOAK.getAuthServerUrl() + "/realms/mcp-guard-test");
    registry.add("mcp-guard.public-url", () -> PUBLIC_URL);
  }

  @Autowired private GuardedTools tools;
  @Autowired private JwtDecoder jwtDecoder;
  @Autowired private JwtAuthenticationConverter jwtAuthenticationConverter;
  @LocalServerPort protected int port;

  @AfterEach
  void clearSecurityContext() {
    SecurityContextHolder.clearContext();
  }

  private void authenticateAs(String username, String password) throws Exception {
    String token = obtainAccessToken(username, password);
    Jwt jwt = jwtDecoder.decode(token);
    Authentication authentication = jwtAuthenticationConverter.convert(jwt);
    SecurityContextHolder.getContext().setAuthentication(authentication);
  }

  private static String obtainAccessToken(String username, String password) throws Exception {
    return obtainAccessToken("mcp-guard-test", "mcp-guard-client", username, password);
  }

  private static String obtainAccessToken(
      String realm, String clientId, String username, String password) throws Exception {
    String tokenUrl =
        KEYCLOAK.getAuthServerUrl() + "/realms/" + realm + "/protocol/openid-connect/token";

    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

    MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
    body.add("grant_type", "password");
    body.add("client_id", clientId);
    body.add("username", username);
    body.add("password", password);

    HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);
    ResponseEntity<String> response = REST_TEMPLATE.postForEntity(tokenUrl, request, String.class);

    JsonNode json = OBJECT_MAPPER.readTree(response.getBody());
    return json.get("access_token").asText();
  }

  @Test
  void readerCanCallReadOnlyToolButNotAdminTool() throws Exception {
    authenticateAs("reader", "reader-only-for-local-demo");

    assertThat(tools.getServerStatus()).contains("up at");
    assertThatThrownBy(() -> tools.restartDownstreamService("billing"))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void adminCanCallBothTools() throws Exception {
    authenticateAs("admin", "admin-only-for-local-demo");

    assertThat(tools.getServerStatus()).contains("up at");
    assertThat(tools.restartDownstreamService("billing")).contains("Restart signal sent");
  }

  @Test
  void unauthenticatedCallerIsRejected() {
    // No Authentication in the SecurityContext at all (never logged in) surfaces as
    // AuthenticationCredentialsNotFoundException, a sibling of AccessDeniedException under
    // Spring Security's AuthenticationException hierarchy -- both mean "rejected", so accept
    // either rather than pinning to the exact exception Spring Security happens to throw here.
    assertThatThrownBy(() -> tools.getServerStatus())
        .isInstanceOfAny(
            AccessDeniedException.class,
            org.springframework.security.authentication.AuthenticationCredentialsNotFoundException
                .class);
  }

  private CallToolResult callTool(String token, String toolName) {
    return callTool(token, toolName, Map.of("serviceName", "billing"));
  }

  private CallToolResult callTool(String token, String toolName, Map<String, Object> arguments) {
    try (McpSyncClient client =
        McpClient.sync(transport(token)).requestTimeout(Duration.ofSeconds(10)).build()) {
      client.initialize();
      return client.callTool(new CallToolRequest(toolName, arguments));
    }
  }

  /**
   * {@code serviceName} is bounded: advertised in the tool schema and, separately, enforced on the
   * server, because neither Spring AI 1.1.8 nor this MCP SDK is relied on to check the schema.
   */
  @Test
  void serviceNameOutsideTheBoundsIsRefusedAtRunTime() throws Exception {
    String adminToken = obtainAccessToken("admin", "admin-only-for-local-demo");
    List<Map<String, Object>> refused =
        List.of(
            Map.of(),
            Map.of("serviceName", ""),
            Map.of("serviceName", "a".repeat(64)),
            Map.of("serviceName", "a".repeat(100_000)),
            Map.of("serviceName", "billing' at noon"),
            Map.of("serviceName", "billing\nRestart signal sent to 'payments"),
            Map.of("serviceName", "billing\n"),
            Map.of("serviceName", "-billing"),
            Map.of("serviceName", "Billing"));

    for (Map<String, Object> arguments : refused) {
      CallToolResult result = callTool(adminToken, "restartDownstreamService", arguments);
      assertThat(result.isError()).as("%.80s", arguments).isTrue();
      assertThat(result.toString()).doesNotContain("Restart signal sent");
    }

    CallToolResult longest =
        callTool(adminToken, "restartDownstreamService", Map.of("serviceName", "a".repeat(63)));
    assertThat(longest.isError()).isFalse();

    // The role is checked before the argument: a reader learns nothing about the bounds.
    String readerToken = obtainAccessToken("reader", "reader-only-for-local-demo");
    CallToolResult reader =
        callTool(readerToken, "restartDownstreamService", Map.of("serviceName", "Billing"));
    assertThat(reader.toString()).contains("Access Denied");
  }

  @Test
  void toolSchemaAdvertisesTheServiceNameBounds() throws Exception {
    String token = obtainAccessToken("admin", "admin-only-for-local-demo");
    try (McpSyncClient client =
        McpClient.sync(transport(token)).requestTimeout(Duration.ofSeconds(10)).build()) {
      client.initialize();
      Object serviceName =
          client.listTools().tools().stream()
              .filter(tool -> tool.name().equals("restartDownstreamService"))
              .findFirst()
              .orElseThrow()
              .inputSchema()
              .properties()
              .get("serviceName");

      assertThat(serviceName)
          .isEqualTo(
              Map.of("type", "string", "maxLength", 63, "pattern", "^[a-z0-9][a-z0-9-]*$"));
    }
  }

  @Test
  void mcpRequiresAuthenticationAndEnforcesToolRoles() throws Exception {
    assertThat(entryStatus(null)).isEqualTo(401);
    assertThat(entryStatus("invalid-token")).isEqualTo(401);

    String readerToken = obtainAccessToken("reader", "reader-only-for-local-demo");
    CallToolResult readerStatus = callTool(readerToken, "getServerStatus");
    assertThat(readerStatus.isError()).isFalse();
    assertThat(readerStatus.toString()).contains("up at");

    CallToolResult reader = callTool(readerToken, "restartDownstreamService");
    assertThat(reader.isError()).isTrue();
    assertThat(reader.toString()).contains("Access Denied").doesNotContain("Restart signal sent");

    CallToolResult admin =
        callTool(obtainAccessToken("admin", "admin-only-for-local-demo"), "restartDownstreamService");
    assertThat(admin.isError()).isFalse();
    assertThat(admin.toString()).contains("Restart signal sent");

    assertThat(callTool(readerToken, "restartDownstreamService").isError()).isTrue();

    String observerToken = obtainAccessToken("observer", "observer-only-for-local-demo");
    assertThat(callTool(observerToken, "getServerStatus").isError()).isTrue();
    assertThat(callTool(observerToken, "restartDownstreamService").isError()).isTrue();
  }

  @Test
  void concurrentMcpClientsKeepTheirOwnRoles() throws Exception {
    String readerToken = obtainAccessToken("reader", "reader-only-for-local-demo");
    String adminToken = obtainAccessToken("admin", "admin-only-for-local-demo");
    CountDownLatch start = new CountDownLatch(1);
    ExecutorService executor = Executors.newFixedThreadPool(2);
    try {
      Future<CallToolResult> reader =
          executor.submit(
              () -> {
                start.await();
                return callTool(readerToken, "restartDownstreamService");
              });
      Future<CallToolResult> admin =
          executor.submit(
              () -> {
                start.await();
                return callTool(adminToken, "restartDownstreamService");
              });
      start.countDown();

      assertThat(reader.get(15, TimeUnit.SECONDS).isError()).isTrue();
      assertThat(admin.get(15, TimeUnit.SECONDS).isError()).isFalse();
    } finally {
      executor.shutdownNow();
    }
  }

  @Test
  void refusalPointsAtProtectedResourceMetadata() throws Exception {
    HttpResponse<String> refusal =
        HttpClient.newHttpClient()
            .send(
                entryRequest().timeout(Duration.ofSeconds(10)).build(),
                HttpResponse.BodyHandlers.ofString());
    assertThat(refusal.statusCode()).isEqualTo(401);
    assertThat(refusal.headers().firstValue("WWW-Authenticate"))
        .hasValue(
            "Bearer realm=\"mcp-keycloak-guard\", resource_metadata=\"" + PUBLIC_URL + "/.well-known/oauth-protected-resource\"");

    // The metadata itself is public: no token, and it names the realm that issues the tokens.
    HttpResponse<String> metadata =
        HttpClient.newHttpClient()
            .send(
                HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/.well-known/oauth-protected-resource"))
                    .GET()
                    .build(),
                HttpResponse.BodyHandlers.ofString());
    assertThat(metadata.statusCode()).isEqualTo(200);
    JsonNode json = OBJECT_MAPPER.readTree(metadata.body());
    assertThat(json.get("resource").asText()).isEqualTo(PUBLIC_URL);
    assertThat(json.get("authorization_servers").get(0).asText())
        .isEqualTo(KEYCLOAK.getAuthServerUrl() + "/realms/mcp-guard-test");
  }

  // ---- Token boundary tests -------------------------------------------------------------
  // Each case sends a token that must not open a tool session. A 401 on the session entry point is the expected
  // answer; any other status fails the test.

  private int entryStatus(String bearer) throws Exception {
    HttpRequest.Builder request = entryRequest().timeout(Duration.ofSeconds(10));
    if (bearer != null) {
      request.header("Authorization", "Bearer " + bearer);
    }
    HttpResponse<java.io.InputStream> response =
        HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofInputStream());
    response.body().close();
    return response.statusCode();
  }

  private static JWTClaimsSet adminClaims() {
    Instant now = Instant.now();
    return new JWTClaimsSet.Builder()
        .issuer(KEYCLOAK.getAuthServerUrl() + "/realms/mcp-guard-test")
        .subject("forged-subject")
        .issueTime(Date.from(now))
        .expirationTime(Date.from(now.plusSeconds(300)))
        .claim("realm_access", Map.of("roles", List.of("mcp-reader", "mcp-admin")))
        .build();
  }

  private static String realKeyId(String realToken) throws Exception {
    return SignedJWT.parse(realToken).getHeader().getKeyID();
  }

  @Test
  void adminClaimsSignedWithAnotherRsaKeyAreRejected() throws Exception {
    KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
    generator.initialize(2048);
    KeyPair attacker = generator.generateKeyPair();
    // Reuse the real key id so the decoder finds the real public key and has to fail on the
    // signature itself.
    String kid = realKeyId(obtainAccessToken("reader", "reader-only-for-local-demo"));
    SignedJWT forged =
        new SignedJWT(
            new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(kid).build(), adminClaims());
    forged.sign(new RSASSASigner(attacker.getPrivate()));

    assertThat(entryStatus(forged.serialize())).isEqualTo(401);
  }

  @Test
  void unsignedAlgNoneTokenIsRejected() throws Exception {
    assertThat(entryStatus(new PlainJWT(adminClaims()).serialize())).isEqualTo(401);
  }

  @Test
  void hs256TokenKeyedWithRandomSecretIsRejected() throws Exception {
    byte[] secret = new byte[32];
    new SecureRandom().nextBytes(secret);
    String kid = realKeyId(obtainAccessToken("reader", "reader-only-for-local-demo"));
    SignedJWT forged =
        new SignedJWT(
            new JWSHeader.Builder(JWSAlgorithm.HS256).keyID(kid).build(), adminClaims());
    forged.sign(new MACSigner(secret));

    assertThat(entryStatus(forged.serialize())).isEqualTo(401);
  }

  @Test
  void tokenFromAnotherRealmIsRejectedEvenWithAdminRole() throws Exception {
    String foreign = obtainAccessToken("mcp-guard-other", "mcp-guard-client", "admin", "admin-only-for-local-demo");

    assertThat(entryStatus(foreign)).isEqualTo(401);
  }

  @Test
  void userWithOnlyAnUnknownRoleCannotCallAnyTool() throws Exception {
    String token = obtainAccessToken("stranger", "stranger-only-for-local-demo");

    assertThat(callTool(token, "getServerStatus").isError()).isTrue();
    assertThat(callTool(token, "restartDownstreamService").isError()).isTrue();
  }

  /**
   * Characterization test, not an endorsement. The resource server validates signature, issuer
   * and expiry, not the audience, so a reader token minted for a different client of the same
   * realm opens a session. If audience validation is added, this test must start expecting 401.
   */
  @Test
  void tokenIssuedForAnotherClientOfTheSameRealmIsCurrentlyAccepted() throws Exception {
    String token = obtainAccessToken("mcp-guard-test", "other-client", "reader", "reader-only-for-local-demo");

    CallToolResult result = callTool(token, "getServerStatus");

    assertThat(result.isError()).isFalse();
  }

  /**
   * Characterization test for expiry. Spring's default 60 second clock skew means a token whose
   * lifetime was one second is still accepted a few seconds after it expired, and rejected once
   * the skew has passed.
   */
  @Test
  void expiredTokenIsAcceptedInsideTheClockSkewAndRejectedAfterIt() throws Exception {
    String token = obtainAccessToken("mcp-guard-test", "mcp-guard-short", "reader", "reader-only-for-local-demo");
    Instant expiry = Instant.ofEpochSecond(SignedJWT.parse(token).getJWTClaimsSet()
        .getExpirationTime().toInstant().getEpochSecond());

    Thread.sleep(3_000);
    assertThat(Instant.now()).isAfter(expiry);
    assertThat(callTool(token, "getServerStatus").isError()).isFalse();

    long untilSkewPassed = Duration.between(Instant.now(), expiry.plusSeconds(65)).toMillis();
    Thread.sleep(Math.max(0, untilSkewPassed));
    assertThat(entryStatus(token)).isEqualTo(401);
  }
}
