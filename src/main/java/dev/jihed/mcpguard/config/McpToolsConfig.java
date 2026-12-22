package dev.jihed.mcpguard.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import dev.jihed.mcpguard.tools.GuardedTools;
import java.util.Arrays;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.DefaultToolDefinition;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.method.MethodToolCallback;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpToolsConfig {

  @Bean
  public ToolCallbackProvider guardedToolCallbacks(GuardedTools tools) {
    ToolCallback[] callbacks =
        MethodToolCallbackProvider.builder().toolObjects(tools).build().getToolCallbacks();
    return ToolCallbackProvider.from(
        Arrays.stream(callbacks).map(callback -> bounded(callback, tools)).toList());
  }

  /**
   * Spring AI 1.1.8 builds a parameter schema from its Java type alone and drops constraint
   * annotations, so the {@code serviceName} bounds are added to the generated schema by hand. This
   * only advertises them; {@link GuardedTools} enforces them.
   */
  private static ToolCallback bounded(ToolCallback callback, GuardedTools tools) {
    ToolDefinition definition = callback.getToolDefinition();
    if (!definition.name().equals("restartDownstreamService")) {
      return callback;
    }
    try {
      ObjectNode schema = (ObjectNode) new ObjectMapper().readTree(definition.inputSchema());
      ((ObjectNode) schema.at("/properties/serviceName"))
          .put("maxLength", GuardedTools.SERVICE_NAME_MAX_LENGTH)
          .put("pattern", GuardedTools.SERVICE_NAME_PATTERN);
      return MethodToolCallback.builder()
          .toolDefinition(
              DefaultToolDefinition.builder()
                  .name(definition.name())
                  .description(definition.description())
                  .inputSchema(schema.toString())
                  .build())
          .toolMethod(GuardedTools.class.getMethod(definition.name(), String.class))
          .toolObject(tools)
          .build();
    } catch (JsonProcessingException | NoSuchMethodException e) {
      throw new IllegalStateException("Cannot bound the schema of " + definition.name(), e);
    }
  }
}
