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

package org.flcit.springboot.http.client.rest.health;

import org.springframework.boot.health.contributor.AbstractHealthIndicator;
import org.springframework.boot.health.contributor.Health.Builder;
import org.springframework.util.Assert;

import org.flcit.springboot.http.client.rest.template.BaseRestTemplate;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
public class RestTemplateHealthIndicator extends AbstractHealthIndicator {

    private final BaseRestTemplate restTemplate;

    /**
     * @param restTemplate
     */
    public RestTemplateHealthIndicator(BaseRestTemplate restTemplate) {
        super("Rest Template health check failed");
        Assert.notNull(restTemplate, "RestTemplate must not be null");
        this.restTemplate = restTemplate;
    }

    @Override
    protected void doHealthCheck(Builder builder) throws Exception {
        if (!restTemplate.isActive()) {
            builder.outOfService();
        } else {
            builder.status(restTemplate.getHealthStatus());
        }
    }

}
