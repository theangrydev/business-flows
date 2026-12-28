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

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * When the code that handles a technical failure goes wrong too, the flow ends with the new exception. The first one is
 * usually the reason for all of it, so it is kept as a suppressed exception of the new one.
 */
public class LostExceptionTest {

    private final IOException first = new IOException("first");
    private final IllegalStateException second = new IllegalStateException("second");

    @Test
    public void failureMappingOfHappyAttempt() {
        assertFirstIsKept(HappyPath.happyAttempt(() -> {throw first;}, failure -> {throw second;}));
    }

    @Test
    public void failureMappingOfHappyAttemptThatReturnsNull() {
        BusinessFlow<String, String> flow = HappyPath.happyAttempt(() -> {throw first;}, failure -> null);

        assertThat(flow.getTechnicalFailure()).isInstanceOf(NullPointerException.class).hasSuppressedException(first);
    }

    @Test
    public void thenOfATechnicalFailure() {
        assertFirstIsKept(broken().then(failure -> {throw second;}));
    }

    @Test
    public void mapOfATechnicalFailure() {
        assertFirstIsKept(broken().map(failure -> {throw second;}));
    }

    @Test
    public void recoverFromATechnicalFailure() {
        Attempt<String> attempt = () -> {throw second;};

        assertFirstIsKept(broken().recover(failure -> {throw second;}));
        assertFirstIsKept(broken().recover(attempt));
        assertFirstIsKept(broken().recover(IOException.class, failure -> {throw second;}));
    }

    @Test
    public void mapATechnicalFailureToASadPath() {
        Attempt<String> attempt = () -> {throw second;};

        assertFirstIsKept(broken().mapToSadPath(failure -> {throw second;}));
        assertFirstIsKept(broken().mapToSadPath(attempt));
        assertFirstIsKept(broken().mapToSadPath(IOException.class, failure -> {throw second;}));
    }

    @Test
    public void peekAtATechnicalFailure() {
        assertFirstIsKept(broken().peek(failure -> {throw second;}));
    }

    @Test
    public void anExceptionThatAlreadyHasTheFirstOneAsItsCauseIsLeftAlone() {
        IllegalStateException wrapped = new IllegalStateException("wrapped", new RuntimeException("in between", first));

        TechnicalFailure<String, String> flow = broken().map(failure -> {throw wrapped;});

        assertThat(flow.getTechnicalFailure()).isSameAs(wrapped);
        assertThat(wrapped.getSuppressed()).isEmpty();
    }

    @Test
    public void anExceptionThatIsThrownAgainIsLeftAlone() {
        TechnicalFailure<String, String> flow = broken().peek(failure -> {throw failure;});

        assertThat(flow.getTechnicalFailure()).isSameAs(first);
        assertThat(first.getSuppressed()).isEmpty();
    }

    @Test
    public void anExceptionIsOnlyAddedOnce() {
        assertFirstIsKept(broken().peek(failure -> {throw second;}));
        assertFirstIsKept(broken().peek(failure -> {throw second;}));
    }

    @Test
    public void twoExceptionsThatCauseEachOtherDoNotGoRoundForever() {
        IllegalStateException one = new IllegalStateException("one");
        IllegalStateException two = new IllegalStateException("two", one);
        one.initCause(two);

        TechnicalFailure<String, String> flow = broken().peek(failure -> {throw two;});

        assertThat(flow.getTechnicalFailure()).isSameAs(two).hasSuppressedException(first);
    }

    @Test
    public void theCauseThatIsThrownOnItsOwnIsLeftAlone() {
        Exception wrapped = new Exception("wrapped", first);

        TechnicalFailure<String, String> flow = TechnicalFailure.<String, String>technicalFailure(wrapped).peek(failure -> {throw first;});

        assertThat(flow.getTechnicalFailure()).isSameAs(first).hasNoSuppressedExceptions();
    }

    @Test
    public void anExceptionThatIsThrownAgainAndAgainStopsAtAHundredOthers() {
        for (int time = 0; time < 1_000; time++) {
            HappyPath<String, String> flow = HappyPath.<String, String>happyAttempt(() -> {throw new IOException("another");})
                    .ifTechnicalFailure().recover(failure -> {throw second;});
            assertThat(flow.getTechnicalFailure()).isSameAs(second);
        }

        assertThat(second.getSuppressed()).hasSize(100);
    }

    @Test
    public void aTechnicalFailureWithNoExceptionHasNothingToKeep() {
        TechnicalFailure<String, String> flow = TechnicalFailure.<String, String>technicalFailure(null).peek(failure -> {throw second;});

        assertThat(flow.getTechnicalFailure()).isSameAs(second).hasNoSuppressedExceptions();
    }

    @Test
    public void aRecoveryInALoopKeepsAHundredExceptionsAtMostAndThenStartsAgain() {
        assertThat(exceptionsKeptAfterAttempts(99)).isEqualTo(99);
        assertThat(exceptionsKeptAfterAttempts(100)).isEqualTo(100);
        assertThat(exceptionsKeptAfterAttempts(101)).isEqualTo(1);
        assertThat(exceptionsKeptAfterAttempts(50_000)).isEqualTo(100);
    }

    private static int exceptionsKeptAfterAttempts(int attempts) {
        BusinessFlow<String, String> flow = HappyPath.happyAttempt(() -> {throw new IOException("attempt 1");});
        for (int attempt = 2; attempt <= attempts; attempt++) {
            String message = "attempt " + attempt;
            flow = flow.ifTechnicalFailure().recover(failure -> {throw new IOException(message);});
        }
        int kept = 1;
        Throwable exception = flow.getTechnicalFailure();
        while (exception.getSuppressed().length > 0) {
            exception = exception.getSuppressed()[0];
            kept++;
        }
        return kept;
    }

    private TechnicalFailure<String, String> broken() {
        return TechnicalFailure.technicalFailure(first);
    }

    private void assertFirstIsKept(BusinessFlow<String, String> flow) {
        assertThat(flow.getTechnicalFailure()).isSameAs(second);
        assertThat(second.getSuppressed()).containsExactly(first);
    }
}
