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

package org.flcit.springboot.http.client.rest.extractor;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResponseExtractor;

import org.flcit.springboot.http.client.core.util.ClientHttpUtils;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
public class HttpServletResponseResponseExtractor implements ResponseExtractor<Void> {

    private static final String[] HEADERS_TRANSFERT = new String[] {
            HttpHeaders.CONTENT_DISPOSITION,
            HttpHeaders.CONTENT_LANGUAGE
    };

    private final HttpServletResponse response;
    private final String[] headers;

    /**
     * @param response
     * @param headers
     */
    public HttpServletResponseResponseExtractor(HttpServletResponse response, String... headers) {
        this.response = response;
        this.headers = headers;
    }

    /**
     *
     */
    @Override
    public Void extractData(ClientHttpResponse response) throws IOException {
        ClientHttpUtils.buildResponse(response, this.response, StringUtils.concatenateStringArrays(headers, HEADERS_TRANSFERT));
        return null;
    }

}
