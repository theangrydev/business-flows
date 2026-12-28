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

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.Test;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Asking a flow for something that is not present is an {@link IllegalStateException}. If the reason is a technical
 * failure, then that is the cause of it.
 */
public class NotPresentTest {

    private final IOException reason = new IOException("connection reset");

    @Test
    public void theTechnicalFailureIsTheCause() {
        assertReasonIsTheCause(HappyPath.<String, String>technicalFailure(reason)::getHappy);
        assertReasonIsTheCause(HappyPath.<String, String>technicalFailure(reason)::getSad);
        assertReasonIsTheCause(HappyPath.<String, String>technicalFailure(reason)::get);
        assertReasonIsTheCause(SadPath.<String, String>technicalFailure(reason)::get);
        assertReasonIsTheCause(TechnicalFailure.<String, String>technicalFailure(reason)::getHappy);
        assertReasonIsTheCause(TechnicalFailure.<String, String>technicalFailure(reason)::getSad);
        assertReasonIsTheCause(ValidationPath.<String, String, String>technicalFailure(reason)::getHappy);
    }

    @Test
    public void theTechnicalFailureItselfIsPresent() {
        assertThat(HappyPath.<String, String>technicalFailure(reason).getTechnicalFailure()).isSameAs(reason);
        assertThat(TechnicalFailure.<String, String>technicalFailure(reason).get()).isSameAs(reason);
    }

    @Test
    public void otherEndingsHaveNoCause() {
        assertThatThrownBy(HappyPath.<String, String>sadPath("sad")::getHappy).isInstanceOf(IllegalStateException.class).hasNoCause();
        assertThatThrownBy(HappyPath.<String, String>happyPath("happy")::getSad).isInstanceOf(IllegalStateException.class).hasNoCause();
    }

    private void assertReasonIsTheCause(ThrowingCallable get) {
        assertThatThrownBy(get)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageStartingWith("Not present. This is: 'Technical Failure: java.io.IOException: connection reset")
                .cause().isSameAs(reason);
    }
}
