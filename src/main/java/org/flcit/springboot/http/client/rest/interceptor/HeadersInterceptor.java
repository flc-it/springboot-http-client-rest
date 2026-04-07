/*
 * Copyright 2002-2023 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.flcit.springboot.http.client.rest.interceptor;

import java.io.IOException;
import java.util.Base64;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.hc.client5.http.auth.UsernamePasswordCredentials;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
public interface HeadersInterceptor extends ClientHttpRequestInterceptor {

    /**
     * @param request
     * @return
     */
    default String getBearerCredentials(HttpRequest request) {
        return null;
    }

    /**
     * @param request
     * @return
     */
    default UsernamePasswordCredentials getBasicCredentials(HttpRequest request) {
        return null;
    }

    /**
     * @param request
     * @return
     */
    @SuppressWarnings("java:S1168")
    default Map<String, String> getHeaders(HttpRequest request) {
        return null;
    }

    /**
     *
     */
    @Override
    default ClientHttpResponse intercept(HttpRequest request, byte[] body,
            ClientHttpRequestExecution execution) throws IOException {
        putBearer(request, getBearerCredentials(request));
        putBasic(request, getBasicCredentials(request));
        putHeaders(request, getHeaders(request));
        return execution.execute(request, body);
    }

    /**
     * @param request
     * @param token
     */
    static void putBearer(final HttpRequest request, final String token) {
        if (StringUtils.hasLength(token)) {
            request.getHeaders().add(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
    }

    /**
     * @param request
     * @param credentials
     */
    static void putBasic(final HttpRequest request, final UsernamePasswordCredentials credentials) {
        if (credentials != null) {
            request.getHeaders().add(HttpHeaders.AUTHORIZATION, "Basic " + Base64.getEncoder().encodeToString((credentials.getUserName() + ':' + new String(credentials.getUserPassword())).getBytes()));
        }
    }

    /**
     * @param request
     * @param headers
     */
    static void putHeaders(final HttpRequest request, final Map<String, String> headers) {
        if (!CollectionUtils.isEmpty(headers)) {
            for (Entry<String, String> entry: headers.entrySet()) {
                request.getHeaders().add(entry.getKey(), entry.getValue());
            }
        }
    }

    /**
     * @param request
     * @param name
     * @param value
     */
    static void putHeaderIfNotEmpty(final HttpRequest request, final String name, final String value) {
        if (StringUtils.hasLength(value)) {
            request.getHeaders().add(name, value);
        }
    }

}
