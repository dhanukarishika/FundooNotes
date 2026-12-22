package com.fundoonotes.cloud;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Optional outbound HTTP integration used to demonstrate Spring Cloud resilience.
 * The URL is trusted server-side configuration, never a user-supplied URL.
 */
@Service
public class RemoteDependencyStatusClient {
    private final CloudResilienceService resilience;
    private final RestClient client;
    private final String configuredUrl;

    public RemoteDependencyStatusClient(CloudResilienceService resilience,
            RestClient.Builder builder,
            @Value("${fundoo.cloud.status-url:}") String configuredUrl) {
        this.resilience = resilience;
        this.client = builder.build();
        this.configuredUrl = configuredUrl;
    }

    public String status() {
        if (configuredUrl == null || configuredUrl.isBlank()) return "NOT_CONFIGURED";
        return resilience.checkDependency(() -> {
            String response = client.get().uri(configuredUrl).retrieve().body(String.class);
            return response == null || response.isBlank() ? "UNAVAILABLE" : "AVAILABLE";
        });
    }
}
