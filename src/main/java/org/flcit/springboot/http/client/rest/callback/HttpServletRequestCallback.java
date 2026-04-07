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

package org.flcit.springboot.http.client.rest.callback;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequest;
import org.springframework.web.client.RequestCallback;
import org.springframework.util.StreamUtils;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
public class HttpServletRequestCallback implements RequestCallback {

    private static final String[] HEADERS_TRANSFERT = new String[] { HttpHeaders.ACCEPT, HttpHeaders.ACCEPT_CHARSET, HttpHeaders.ACCEPT_LANGUAGE };
    private static final byte[] CRLF = new byte[] { 0x0D, 0x0A };
    private static final Charset CHARSET = StandardCharsets.UTF_8;
    private static final String CONTENT_ENCODING = "gzip";

    private final HttpServletRequest request;

    /**
     * @param request
     */
    public HttpServletRequestCallback(HttpServletRequest request) {
        this.request = request;
    }

    /**
     *
     */
    @Override
    public void doWithRequest(ClientHttpRequest request) throws IOException {
        final MediaType contentType = MediaType.valueOf(this.request.getContentType());
        request.getHeaders().setContentType(contentType);
        request.getHeaders().set(HttpHeaders.ACCEPT_ENCODING, CONTENT_ENCODING);
        for (String header: HEADERS_TRANSFERT) {
            String value = this.request.getHeader(header);
            if (value != null) {
                request.getHeaders().set(header, value);
            }
        }
        final OutputStream outputStream = request.getBody();
        if (MediaType.MULTIPART_FORM_DATA.getType().equals(contentType.getType())) {
            doWithMultipartRequest(outputStream, contentType);
        }
        else {
            StreamUtils.copy(this.request.getInputStream(), outputStream);
        }
    }

    private final void doWithMultipartRequest(final OutputStream outputStream, final MediaType requestContentType) throws IOException {
        final String boundary = "--" + requestContentType.getParameter("boundary");
        final String endBoundary = boundary + "--";
        try {
            for (Part part : this.request.getParts()) {
                StreamUtils.copy(boundary, CHARSET, outputStream);
                StreamUtils.copy(CRLF, outputStream);
                for (String name: part.getHeaderNames()) {
                    for (String value: part.getHeaders(name)) {
                        StreamUtils.copy(name + ": " + value, CHARSET, outputStream);
                        StreamUtils.copy(CRLF, outputStream);
                    }
                }
                StreamUtils.copy(CRLF, outputStream);
                StreamUtils.copy(part.getInputStream(), outputStream);
                StreamUtils.copy(CRLF, outputStream);
            }
            StreamUtils.copy(endBoundary, CHARSET, outputStream);
        } catch (ServletException e) { /* DO NOTHING */ }
    }

}
