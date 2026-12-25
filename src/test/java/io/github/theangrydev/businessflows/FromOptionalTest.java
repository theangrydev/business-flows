/*
 * Copyright 2016-2017 Liam Williams <liam.williams@zoho.com>.
 *
 * This file is part of business-flows.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *  http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.theangrydev.businessflows;

import org.junit.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

public class FromOptionalTest {

    @Test
    public void aFullOptionalIsHappy() {
        HappyPath<String, String> flow = HappyPath.fromOptional(Optional.of("happy"), () -> {throw new IllegalStateException("Not needed");});

        assertThat(flow.getHappy()).isEqualTo("happy");
    }

    @Test
    public void anEmptyOptionalIsSad() {
        HappyPath<String, String> flow = HappyPath.fromOptional(Optional.empty(), () -> "sad");

        assertThat(flow.getSad()).isEqualTo("sad");
    }

    @Test
    public void anExceptionWhileProducingTheSadObjectIsATechnicalFailure() {
        Exception exception = new Exception();
        HappyPath<String, String> flow = HappyPath.fromOptional(Optional.empty(), () -> {throw exception;});

        assertThat(flow.getTechnicalFailure()).isSameAs(exception);
    }

    @Test
    @SuppressWarnings("NullOptional") // Code that should return an Optional might return null
    public void aNullOptionalIsATechnicalFailure() {
        HappyPath<String, String> flow = HappyPath.fromOptional(null, () -> "sad");

        assertThat(flow.getTechnicalFailure())
                .isInstanceOf(NullPointerException.class)
                .hasMessage("The optional given to 'fromOptional' is null");
    }
}
