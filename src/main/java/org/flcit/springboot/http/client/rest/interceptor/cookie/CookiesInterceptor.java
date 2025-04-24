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
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.CollectionUtils;
import org.springframework.util.ObjectUtils;

import org.flcit.commons.core.util.ArrayUtils;
import org.flcit.commons.core.util.StringUtils;
import org.flcit.springboot.http.client.core.interceptor.InterceptorRefreshable;
import org.flcit.springboot.http.client.core.util.HttpCookieUtils;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
public abstract class CookiesInterceptor implements ClientHttpRequestInterceptor, InterceptorRefreshable {

    private static final Map<String, Object> INSTANCES_LOCK = new ConcurrentHashMap<>(1);

    private String[] cookiesNames;
    private Map<String, List<HttpCookie>> cookies;
    private String[] cookiesNamesInHeader;

    /**
     * @param cookiesNames
     */
    public void setCookiesNames(String[] cookiesNames) {
        this.cookiesNames = cookiesNames;
        this.cookies = ObjectUtils.isEmpty(this.cookiesNames) ? null : new HashMap<>(this.cookiesNames.length);
    }

    /**
     * @param cookiesNamesInHeader
     */
    public void setCookiesNamesInHeader(String[] cookiesNamesInHeader) {
        this.cookiesNamesInHeader = cookiesNamesInHeader;
        this.cookiesNames = ArrayUtils.concatWithoutDouble(cookiesNames, cookiesNamesInHeader);
        this.cookies = ObjectUtils.isEmpty(this.cookiesNames) ? null : new HashMap<>(this.cookiesNames.length);
    }

    private boolean hasValidCookies(List<HttpCookie> cookies) {
        if (CollectionUtils.isEmpty(cookies)
                || cookies.size() < cookiesNames.length) {
            return false;
        }
        for (HttpCookie cookie : cookies) {
            if (cookie.hasExpired()) {
                return false;
            }
        }
        return true;
    }

    protected boolean hasValidCookies(String instance) {
        return !CollectionUtils.isEmpty(cookies) && hasValidCookies(cookies.get(instance));
    }

    protected String getInstance(HttpRequest request) {
        return getInstance(request.getURI());
    }

    private String getInstance(URI uri) {
        return uri.getScheme() + "://" + uri.getHost() + (uri.getPort() == -1 ? StringUtils.EMPTY : ":" + uri.getPort());
    }

    /**
     *
     */
    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
            ClientHttpRequestExecution execution) throws IOException {
        final String instance = getInstance(request.getURI());
        put(request, instance);
        return retrieveCookies(execution.execute(request, body), instance);
    }

    protected void put(HttpRequest request, String instance) {
        if (CollectionUtils.isEmpty(cookies)) {
            return;
        }
        put(request, this.cookies.get(instance));
    }

    private void put(final HttpRequest request, final List<HttpCookie> cookies) {
        if (CollectionUtils.isEmpty(cookies)) {
            return;
        }
        for (HttpCookie cookie : cookies) {
            if (cookie.hasExpired()) {
                continue;
            }
            request.getHeaders().add(HttpHeaders.COOKIE, cookie.toString());
            if (ObjectUtils.containsElement(this.cookiesNamesInHeader, cookie.getName())) {
                request.getHeaders().add(cookie.getName(), cookie.getValue());
            }
        }
    }

    protected void cleanCookies(final String instance) {
        if (ObjectUtils.isEmpty(cookiesNames)) {
            return;
        }
        synchronized(getLock(instance)) {
            cookies.remove(instance);
        }
    }

    protected ClientHttpResponse retrieveCookies(final ClientHttpResponse response, final String instance) {
        retrieveCookies(HttpCookieUtils.getValidCookies(response.getHeaders().get(HttpHeaders.SET_COOKIE), cookiesNames), instance);
        return response;
    }

    private void retrieveCookies(final List<HttpCookie> cookies, final String instance) {
        if (ObjectUtils.isEmpty(cookies)) {
            return;
        }
        synchronized(getLock(instance)) {
            this.cookies.put(instance, cookies);
        }
    }

    protected final Object getLock(final String instance) {
        return INSTANCES_LOCK.computeIfAbsent(instance, k -> new Object());
    }

    /**
     *
     */
    @Override
    public void refresh() {
        if (cookies != null
                && !CollectionUtils.isEmpty(cookies.values())) {
            cookies.values().forEach(HttpCookieUtils::invalidCookies);
        }
    }

}