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

package org.flcit.springboot.http.client.rest.interceptor.oauth2;

import java.io.IOException;
import java.net.URI;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.MultiValueMap;

import org.flcit.springboot.http.client.core.interceptor.InterceptorRefreshable;
import org.flcit.springboot.http.client.core.interceptor.oauth2.authentication.ClientCredentialsOAuth2Authentification;
import org.flcit.springboot.http.client.rest.domain.OAuth2InjectableToken;
import org.flcit.springboot.http.client.rest.interceptor.HeadersInterceptor;
import org.flcit.springboot.http.client.rest.template.BaseRestTemplate;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
public abstract class OAuth2TokenInterceptor extends ClientCredentialsOAuth2Authentification implements HeadersInterceptor, InitializingBean, InterceptorRefreshable {

    private String url;
    private MultiValueMap<String, String> authentificationRequest;

    private OAuth2InjectableToken token;

    /**
     * @return
     */
    public abstract BaseRestTemplate getRestTemplate();

    /**
     * @param url
     */
    public void setUrl(String url) {
        this.url = url;
    }
    /**
     * @param uri
     * @return
     */
    public boolean isAuthentification(URI uri) {
        return this.url.equals(uri.toString());
    }

    /**
     *
     */
    @Override
    public void afterPropertiesSet() throws Exception {
        this.authentificationRequest = super.generateRequest();
    }

    /**
     *
     */
    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        if (!isAuthentification(request.getURI())) {
            if (token == null || !token.isValid()) {
                this.token = token();
            }
            if (this.token != null) {
                HeadersInterceptor.putBearer(request, this.token.getAccessToken());
            }
        }
        return HeadersInterceptor.super.intercept(request, body, execution);
    }

    private OAuth2InjectableToken token() {
        return getRestTemplate().exchangeNative(this.url, HttpMethod.POST, new HttpEntity<>(this.authentificationRequest, HttpHeaders.EMPTY), OAuth2InjectableToken.class).getBody();
    }

    /**
     *
     */
    @Override
    public void refresh() {
        this.token = token();
    }

}