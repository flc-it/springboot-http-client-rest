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

package org.flcit.springboot.http.client.rest.converter;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;

import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.util.StreamUtils;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
public class InputStreamHttpMessageConverter implements HttpMessageConverter<InputStream> {

    private static final List<MediaType> MEDIA_TYPES_SUPPORTED = Collections.singletonList(MediaType.ALL);

    /**
     *
     */
    @Override
    public boolean canRead(Class<?> clazz, MediaType mediaType) {
        return InputStream.class.isAssignableFrom(clazz);
    }

    /**
     *
     */
    @Override
    public boolean canWrite(Class<?> clazz, MediaType mediaType) {
        return InputStream.class.isAssignableFrom(clazz);
    }

    /**
     *
     */
    @Override
    public List<MediaType> getSupportedMediaTypes() {
        return MEDIA_TYPES_SUPPORTED;
    }

    /**
     *
     */
    @Override
    public InputStream read(Class<? extends InputStream> clazz, HttpInputMessage inputMessage)
            throws IOException, HttpMessageNotReadableException {
        return inputMessage.getBody();
    }

    /**
     *
     */
    @Override
    public void write(InputStream t, MediaType contentType, HttpOutputMessage outputMessage)
            throws IOException, HttpMessageNotWritableException {
        StreamUtils.copy(t, outputMessage.getBody());
    }

}
