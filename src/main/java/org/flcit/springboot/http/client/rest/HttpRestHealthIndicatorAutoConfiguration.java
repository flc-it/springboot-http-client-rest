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

package org.flcit.springboot.http.client.rest;

import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;

import org.springframework.boot.health.contributor.HealthContributor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.util.CollectionUtils;

import org.flcit.springboot.http.client.rest.health.RestTemplateHealthIndicator;
import org.flcit.springboot.http.client.rest.template.BaseRestTemplate;
import org.flcit.springboot.http.client.core.health.HealthContributorBuilder;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
@AutoConfiguration
@ConditionalOnClass(name = "org.springframework.boot.actuate.health.HealthContributor")
@ConditionalOnBean(BaseRestTemplate.class)
public class HttpRestHealthIndicatorAutoConfiguration {

    /**
     * @param restTemplates
     * @return
     */
    @Bean
    @ConditionalOnProperty("management.health.rest-template.enabled")
    public HealthContributor getCompositeRestTemplateHealthContributorConfiguration(Map<String, BaseRestTemplate> restTemplates) {
        Iterator<Entry<String, BaseRestTemplate>> it = restTemplates.entrySet().iterator();
        while (it.hasNext()) {
            if (!it.next().getValue().isHealthIndicator()) {
                it.remove();
            }
        }
        if (!CollectionUtils.isEmpty(restTemplates)) {
            return HealthContributorBuilder.createContributor(RestTemplateHealthIndicator.class, restTemplates);
        } else {
            return null;
        }
    }

}
