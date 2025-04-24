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

package org.flcit.springboot.http.client.rest.domain;

import org.springframework.web.client.RestClientException;

/**
 * 
 * @since 
 * @author Florian Lestic
 */
public class Retriable {

    private final boolean fail;
    private final boolean retry;
    private final int nbFail;
    private final int nbRetry;
    private final RestClientException exception;

    /**
     * @param fail
     * @param retry
     * @param nbFail
     * @param nbRetry
     * @param exception
     */
    public Retriable(boolean fail, boolean retry, int nbFail, int nbRetry, RestClientException exception) {
        this.fail = fail;
        this.retry = retry;
        this.nbFail = fail ? nbFail + 1 : nbFail;
        this.nbRetry = retry ? nbRetry + 1 : nbRetry;
        this.exception = exception;
    }

    /**
     * @return
     */
    public boolean isFail() {
        return fail;
    }

    /**
     * @return
     */
    public boolean isRetry() {
        return retry;
    }

    /**
     * @return
     */
    public int getNbFail() {
        return nbFail;
    }

    /**
     * @return
     */
    public int getNbRetry() {
        return nbRetry;
    }

    /**
     * @return
     */
    public RestClientException getException() {
        return exception;
    }

    /**
     * @param failMaxAttempt
     * @param retryMaxAttempt
     */
    public void check(int failMaxAttempt, int retryMaxAttempt) {
        if (nbFail >= failMaxAttempt
                || nbRetry >= retryMaxAttempt) {
            throw exception;
        }
    }

}
