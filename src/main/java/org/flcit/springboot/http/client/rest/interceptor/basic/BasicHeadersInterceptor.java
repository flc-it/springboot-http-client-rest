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

package org.flcit.springboot.http.client.rest.interceptor.basic;

import org.apache.hc.client5.http.auth.UsernamePasswordCredentials;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.http.HttpRequest;

import org.flcit.springboot.http.client.rest.interceptor.BaseHeadersInterceptor;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
public class BasicHeadersInterceptor extends BaseHeadersInterceptor implements InitializingBean {

    private String username;
    private String password;
    private UsernamePasswordCredentials basicCredentials;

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
     *
     */
    @Override
    public void afterPropertiesSet() throws Exception {
        this.basicCredentials = new UsernamePasswordCredentials(username, password.toCharArray());
    }

    /**
     *
     */
    @Override
    public UsernamePasswordCredentials getBasicCredentials(HttpRequest request) {
        return this.basicCredentials;
    }

}

