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

package org.flcit.springboot.http.client.rest.authentification;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;

import org.flcit.springboot.http.client.rest.authentification.configuration.BasicHeadersBearerInterceptorAuthentification;
import org.flcit.springboot.http.client.rest.domain.UserLoginDTO;
import org.flcit.springboot.http.client.rest.domain.UserTokenDTO;
import org.flcit.springboot.http.client.rest.template.BaseRestTemplate;

/**
 * 
 * @since 
 * @author Florian Lestic
 * @deprecated Basic Authentification mode will be removed in a future version
 */
@Deprecated
public final class BasicHeadersBearerInterceptorAuthentificationService {

    private BasicHeadersBearerInterceptorAuthentificationService() { }

    /**
     * @param restTemplate
     * @param authentificationConfiguration
     * @return
     */
    public static UserTokenDTO authenticate(BaseRestTemplate restTemplate, org.flcit.springboot.http.client.rest.authentification.configuration.url.BasicHeadersBearerInterceptorAuthentification authentificationConfiguration) {
        return authenticate(restTemplate, authentificationConfiguration, UserTokenDTO.class);
    }

    /**
     * @param <T>
     * @param restTemplate
     * @param authentificationConfiguration
     * @param responseType
     * @return
     */
    public static <T> T authenticate(BaseRestTemplate restTemplate, org.flcit.springboot.http.client.rest.authentification.configuration.url.BasicHeadersBearerInterceptorAuthentification authentificationConfiguration, Class<T> responseType) {
        return restTemplate.exchangeNative(authentificationConfiguration.getUrl(), HttpMethod.POST, new HttpEntity<>(authentificationConfiguration.getRequest()), responseType).getBody();
    }

    /**
     * @param restTemplate
     * @param service
     * @param request
     * @return
     */
    public static UserTokenDTO authenticate(BaseRestTemplate restTemplate, String service, UserLoginDTO request) {
        return restTemplate.postForObject(service, request, UserTokenDTO.class);
    }

    /**
     * @param restTemplate
     * @param authentificationConfiguration
     * @return
     */
    public static UserTokenDTO authenticate(BaseRestTemplate restTemplate, BasicHeadersBearerInterceptorAuthentification authentificationConfiguration) {
        return authenticate(restTemplate, authentificationConfiguration, UserTokenDTO.class);
    }

    /**
     * @param <T>
     * @param restTemplate
     * @param authentificationConfiguration
     * @param responseType
     * @return
     */
    public static <T> T authenticate(BaseRestTemplate restTemplate, BasicHeadersBearerInterceptorAuthentification authentificationConfiguration, Class<T> responseType) {
        return restTemplate.postForObject(authentificationConfiguration.getService(), authentificationConfiguration.getRequest(), responseType);
    }

}
