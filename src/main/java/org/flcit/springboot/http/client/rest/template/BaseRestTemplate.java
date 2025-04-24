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

package org.flcit.springboot.http.client.rest.template;

import java.io.InputStream;
import java.lang.reflect.Type;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.flcit.commons.core.functional.consumer.ConsumerIOException;
import org.flcit.commons.core.functional.function.FunctionIOException;
import org.flcit.commons.core.util.ObjectUtils;
import org.flcit.commons.core.util.UriUtils;
import org.flcit.springboot.commons.core.exception.ServiceUnavailableException;
import org.flcit.springboot.commons.core.file.resource.FileInputStreamResource;
import org.flcit.springboot.http.client.core.configuration.HttpClientBuilder;
import org.flcit.springboot.http.client.core.configuration.HttpClientBuilderConfiguration;
import org.flcit.springboot.http.client.core.configuration.HttpClientTracesConfiguration;
import org.flcit.springboot.http.client.core.domain.QueryParamsListMode;
import org.flcit.springboot.http.client.core.loadbalancer.LoadBalancerClient;
import org.flcit.springboot.http.client.core.util.ClientHttpUtils;
import org.flcit.springboot.http.client.core.util.QueryParamsUtils;
import org.flcit.springboot.http.client.rest.callback.HttpServletRequestCallback;
import org.flcit.springboot.http.client.rest.converter.InputStreamHttpMessageConverter;
import org.flcit.springboot.http.client.rest.converter.JsonFixEncodingHttpMessageConverter;
import org.flcit.springboot.http.client.rest.domain.Retriable;
import org.flcit.springboot.http.client.rest.extractor.ConsumerResponseExtractor;
import org.flcit.springboot.http.client.rest.extractor.FunctionResponseExtractor;
import org.flcit.springboot.http.client.rest.extractor.HttpServletResponseResponseExtractor;
import org.flcit.springboot.http.client.rest.extractor.file.ConsumerFileResponseExtractor;
import org.flcit.springboot.http.client.rest.extractor.file.FunctionFileResponseExtractor;
import org.flcit.springboot.http.client.rest.health.HealthRestIndicator;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.actuate.health.Status;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.http.converter.xml.MappingJackson2XmlHttpMessageConverter;
import org.springframework.util.ClassUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpMessageConverterExtractor;
import org.springframework.web.client.RequestCallback;
import org.springframework.web.client.ResponseExtractor;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
@SuppressWarnings("deprecation")
public class BaseRestTemplate extends org.springframework.web.client.RestTemplate implements InitializingBean, BeanNameAware {

    private static final HttpHeaders HEADERS_DEFAULT = new HttpHeaders();

    private String url;
    private LoadBalancerClient loadBalancer;
    private HealthRestIndicator healthIndicator;
    private Integer connectTimeout;
    private Integer connectionRequestTimeout;
    private Integer socketTimeout;
    private Integer chunkSize;
    private Boolean proxy;
    private Boolean sslCertificateVerification = Boolean.TRUE;
    private boolean active = true;
    private Boolean simpleClientHttp;
    private Boolean streaming;
    private Integer maxConnectionTotal;
    private Integer maxConnectionPerRoute;
    private HttpClientTracesConfiguration traces;
    private QueryParamsListMode queryParamsListMode;
    private String beanName;

    private final HttpClientBuilder httpClientBuilder;

    static {
        HEADERS_DEFAULT.setContentType(MediaType.APPLICATION_JSON);
    }

    /**
     * @param httpClientBuilder
     */
    public BaseRestTemplate(HttpClientBuilder httpClientBuilder) {
        super();
        this.httpClientBuilder = httpClientBuilder;
        addMessageConverters();
    }

    /**
     * @param requestFactory
     * @param httpClientBuilder
     */
    public BaseRestTemplate(ClientHttpRequestFactory requestFactory, HttpClientBuilder httpClientBuilder) {
        super(requestFactory);
        this.httpClientBuilder = httpClientBuilder;
        addMessageConverters();
    }

    /**
     * @param messageConverters
     * @param httpClientBuilder
     */
    public BaseRestTemplate(List<HttpMessageConverter<?>> messageConverters, HttpClientBuilder httpClientBuilder) {
        super(messageConverters);
        this.httpClientBuilder = httpClientBuilder;
    }

    private void addMessageConverters() {
        super.getMessageConverters().add(0, new InputStreamHttpMessageConverter());
        super.getMessageConverters().add(new JsonFixEncodingHttpMessageConverter());
        fixMappingJacksonXmlAfterJson(super.getMessageConverters());
    }

    private static void fixMappingJacksonXmlAfterJson(final List<HttpMessageConverter<?>> converters) {
        final int xmlConverter = org.flcit.commons.core.util.CollectionUtils.indexOf(converters, MappingJackson2XmlHttpMessageConverter.class::isInstance);
        final int jsonConverter = org.flcit.commons.core.util.CollectionUtils.indexOf(converters, MappingJackson2HttpMessageConverter.class::isInstance);
        if (xmlConverter != -1 && jsonConverter != -1
                && xmlConverter < jsonConverter) {
            Collections.swap(converters, xmlConverter, jsonConverter);
        }
    }

