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

package org.flcit.springboot.http.client.rest.interceptor.cookie;

import java.io.IOException;
import java.net.HttpCookie;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

import org.flcit.springboot.http.client.core.interceptor.InterceptorRefreshable;
import org.flcit.springboot.http.client.core.util.HttpCookieUtils;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
public abstract class CookieInterceptor implements ClientHttpRequestInterceptor, InterceptorRefreshable {

    private String cookieName;
    private HttpCookie cookie;

    /**
     * @param cookieName
     */
    public void setCookieName(String cookieName) {
        this.cookieName = cookieName;
    }

    /**
     *
     */
    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
            ClientHttpRequestExecution execution) throws IOException {
        putCookie(request);
        return retrieveCookie(execution.execute(request, body));
    }

    private boolean hasValidCookies() {
        return cookie != null && !cookie.hasExpired();
    }

    private void putCookie(HttpRequest request) {
        if (hasValidCookies()) {
            request.getHeaders().add(HttpHeaders.COOKIE, cookie.toString());
        }
    }

    private ClientHttpResponse retrieveCookie(ClientHttpResponse response) {
        final HttpCookie httpCookie = HttpCookieUtils.getValidCookie(response.getHeaders().get(HttpHeaders.SET_COOKIE), this.cookieName);
        if (httpCookie != null) {
            this.cookie = httpCookie;
        }
        return response;
    }

    /**
     *
     */
    @Override
    public void refresh() {
        HttpCookieUtils.invalidCookie(this.cookie);
    }

}