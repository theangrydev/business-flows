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

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Code that throws an {@link InterruptedException} has cleared the thread's interrupt flag. A step that catches one
 * has to set the flag again, or the code further up never finds out that it was asked to stop.
 */
@RunWith(Parameterized.class)
public class InterruptTest {

    private static final Validator<String, String> FAILS = happy -> PotentialFailure.failure("invalid");
    private static final Validator<String, String> IS_INTERRUPTED = happy -> {throw new InterruptedException();};

    private final Runnable step;

    public InterruptTest(String name, Runnable step) {
        this.step = step;
    }

    @Parameters(name = "{index}: {0}")
    public static Collection<Object[]> steps() {
        return Arrays.asList(
                step("happyPathAttempt", () -> HappyPath.<String, String>happyPathAttempt(() -> {throw new InterruptedException();})),
                step("happyAttempt", () -> HappyPath.<String, String>happyAttempt(() -> {throw new InterruptedException();})),
                step("happyAttempt with a failure mapping", () -> HappyPath.<String, String>happyAttempt(() -> {throw new InterruptedException();}, e -> "sad")),
                step("the failure mapping of happyAttempt", () -> HappyPath.<String, String>happyAttempt(() -> {throw new Exception();}, e -> {throw new InterruptedException();})),

                step("fromOptional", () -> HappyPath.<String, String>fromOptional(Optional.empty(), () -> {throw new InterruptedException();})),
                step("combine", () -> HappyPath.combine(happy(), happy(), (first, second) -> {throw new InterruptedException();})),
                step("the reason of ensure", () -> happy().ensure(happy -> false, happy -> {throw new InterruptedException();})),
                step("recover from a type", () -> technicalFailure().recover(Exception.class, e -> {throw new InterruptedException();})),
                step("mapToSadPath from a type", () -> technicalFailure().mapToSadPath(Exception.class, e -> {throw new InterruptedException();})),

                step("happy then", () -> happy().then(happy -> {throw new InterruptedException();})),
                step("happy map", () -> happy().map(happy -> {throw new InterruptedException();})),
                step("happy peek", () -> happy().peek(happy -> {throw new InterruptedException();})),
                step("happy attempt", () -> happy().attempt(happy -> {throw new InterruptedException();})),
                step("happy attemptAll", () -> happy().attemptAll(HappyPath.actions(IS_INTERRUPTED))),
                step("happy join", () -> happy().join(happy -> {throw new InterruptedException();}, sad -> "sad", e -> "technical failure")),
                step("happy join that throws", () -> assertThatThrownBy(() -> happy().join(happy -> {throw new InterruptedException();}, sad -> "sad")).isInstanceOf(IllegalStateException.class)),
                step("happy consume",() -> happy().consume(happy -> {throw new InterruptedException();}, sad -> { }, e -> { })),

                step("sad then", () -> sad().then(sad -> {throw new InterruptedException();})),
                step("sad map", () -> sad().map(sad -> {throw new InterruptedException();})),
                step("sad recover with a mapping", () -> sad().recover(sad -> {throw new InterruptedException();})),
                step("sad recover with an attempt", () -> sad().recover(() -> {throw new InterruptedException();})),
                step("sad peek", () -> sad().peek(sad -> {throw new InterruptedException();})),
                step("sad join", () -> sad().join(happy -> "happy", sad -> {throw new InterruptedException();}, e -> "technical failure")),
                step("sad join that throws", () -> assertThatThrownBy(() -> sad().join(happy -> "happy", sad -> {throw new InterruptedException();})).isInstanceOf(IllegalStateException.class)),
                step("sad consume",() -> sad().consume(happy -> { }, sad -> {throw new InterruptedException();}, e -> { })),

                step("technical failure then", () -> technicalFailure().then(e -> {throw new InterruptedException();})),
                step("technical failure map", () -> technicalFailure().map(e -> {throw new InterruptedException();})),
                step("technical failure recover with a mapping", () -> technicalFailure().recover(e -> {throw new InterruptedException();})),
                step("technical failure recover with an attempt", () -> technicalFailure().recover(() -> {throw new InterruptedException();})),
                step("technical failure mapToSadPath with a mapping", () -> technicalFailure().mapToSadPath(e -> {throw new InterruptedException();})),
                step("technical failure mapToSadPath with an attempt", () -> technicalFailure().mapToSadPath(() -> {throw new InterruptedException();})),
                step("technical failure peek", () -> technicalFailure().peek(e -> {throw new InterruptedException();})),

                step("validator", () -> ValidationPath.validateAll("happy", Arrays.asList(IS_INTERRUPTED))),
                step("mapping of the validation failures", () -> ValidationPath.<String, String, String>validateAllInto("happy", failures -> {throw new InterruptedException();}, Arrays.asList(FAILS)))
        );
    }

    private static Object[] step(String name, Runnable step) {
        return new Object[]{name, step};
    }

    private static HappyPath<String, String> happy() {
        return HappyPath.happyPath("happy");
    }

    private static SadPath<String, String> sad() {
        return SadPath.sadPath("sad");
    }

    private static TechnicalFailure<String, String> technicalFailure() {
        return TechnicalFailure.technicalFailure(new Exception("original"));
    }

    @Before
    @After
    public void clearTheInterruptFlag() {
        Thread.interrupted();
    }

    @Test
    public void theThreadIsStillInterruptedAfterwards() {
        step.run();

        assertThat(Thread.interrupted()).isTrue();
    }
}