    /**
     * @param url
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * @return
     */
    public String getUrl() {
        return this.loadBalancer != null ? this.loadBalancer.getUrl(this.url) : this.url;
    }

    /**
     * @return
     */
    public LoadBalancerClient getLoadBalancer() {
        return loadBalancer;
    }

    /**
     * @param loadBalancer
     */
    public void setLoadBalancer(LoadBalancerClient loadBalancer) {
        this.loadBalancer = loadBalancer;
    }

    /**
     * @return
     */
    public HealthRestIndicator getHealthIndicator() {
        return healthIndicator;
    }

    /**
     * @param healthIndicator
     */
    public void setHealthIndicator(HealthRestIndicator healthIndicator) {
        this.healthIndicator = healthIndicator;
    }

    /**
     * @return
     */
    public Integer getConnectTimeout() {
        return connectTimeout;
    }

    /**
     * @param connectTimeout
     */
    public void setConnectTimeout(Integer connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    /**
     * @return
     */
    public Integer getConnectionRequestTimeout() {
        return connectionRequestTimeout;
    }

    /**
     * @param connectionRequestTimeout
     */
    public void setConnectionRequestTimeout(Integer connectionRequestTimeout) {
        this.connectionRequestTimeout = connectionRequestTimeout;
    }

    /**
     * @return
     */
    public Integer getSocketTimeout() {
        return socketTimeout;
    }

    /**
     * @param socketTimeout
     */
    public void setSocketTimeout(Integer socketTimeout) {
        this.socketTimeout = socketTimeout;
    }

    /**
     * @return
     */
    public Integer getChunkSize() {
        return chunkSize;
    }

    /**
     * @param chunkSize
     */
    public void setChunkSize(Integer chunkSize) {
        this.chunkSize = chunkSize;
    }

    /**
     * @return
     */
    public Boolean isProxy() {
        return proxy;
    }

    /**
     * @param proxy
     */
    public void setProxy(Boolean proxy) {
        this.proxy = proxy;
    }

    /**
     * @return
     */
    public Boolean isSslCertificateVerification() {
        return sslCertificateVerification;
    }

    /**
     * @param sslCertificateVerification
     */
    public void setSslCertificateVerification(Boolean sslCertificateVerification) {
        this.sslCertificateVerification = sslCertificateVerification;
    }

    /**
     * @return
     */
    public boolean isActive() {
        return active;
    }

    /**
     * @param active
     */
    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * @return
     */
    public Boolean isSimpleClientHttp() {
        return simpleClientHttp;
    }

    /**
     * @param simpleClientHttp
     */
    public void setSimpleClientHttp(Boolean simpleClientHttp) {
        this.simpleClientHttp = simpleClientHttp;
    }

    /**
     * @return
     */
    public Boolean isStreaming() {
        return streaming;
    }

    /**
     * @param streaming
     */
    public void setStreaming(Boolean streaming) {
        this.streaming = streaming;
    }

    /**
     * @return
     */
    public Integer getMaxConnectionTotal() {
        return maxConnectionTotal;
    }

    /**
     * @param maxConnectionTotal
     */
    public void setMaxConnectionTotal(Integer maxConnectionTotal) {
        this.maxConnectionTotal = maxConnectionTotal;
    }

    /**
     * @return
     */
    public Integer getMaxConnectionPerRoute() {
        return maxConnectionPerRoute;
    }

    /**
     * @param maxConnectionPerRoute
     */
    public void setMaxConnectionPerRoute(Integer maxConnectionPerRoute) {
        this.maxConnectionPerRoute = maxConnectionPerRoute;
    }

    /**
     * @return
     */
    public HttpClientTracesConfiguration getTraces() {
        return traces;
    }

    /**
     * @param traces
     */
    public void setTraces(HttpClientTracesConfiguration traces) {
        this.traces = traces;
    }

    /**
     * @return
     */
    public QueryParamsListMode getQueryParamsListMode() {
        return queryParamsListMode;
    }

    /**
     * @param queryParamsListMode
     */
    public void setQueryParamsListMode(QueryParamsListMode queryParamsListMode) {
        this.queryParamsListMode = queryParamsListMode;
    }

    /**
     *
     */
    @Override
    public void setBeanName(String name) {
        this.beanName = name;
    }

    /**
     *
     */
    @Override
    public final void afterPropertiesSet() throws Exception {
        if (this.loadBalancer != null) {
            this.loadBalancer.init();
        }
        super.setRequestFactory(this.httpClientBuilder.build(this.getHttpBuilderConfiguration()));
        init();
        this.addInterceptors();
    }

    private void addInterceptors() {
        if (this.httpClientBuilder != null) {
            this.httpClientBuilder.addClientHttpInterceptors(this.getHttpBuilderConfiguration(), ObjectUtils.getOrDefault(this.beanName, ClassUtils.getShortName(getClass())), super.getInterceptors());
        }
    }

    private final HttpClientBuilderConfiguration getHttpBuilderConfiguration() {
        return new HttpClientBuilderConfiguration()
                .setSimpleClient(this.simpleClientHttp)
                .setSslCertificateVerification(this.sslCertificateVerification)
                .setProxy(this.proxy)
                .setStreaming(this.streaming)
                .setChunkSize(this.chunkSize)
                .setConnectTimeout(this.connectTimeout)
                .setConnectionRequestTimeout(this.connectionRequestTimeout)
                .setSocketTimeout(this.socketTimeout)
                .setMaxConnectionTotal(this.maxConnectionTotal)
                .setMaxConnectionPerRoute(this.maxConnectionPerRoute)
                .setTraces(this.traces == null ? null : new HttpClientTracesConfiguration(this.traces));
    }

    /**
     * Subclasses can override this for custom initialization behavior. Gets called after population of this instance's
     * bean properties.
     *
     */
    protected void init() {
        // Subclasses can override this for custom initialization behavior
    }

    final String provideUrl(String service) {
        return UriUtils.resolveRelative(this.getUrl(), service);
    }

    private final String provideUrl(URI service) {
        return UriUtils.resolveRelative(this.getUrl(), service);
    }

    private void checkActive() {
        if (!this.active) {
            throw new ServiceUnavailableException("THIS SERVICE IS TEMPORARILY DISABLED");
        }
    }

    /**
     * @return
     */
    public boolean isHealthIndicator() {
        return healthIndicator != null && healthIndicator.isActive();
    }

    /**
     * @return
     */
    public Status getHealthStatus() {
        if (healthIndicator.getResponseText() != null) {
            return getHealthStatus(getHealthStatus(String.class));
        } else if (healthIndicator.getResponseFields() != null) {
            return getHealthStatus(getHealthStatus(JsonNode.class));
        } else {
            return Status.UNKNOWN;
        }
    }

    private <T> T getHealthStatus(Class<T> responseClass) {
        return (healthIndicator.getUrl() != null ? getForObjectNative(healthIndicator.getUrl(), responseClass)
                : getForObject(healthIndicator.getService(), responseClass));
    }

    private Status getHealthStatus(JsonNode response) {
        if (healthIndicator.getResponseFields() != null) {
            for (Entry<String, String> field : healthIndicator.getResponseFields().entrySet()) {
                if (!checkResponse(response, field)) {
                    return Status.DOWN;
                }
            }
        }
        return Status.UP;
    }

    private boolean checkResponse(JsonNode response, Entry<String, String> field) {
        if (response == null) {
            return false;
        }
        JsonNode fieldNode = response.get(field.getKey());
        if (fieldNode == null) {
            return false;
        }
        if (fieldNode.isNull() && !StringUtils.hasLength(field.getValue())) {
            return true;
        }
        String responseValue = fieldNode.asText(null);
        if (responseValue == null) {
            return false;
        }
        return checkValue(responseValue, field.getValue());
    }

    private Status getHealthStatus(String response) {
        return checkValue(response, healthIndicator.getResponseText()) ? Status.UP : Status.DOWN;
    }

    private boolean checkValue(String value, String expectedValue) {
        return !StringUtils.hasLength(value) && !StringUtils.hasLength(expectedValue)
                || (value != null && value.equals(expectedValue));
    }

    // GET

    /**
     * @param <T>
     * @param service
     * @param queryParams
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> T getForObject(String service, Map<String, ?> queryParams, Class<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return execute(provideUrl(service), queryParams, HttpMethod.GET, acceptHeaderRequestCallback(responseType), responseObjectExtractor(responseType), uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> T getForObject(String service, Class<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.getForObject(provideUrl(service), responseType, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> T getForObject(String service, Class<T> responseType, Map<String, ?> uriVariables) throws RestClientException {
        checkActive();
        return super.getForObject(provideUrl(service), responseType, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> T getForObject(URI service, Class<T> responseType) throws RestClientException {
        checkActive();
        return super.getForObject(provideUrl(service), responseType);
    }

    /**
     * @param <T>
     * @param url
     * @param responseType
     * @return
     * @throws RestClientException
     */
    public <T> T getForObjectNative(String url, Class<T> responseType) throws RestClientException {
        checkActive();
        return super.getForObject(url, responseType);
    }

    /**
     * @param <T>
     * @param service
     * @param responseType
     * @param uriVariables
     * @return
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public <T> ResponseEntity<T> getForEntityAsResponse(String service, Class<T> responseType, Object... uriVariables) {
        try {
            return getForEntity(service, responseType, uriVariables);
        } catch (RestClientException e) {
            return (ResponseEntity) ClientHttpUtils.buildResponse(e);
        }
    }

    /**
     * @param service
     * @param response
     * @param uriVariables
     */
    public void getForHttpServletResponse(String service, HttpServletResponse response, Object... uriVariables) {
        checkActive();
        try {
            super.execute(provideUrl(service), HttpMethod.GET, super.acceptHeaderRequestCallback(InputStream.class), new HttpServletResponseResponseExtractor(response), uriVariables);
        } catch (RestClientException e) {
            ClientHttpUtils.buildResponse(e, response);
        }
    }

    /**
     * @param service
     * @param queryParams
     * @param response
     * @param uriVariables
     */
    public void getForHttpServletResponse(String service, Map<String, ?> queryParams, HttpServletResponse response, Object... uriVariables) {
        checkActive();
        try {
            execute(provideUrl(service), queryParams, HttpMethod.GET, super.acceptHeaderRequestCallback(InputStream.class), new HttpServletResponseResponseExtractor(response), uriVariables);
        } catch (RestClientException e) {
            ClientHttpUtils.buildResponse(e, response);
        }
    }

    /**
     * @param <T>
     * @param service
     * @param queryParams
     * @param responseType
     * @param uriVariables
     * @return
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public <T> ResponseEntity<T> getForEntityAsResponse(String service, Map<String, ?> queryParams, Class<T> responseType, Object... uriVariables) {
        try {
            return getForEntity(service, queryParams, responseType, uriVariables);
        } catch (RestClientException e) {
            return (ResponseEntity) ClientHttpUtils.buildResponse(e);
        }
    }

    /**
     * @param <T>
     * @param service
     * @param queryParams
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> ResponseEntity<T> getForEntity(String service, Map<String, ?> queryParams, Class<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return execute(provideUrl(service), queryParams, HttpMethod.GET, super.acceptHeaderRequestCallback(responseType), super.responseEntityExtractor(responseType), uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> getForEntity(String service, Class<T> responseType, Object... uriVariables)
            throws RestClientException {
        checkActive();
        return super.getForEntity(provideUrl(service), responseType, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> getForEntity(String service, Class<T> responseType, Map<String, ?> uriVariables)
            throws RestClientException {
        checkActive();
        return super.getForEntity(provideUrl(service), responseType, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> getForEntity(URI service, Class<T> responseType) throws RestClientException {
        checkActive();
        return super.getForEntity(provideUrl(service), responseType);
    }

    /**
     * @param <T>
     * @param url
     * @param responseType
     * @return
     * @throws RestClientException
     */
    public <T> ResponseEntity<T> getForEntityNative(String url, Class<T> responseType) throws RestClientException {
        checkActive();
        return super.getForEntity(url, responseType);
    }

    /**
     * @param <T>
     * @param url
     * @param responseType
     * @return
     * @throws RestClientException
     */
    public <T> ResponseEntity<T> getForEntityNative(URI url, Class<T> responseType) throws RestClientException {
        checkActive();
        return super.getForEntity(url, responseType);
    }

    /**
     * @param url
     * @param consumer
     * @throws RestClientException
     */
    public void getForConsumerNative(URI url, ConsumerIOException<ClientHttpResponse> consumer) throws RestClientException {
        checkActive();
        super.execute(url, HttpMethod.GET, super.acceptHeaderRequestCallback(InputStream.class), new ConsumerResponseExtractor(consumer));
    }

    /**
     * @param service
     * @param consumer
     * @param uriVariables
     * @throws RestClientException
     */
    public void getForConsumer(String service, ConsumerIOException<ClientHttpResponse> consumer, Object... uriVariables) throws RestClientException {
        checkActive();
        super.execute(provideUrl(service), HttpMethod.GET, super.acceptHeaderRequestCallback(InputStream.class), new ConsumerResponseExtractor(consumer), uriVariables);
    }

    /**
     * @param <T>
     * @param service
     * @param function
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> T getForConsumer(String service, FunctionIOException<ClientHttpResponse, T> function, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.execute(provideUrl(service), HttpMethod.GET, super.acceptHeaderRequestCallback(InputStream.class), new FunctionResponseExtractor<T>(function), uriVariables);
    }

    /**
     * @param service
     * @param consumer
     * @param uriVariables
     * @throws RestClientException
     */
    public void getForConsumerFile(String service, ConsumerIOException<FileInputStreamResource> consumer, Object... uriVariables) throws RestClientException {
        checkActive();
        super.execute(provideUrl(service), HttpMethod.GET, super.acceptHeaderRequestCallback(InputStream.class), new ConsumerFileResponseExtractor(consumer), uriVariables);
    }

    /**
     * @param service
     * @param queryParams
     * @param consumer
     * @param uriVariables
     * @throws RestClientException
     */
    public void getForConsumerFile(String service, Map<String, ?> queryParams, ConsumerIOException<FileInputStreamResource> consumer, Object... uriVariables) throws RestClientException {
        checkActive();
        execute(provideUrl(service), queryParams, HttpMethod.GET, super.acceptHeaderRequestCallback(InputStream.class), new ConsumerFileResponseExtractor(consumer), uriVariables);
    }

    /**
     * @param <T>
     * @param service
     * @param function
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> T getForConsumerFile(String service, FunctionIOException<FileInputStreamResource, T> function, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.execute(provideUrl(service), HttpMethod.GET, super.acceptHeaderRequestCallback(InputStream.class), new FunctionFileResponseExtractor<T>(function), uriVariables);
    }

    /**
     * @param <T>
     * @param service
     * @param queryParams
     * @param function
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> T getForConsumerFile(String service, Map<String, ?> queryParams, FunctionIOException<FileInputStreamResource, T> function, Object... uriVariables) throws RestClientException {
        checkActive();
        return execute(provideUrl(service), queryParams, HttpMethod.GET, super.acceptHeaderRequestCallback(InputStream.class), new FunctionFileResponseExtractor<T>(function), uriVariables);
    }


    // HEAD

    /**
     *
     */
    @Override
    public HttpHeaders headForHeaders(String service, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.headForHeaders(provideUrl(service), uriVariables);
    }

    /**
     *
     */
    @Override
    public HttpHeaders headForHeaders(String service, Map<String, ?> uriVariables) throws RestClientException {
        checkActive();
        return super.headForHeaders(provideUrl(service), uriVariables);
    }

    /**
     *
     */
    @Override
    public HttpHeaders headForHeaders(URI service) throws RestClientException {
        checkActive();
        return super.headForHeaders(provideUrl(service));
    }


    // POST

    /**
     * @param service
     * @param request
     * @param uriVariables
     * @throws RestClientException
     */
    public void post(String service, Object request, Object... uriVariables) throws RestClientException {
        checkActive();
        super.execute(provideUrl(service), HttpMethod.POST, httpEntityCallback(request), null, uriVariables);
    }

    /**
     * @param service
     * @param queryParams
     * @param request
     * @param uriVariables
     * @throws RestClientException
     */
    public void post(String service, Map<String, ?> queryParams, Object request, Object... uriVariables) throws RestClientException {
        checkActive();
        execute(provideUrl(service), queryParams, HttpMethod.POST, httpEntityCallback(request), null, uriVariables);
    }

    /**
     * @param <T>
     * @param service
     * @param queryParams
     * @param request
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> T postForObject(String service, Map<String, ?> queryParams, Object request, Class<T> responseType,
            Object... uriVariables) throws RestClientException {
        checkActive();
        return execute(provideUrl(service), queryParams, HttpMethod.POST, httpEntityCallback(request, responseType), responseObjectExtractor(responseType), uriVariables);
    }

    /**
     *
     */
    @Override
    public URI postForLocation(String service, Object request, Object... uriVariables)
            throws RestClientException {
        checkActive();
        return super.postForLocation(provideUrl(service), request, uriVariables);
    }

    /**
     *
     */
    @Override
    public URI postForLocation(String service, Object request, Map<String, ?> uriVariables)
            throws RestClientException {
        checkActive();
        return super.postForLocation(provideUrl(service), request, uriVariables);
    }

    /**
     *
     */
    @Override
    public URI postForLocation(URI service, Object request) throws RestClientException {
        checkActive();
        return super.postForLocation(provideUrl(service), request);
    }

    /**
     *
     */
    @Override
    public <T> T postForObject(String service, Object request, Class<T> responseType,
            Object... uriVariables) throws RestClientException {
        checkActive();
        return super.postForObject(provideUrl(service), request, responseType, uriVariables);
    }

    /**
     * @param <T>
     * @param url
     * @param request
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> T postForObjectNative(String url, Object request, Class<T> responseType,
            Object... uriVariables) throws RestClientException {
        checkActive();
        return super.postForObject(url, request, responseType, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> T postForObject(String service, Object request, Class<T> responseType,
            Map<String, ?> uriVariables) throws RestClientException {
        checkActive();
        return super.postForObject(provideUrl(service), request, responseType, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> T postForObject(URI service, Object request, Class<T> responseType)
            throws RestClientException {
        checkActive();
        return super.postForObject(provideUrl(service), request, responseType);
    }

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> postForEntity(String service, Object request,
            Class<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.postForEntity(provideUrl(service), request, responseType, uriVariables);
    }

    /**
     * @param <T>
     * @param url
     * @param request
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> ResponseEntity<T> postForEntityNative(String url, Object request,
            Class<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.postForEntity(url, request, responseType, uriVariables);
    }

    /**
     * @param <T>
     * @param url
     * @param queryParams
     * @param request
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> ResponseEntity<T> postForEntityNative(String url, Map<String, ?> queryParams, Object request,
            Class<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return execute(url, queryParams, HttpMethod.POST, httpEntityCallback(request, responseType), responseEntityExtractor(responseType), uriVariables);
    }

    /**
     * @param url
     * @param request
     * @param consumer
     * @param uriVariables
     * @throws RestClientException
     */
    public void postForConsumerNative(String url, Object request,
            ConsumerIOException<ClientHttpResponse> consumer, Object... uriVariables) throws RestClientException {
        checkActive();
        super.execute(url, HttpMethod.POST, httpEntityCallback(request), new ConsumerResponseExtractor(consumer), uriVariables);
    }

    /**
     * @param <T>
     * @param service
     * @param request
     * @param responseType
     * @param uriVariables
     * @return
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public <T> ResponseEntity<T> postForEntityAsResponse(String service, Object request,
            Class<T> responseType, Object... uriVariables) {
        try {
            return postForEntity(service, getObjectRequest(request), responseType, uriVariables);
        } catch (RestClientException e) {
            return (ResponseEntity) ClientHttpUtils.buildResponse(e);
        }
    }

    /**
     * @param service
     * @param request
     * @param response
     * @param uriVariables
     */
    public void postForHttpServletResponse(String service, HttpServletRequest request,
            HttpServletResponse response, Object... uriVariables) {
        checkActive();
        try {
            super.execute(provideUrl(service), HttpMethod.POST, new HttpServletRequestCallback(request), new HttpServletResponseResponseExtractor(response), uriVariables);
        } catch (RestClientException e) {
            ClientHttpUtils.buildResponse(e, response);
        }
    }

    /**
     * @param service
     * @param request
     * @param response
     * @param uriVariables
     */
    public void postForHttpServletResponse(String service, Object request,
            HttpServletResponse response, Object... uriVariables) {
        checkActive();
        try {
            super.execute(provideUrl(service), HttpMethod.POST, httpEntityCallback(request), new HttpServletResponseResponseExtractor(response), uriVariables);
        } catch (RestClientException e) {
            ClientHttpUtils.buildResponse(e, response);
        }
    }

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> postForEntity(String service, Object request,
            Class<T> responseType, Map<String, ?> uriVariables) throws RestClientException {
        checkActive();
        return super.postForEntity(provideUrl(service), request, responseType, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> postForEntity(URI service, Object request, Class<T> responseType)
            throws RestClientException {
        checkActive();
        return super.postForEntity(provideUrl(service), request, responseType);
    }


    // PUT

    /**
     *
     */
    @Override
    public void put(String service, Object request, Object... uriVariables)
            throws RestClientException {
        checkActive();
        super.put(provideUrl(service), request, uriVariables);
    }

    /**
     * @param service
     * @param queryParams
     * @param request
     * @param uriVariables
     * @throws RestClientException
     */
    public void put(String service, Map<String, ?> queryParams, Object request, Object... uriVariables) throws RestClientException {
        checkActive();
        execute(provideUrl(service), queryParams, HttpMethod.PUT, httpEntityCallback(request), null, uriVariables);
    }

    /**
     * @param <T>
     * @param service
     * @param request
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> T putForObject(String service, Object request, Class<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.execute(provideUrl(service), HttpMethod.PUT, httpEntityCallback(request, responseType), responseObjectExtractor(responseType), uriVariables);
    }

    /**
     * @param <T>
     * @param service
     * @param request
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> ResponseEntity<T> putForEntity(String service, Object request, Class<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.execute(provideUrl(service), HttpMethod.PUT, httpEntityCallback(request, responseType), responseEntityExtractor(responseType), uriVariables);
    }

    /**
     *
     */
    @Override
    public void put(String service, Object request, Map<String, ?> uriVariables)
            throws RestClientException {
        checkActive();
        super.put(provideUrl(service), request, uriVariables);
    }

    /**
     *
     */
    @Override
    public void put(URI service, Object request) throws RestClientException {
        checkActive();
        super.put(provideUrl(service), request);
    }

    /**
     * @param service
     * @param request
     * @param response
     * @param uriVariables
     */
    public void putForHttpServletResponse(String service, HttpServletRequest request, HttpServletResponse response, Object... uriVariables) {
        checkActive();
        try {
            super.execute(provideUrl(service), HttpMethod.PUT, new HttpServletRequestCallback(request), new HttpServletResponseResponseExtractor(response), uriVariables);
        } catch (RestClientException e) {
            ClientHttpUtils.buildResponse(e, response);
        }
    }


    // PATCH

    /**
     * @param service
     * @param request
     * @param uriVariables
     * @throws RestClientException
     */
    public void patch(String service, Object request, Object... uriVariables)
            throws RestClientException {
        checkActive();
        super.execute(provideUrl(service), HttpMethod.PATCH, httpEntityCallback(request), null, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> T patchForObject(String service, Object request, Class<T> responseType,
            Object... uriVariables) throws RestClientException {
        checkActive();
        return super.patchForObject(provideUrl(service), request, responseType, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> T patchForObject(String service, Object request, Class<T> responseType,
            Map<String, ?> uriVariables) throws RestClientException {
        checkActive();
        return super.patchForObject(provideUrl(service), request, responseType, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> T patchForObject(URI service, Object request, Class<T> responseType)
            throws RestClientException {
        checkActive();
        return super.patchForObject(provideUrl(service), request, responseType);
    }


    // DELETE

    /**
     * @param <T>
     * @param service
     * @param request
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> T delete(String service, Object request, Class<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.execute(provideUrl(service), HttpMethod.DELETE, httpEntityCallback(request, responseType), responseObjectExtractor(responseType), uriVariables);
    }

    /**
     * @param service
     * @param request
     * @param uriVariables
     * @throws RestClientException
     */
    public void deleteWithBody(String service, Object request, Object... uriVariables) throws RestClientException {
        checkActive();
        super.execute(provideUrl(service), HttpMethod.DELETE, httpEntityCallback(request), null, uriVariables);
    }

    /**
     *
     */
    @Override
    public void delete(String service, Object... uriVariables) throws RestClientException {
        checkActive();
        super.delete(provideUrl(service), uriVariables);
    }

    /**
     * @param service
     * @param uriVariables
     * @return
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public ResponseEntity<Void> deleteAsResponse(String service, Object... uriVariables) {
        try {
            delete(service, uriVariables);
            return ResponseEntity.noContent().build();
        } catch (RestClientException e) {
            return (ResponseEntity) ClientHttpUtils.buildResponse(e);
        }
    }

    /**
     * @param service
     * @param response
     * @param uriVariables
     */
    public void deleteForHttpServletResponse(String service, HttpServletResponse response, Object... uriVariables) {
        checkActive();
        try {
            super.execute(provideUrl(service), HttpMethod.DELETE, super.acceptHeaderRequestCallback(Object.class), new HttpServletResponseResponseExtractor(response), uriVariables);
        } catch (RestClientException e) {
            ClientHttpUtils.buildResponse(e, response);
        }
    }

    /**
     *
     */
    @Override
    public void delete(String service, Map<String, ?> uriVariables) throws RestClientException {
        checkActive();
        super.delete(provideUrl(service), uriVariables);
    }

    /**
     *
     */
    @Override
    public void delete(URI service) throws RestClientException {
        checkActive();
        super.delete(provideUrl(service));
    }


    // OPTIONS

    /**
     *
     */
    @Override
    public Set<HttpMethod> optionsForAllow(String service, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.optionsForAllow(provideUrl(service), uriVariables);
    }

    /**
     *
     */
    @Override
    public Set<HttpMethod> optionsForAllow(String service, Map<String, ?> uriVariables) throws RestClientException {
        checkActive();
        return super.optionsForAllow(provideUrl(service), uriVariables);
    }

    /**
     *
     */
    @Override
    public Set<HttpMethod> optionsForAllow(URI service) throws RestClientException {
        checkActive();
        return super.optionsForAllow(provideUrl(service));
    }


    // exchange

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> exchange(String service, HttpMethod method,
            HttpEntity<?> requestEntity, Class<T> responseType, Object... uriVariables)
                    throws RestClientException {
        checkActive();
        return super.exchange(provideUrl(service), method, requestEntity, responseType, uriVariables);
    }

    /**
     * @param <T>
     * @param service
     * @param queryParams
     * @param method
     * @param requestEntity
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> ResponseEntity<T> exchange(String service, Map<String, ?> queryParams, HttpMethod method,
            HttpEntity<?> requestEntity, Class<T> responseType, Object... uriVariables)
                    throws RestClientException {
        checkActive();
        return execute(provideUrl(service), queryParams, method, httpEntityCallback(requestEntity, responseType), responseEntityExtractor(responseType), uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> exchange(String service, HttpMethod method,
            HttpEntity<?> requestEntity, Class<T> responseType, Map<String, ?> uriVariables)
                    throws RestClientException {
        checkActive();
        return super.exchange(provideUrl(service), method, requestEntity, responseType, uriVariables);
    }

    /**
     * @param <T>
     * @param service
     * @param queryParams
     * @param method
     * @param requestEntity
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> ResponseEntity<T> exchange(String service, Map<String, ?> queryParams, HttpMethod method,
            HttpEntity<?> requestEntity, Class<T> responseType, Map<String, ?> uriVariables)
                    throws RestClientException {
        checkActive();
        return execute(provideUrl(service), queryParams, method, httpEntityCallback(requestEntity, responseType), responseEntityExtractor(responseType), uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> exchange(URI service, HttpMethod method, HttpEntity<?> requestEntity,
            Class<T> responseType) throws RestClientException {
        checkActive();
        return super.exchange(provideUrl(service), method, requestEntity, responseType);
    }

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> exchange(String service, HttpMethod method, HttpEntity<?> requestEntity,
            ParameterizedTypeReference<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.exchange(provideUrl(service), method, requestEntity, responseType, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> exchange(String service, HttpMethod method, HttpEntity<?> requestEntity,
            ParameterizedTypeReference<T> responseType, Map<String, ?> uriVariables) throws RestClientException {
        checkActive();
        return super.exchange(provideUrl(service), method, requestEntity, responseType, uriVariables);
    }

    /**
     *
     */
    @Override
    public <T> ResponseEntity<T> exchange(URI service, HttpMethod method, HttpEntity<?> requestEntity,
            ParameterizedTypeReference<T> responseType) throws RestClientException {
        checkActive();
        return super.exchange(provideUrl(service), method, requestEntity, responseType);
    }

    /**
     * @param <T>
     * @param url
     * @param method
     * @param requestEntity
     * @param responseType
     * @return
     * @throws RestClientException
     */
    public <T> ResponseEntity<T> exchangeNative(URI url, HttpMethod method,
            HttpEntity<?> requestEntity, Class<T> responseType) throws RestClientException {
        checkActive();
        return super.execute(url, method, httpEntityCallback(requestEntity, responseType), responseEntityExtractor(responseType));
    }

    /**
     * @param <T>
     * @param url
     * @param method
     * @param requestEntity
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> ResponseEntity<T> exchangeNative(String url, HttpMethod method,
            HttpEntity<?> requestEntity, Class<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.exchange(url, method, requestEntity, responseType, uriVariables);
    }

    /**
     * @param <T>
     * @param url
     * @param queryParams
     * @param method
     * @param requestEntity
     * @param responseType
     * @param uriVariables
     * @return
     * @throws RestClientException
     */
    public <T> ResponseEntity<T> exchangeNative(String url, Map<String, ?> queryParams, HttpMethod method,
            HttpEntity<?> requestEntity, Class<T> responseType, Object... uriVariables) throws RestClientException {
        checkActive();
        return super.execute(uri(url, queryParams, uriVariables), method, httpEntityCallback(requestEntity, responseType), responseEntityExtractor(responseType));
    }

    private <T> T execute(String url, Map<String, ?> queryParams, HttpMethod method, RequestCallback requestCallback,
            ResponseExtractor<T> responseExtractor, Object... uriVariables) throws RestClientException {
        return doExecute(uri(url, queryParams, uriVariables), method, requestCallback, responseExtractor);
    }

    private <T> T execute(String url, Map<String, ?> queryParams, HttpMethod method, RequestCallback requestCallback,
            ResponseExtractor<T> responseExtractor, Map<String, ?> uriVariables)
                    throws RestClientException {
        return doExecute(uri(url, queryParams, uriVariables), method, requestCallback, responseExtractor);
    }

    @Override
    protected <T> T doExecute(URI url, HttpMethod method, RequestCallback requestCallback,
            ResponseExtractor<T> responseExtractor) throws RestClientException {
        return this.loadBalancer != null && this.loadBalancer.hasFailOver() ? doFailOverExecute(url, method, requestCallback, responseExtractor, 0, 0)
                : super.doExecute(url, method, requestCallback, responseExtractor);
    }

    private <T> T doFailOverExecute(URI url, HttpMethod method, RequestCallback requestCallback,
            ResponseExtractor<T> responseExtractor, int nbFail, int nbRetry) throws RestClientException {
        try {
            T v = super.doExecute(url, method, requestCallback, responseExtractor);
            loadBalancer.ok(url);
            return v;
        } catch (RestClientException e) {
            if (loadBalancer == null || !loadBalancer.hasFailOver()) {
                throw e;
            }
            return catchError(url, method, requestCallback, responseExtractor,
                    new Retriable(loadBalancer.isFail(e), loadBalancer.isRetry(e), nbFail, nbRetry, e)
            );
        }
    }

    private <T> T catchError(URI url, HttpMethod method, RequestCallback requestCallback,
            ResponseExtractor<T> responseExtractor, Retriable retriable) {
        if (!retriable.isFail() && !retriable.isRetry()) {
            throw retriable.getException();
        }
        if (retriable.isFail()) {
            String baseUrl = loadBalancer.fail(url, retriable.getException());
            if (StringUtils.hasLength(baseUrl)) {
                url = URI.create(url.toString().replaceFirst(baseUrl, this.getUrl()));
            }
        }
        retriable.check(loadBalancer.getFailOver().getFailMaxAttempt(), loadBalancer.getFailOver().getRetryMaxAttempt());
        return doFailOverExecute(url, method, requestCallback, responseExtractor, retriable.getNbFail(), retriable.getNbRetry());
    }

    private final URI uri(String url, Map<String, ?> queryParams, Map<String, ?> uriVariables) {
        return URI.create(getUriTemplateHandler().expand(url, uriVariables).toString() + QueryParamsUtils.build(queryParams, queryParamsListMode));
    }

    private final URI uri(String url, Map<String, ?> queryParams, Object... uriVariables) {
        return URI.create(getUriTemplateHandler().expand(url, uriVariables).toString() + QueryParamsUtils.build(queryParams, queryParamsListMode));
    }

    private <T> ResponseExtractor<T> responseObjectExtractor(Type responseType) {
        return new HttpMessageConverterExtractor<>(responseType, getMessageConverters());
    }

    private static final Object getObjectRequest(Object request) {
        if (request == null || request instanceof byte[] || request instanceof InputStream) {
            return new HttpEntity<>(request, HEADERS_DEFAULT);
        }
        return request;
    }

}
