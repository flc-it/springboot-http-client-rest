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

package org.flcit.springboot.http.client.rest.interceptor.legacy;

import java.net.URI;

import org.flcit.springboot.http.client.rest.authentification.BasicHeadersBearerInterceptorAuthentificationService;
import org.flcit.springboot.http.client.rest.domain.UserLoginDTO;
import org.flcit.springboot.http.client.rest.interceptor.bearer.BearerHeadersInterceptor;
import org.flcit.springboot.http.client.rest.template.BaseRestTemplate;

/**
 * 
 * @since 
 * @author Florian Lestic
 * @deprecated Basic Authentification mode in an endpoint will be removed in a future version
 */
@Deprecated
public abstract class TokenAuthenticateLegacyInterceptor extends BearerHeadersInterceptor {

    private String service = "/authenticate";
    private String username;
    private String password;
    private UserLoginDTO request;

    protected abstract BaseRestTemplate getRestTemplate();

    /**
     * @param service
     */
    public void setService(String service) {
        this.service = service;
    }

    protected String getUsername() {
        return this.username;
    }

    /**
     * @param username
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * @param password
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * @return
     */
    public UserLoginDTO getRequest() {
        if (this.request == null) {
            this.request = new UserLoginDTO();
            this.request.setUsername(username);
            this.request.setPassword(password);
        }
        return this.request;
    }

    /**
     *
     */
    @Override
    public String getToken() {
        return BasicHeadersBearerInterceptorAuthentificationService.authenticate(getRestTemplate(), service, getRequest()).getIdToken();
    }

    /**
     *
     */
    public boolean isAuthentification(URI uri) {
        return uri.toString().equals(getRestTemplate().getUrl() + service);
    }

}
