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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class TechnicalFailureCaseTest {

    private final Exception technicalFailure = new Exception("technical failure");
    private final TechnicalFailureCase<?, Sad> technicalFailureCase = new TechnicalFailureCase<>(technicalFailure);

    private class Sad {

    }

    @Test
    public void isPotentialFailure() {
        Sad mappedSad = new Sad();
        assertThat(technicalFailureCase.toPotentialFailure(e -> mappedSad).toHappyPath(null).ifSad().get()).isEqualTo(mappedSad);
    }

    @Test
    public void toStringIsStackTrace() {
        assertThat(technicalFailureCase.toString()).startsWith("Technical Failure: java.lang.Exception: technical failure" + System.lineSeparator() +
                "\tat io.github.theangrydev.businessflows.TechnicalFailureCaseTest.<init>(TechnicalFailureCaseTest.java:27");
    }

    @Test
    public void joinsSad() {
        String join = technicalFailureCase.join(null, null, Object::toString);

        assertThat(join).isEqualTo(technicalFailure.toString());
    }

    @Test
    public void joinsHappyWithoutTechnicalFailureArgument() throws Exception {
        assertThatThrownBy(() -> technicalFailureCase.joinOrThrow(null, null)).isEqualTo(technicalFailure);
    }

    @Test
    public void joiningWithoutTechnicalFailureArgumentThrowsAnIllegalStateException() {
        assertThatThrownBy(() -> technicalFailureCase.join(null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageStartingWith("Exception caught when joining. Business case is: 'Technical Failure: java.lang.Exception: technical failure")
                .hasCause(technicalFailure);
    }

    @Test
    public void onlyAnInterruptedExceptionInterruptsTheThread() {
        assertThat(TechnicalFailureCase.caught(technicalFailure)).isSameAs(technicalFailure);
        assertThat(Thread.interrupted()).isFalse();
    }

    @Test
    public void lookingAtAnInterruptedExceptionThatWasCaughtBeforeDoesNotInterruptTheThread() {
        TechnicalFailureCase<?, Sad> caughtBefore = new TechnicalFailureCase<>(new InterruptedException());

        caughtBefore.join(null, null, Object::toString);
        assertThat(Thread.interrupted()).isFalse();

        assertThatThrownBy(() -> caughtBefore.join(null, null)).isInstanceOf(IllegalStateException.class);
        assertThat(Thread.interrupted()).isFalse();
    }
}
