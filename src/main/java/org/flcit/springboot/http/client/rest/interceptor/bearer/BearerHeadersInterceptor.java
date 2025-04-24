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

package org.flcit.springboot.http.client.rest.interceptor.bearer;

import java.io.IOException;
import java.net.URI;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;

import org.flcit.springboot.http.client.core.interceptor.InterceptorRefreshable;
import org.flcit.springboot.http.client.rest.interceptor.BaseHeadersInterceptor;
import org.flcit.springboot.http.client.rest.interceptor.HeadersInterceptor;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
public abstract class BearerHeadersInterceptor extends BaseHeadersInterceptor implements InterceptorRefreshable {

    private static final int DELAY_REFRESH = 15000;

    //Durée 1 jour par défaut
    private long duree = (long) 1000 * 60 * 60 * 24 - DELAY_REFRESH;
    private String token;
    private long expire;

    /**
     * @return
     */
    public abstract String getToken();
    /**
     * @param uri
     * @return
     */
    public abstract boolean isAuthentification(URI uri);

    /**
     * @param duree
     */
    public void setDuree(long duree) {
        this.duree = duree - DELAY_REFRESH;
    }

    /**
     *
     */
    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
        if (!isAuthentification(request.getURI())) {
            long current = System.currentTimeMillis();
            if (this.token == null || this.expire <= current) {
                refresh(current);
            }
            HeadersInterceptor.putBearer(request, this.token);
        }
        return super.intercept(request, body, execution);
    }

    private void refresh(long current) {
        this.token = getToken();
        this.expire = current + duree;
    }

    /**
     *
     */
    @Override
    public void refresh() {
        refresh(System.currentTimeMillis());
    }

}