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

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Consuming a flow without saying what to do with a technical failure.
 */
public class ConsumeTest {

    private final Exception failure = new Exception("failure");
    private final AtomicReference<Object> consumed = new AtomicReference<>();

    @Test
    public void aHappyFlowIsConsumed() {
        HappyPath.<String, Integer>happyPath("happy").consume(consumed::set, sad -> {throw failure;});

        assertThat(consumed.get()).isEqualTo("happy");
    }

    @Test
    public void aSadFlowIsConsumed() {
        HappyPath.<String, Integer>sadPath(404).consume(happy -> {throw failure;}, consumed::set);

        assertThat(consumed.get()).isEqualTo(404);
    }

    @Test
    public void aTechnicalFailureIsThrown() {
        assertThatThrownBy(() -> HappyPath.<String, Integer>technicalFailure(failure).consume(consumed::set, consumed::set))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageStartingWith("Exception caught when consuming. Business case is: 'Technical Failure: java.lang.Exception: failure")
                .hasCause(failure);
        assertThat(consumed.get()).isNull();
    }

    @Test
    public void aFailureDuringTheConsumeIsThrown() {
        assertThatThrownBy(() -> HappyPath.<String, Integer>happyPath("happy").consume(happy -> {throw failure;}, consumed::set))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Exception caught when consuming. Business case is: 'Happy: happy'.")
                .hasCause(failure);
    }
}
