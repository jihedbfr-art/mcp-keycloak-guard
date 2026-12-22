package dev.jihed.mcpguard.tools;

import java.time.Instant;
import java.util.regex.Pattern;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

/**
 * Two demo tools, two different Keycloak realm roles. This is the point of the whole project:
 * MCP transport-level auth only answers "is this caller authenticated at all?" — it says nothing
 * about which of the server's tools that caller should be allowed to invoke. {@code @PreAuthorize}
 * on each tool method, backed by roles from the caller's Keycloak JWT (mapped by
 * spring-keycloak-toolkit's {@code KeycloakRealmRoleConverter}), closes that gap. Note the
 * converter uppercases role names before prefixing ({@code mcp-reader} realm role becomes the
 * {@code ROLE_MCP-READER} authority), so the {@code hasRole(...)} checks below use the uppercase
 * form even though the realm role itself is defined lowercase.
 */
@Component
public class GuardedTools {

  /** A DNS label without the upper case: fits the usual service names, nothing that needs escaping. */
  public static final int SERVICE_NAME_MAX_LENGTH = 63;

  public static final String SERVICE_NAME_PATTERN = "^[a-z0-9][a-z0-9-]*$";

  private static final Pattern SERVICE_NAME = Pattern.compile(SERVICE_NAME_PATTERN);

  @Tool(description = "Read-only server status check. Requires the mcp-reader realm role.")
  @PreAuthorize("hasRole('MCP-READER')")
  public String getServerStatus() {
    return "mcp-keycloak-guard is up at " + Instant.now();
  }

  @Tool(
      description =
          "Simulates a privileged administrative action (e.g. restarting a downstream service). "
              + "Requires the mcp-admin realm role. A reader-only MCP caller receives a tool error.")
  @PreAuthorize("hasRole('MCP-ADMIN')")
  public String restartDownstreamService(String serviceName) {
    // Spring AI does not check arguments against the tool schema, so the bound is enforced here.
    if (serviceName == null
        || serviceName.length() > SERVICE_NAME_MAX_LENGTH
        || !SERVICE_NAME.matcher(serviceName).matches()) {
      // The rejected value is not echoed back.
      throw new IllegalArgumentException(
          "serviceName must match " + SERVICE_NAME_PATTERN + " and be at most "
              + SERVICE_NAME_MAX_LENGTH + " characters");
    }
    return "Restart signal sent to '" + serviceName + "' at " + Instant.now();
  }
}
