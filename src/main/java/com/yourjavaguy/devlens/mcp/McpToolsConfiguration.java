package com.yourjavaguy.devlens.mcp;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class McpToolsConfiguration {

    @Bean
    ToolCallbackProvider devLensToolCallbackProvider(DevLensTools devLensTools) {
        return MethodToolCallbackProvider.builder().toolObjects(devLensTools).build();
    }
}
