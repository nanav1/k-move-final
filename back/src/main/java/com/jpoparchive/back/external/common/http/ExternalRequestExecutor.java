package com.jpoparchive.back.external.common.http;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Executes one HTTP GET; retry and rate limiting are handled separately. */
@Component
public class ExternalRequestExecutor {

    public <T> T get(RestClient client, Class<T> responseType,
                     String uri, Object... variables) {
        return client.get()
                .uri(uri, variables)
                .retrieve()
                .body(responseType);
    }
}
