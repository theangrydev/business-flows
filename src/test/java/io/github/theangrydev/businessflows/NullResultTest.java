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
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A step that returns null is a technical failure at that step, and the message says which step it was.
 */
@RunWith(Parameterized.class)
public class NullResultTest {

    private static final Validator<String, String> PASSES = happy -> PotentialFailure.success();
    private static final Validator<String, String> FAILS = happy -> PotentialFailure.failure("invalid");
    private static final Validator<String, String> RETURNS_NULL = happy -> null;

    private final String culprit;
    private final Supplier<BusinessFlow<?, ?>> flow;

    public NullResultTest(String culprit, Supplier<BusinessFlow<?, ?>> flow) {
        this.culprit = culprit;
        this.flow = flow;
    }

    @Parameters(name = "{index}: {0}")
    public static Collection<Object[]> steps() {
        return Arrays.asList(
                step("The attempt given to 'happyPathAttempt'", () -> HappyPath.<String, String>happyPathAttempt(() -> null)),
                step("The attempt given to 'happyAttempt'", () -> HappyPath.<String, String>happyAttempt(() -> null)),
                step("The failure mapping given to 'happyAttempt'", () -> HappyPath.<String, String>happyAttempt(() -> {throw new Exception();}, e -> null)),

                step("The attempt given to 'fromOptional'", () -> HappyPath.<String, String>fromOptional(Optional.empty(), () -> null)),
                step("The combiner given to 'combine'", () -> HappyPath.combine(happy(), happy(), (first, second) -> null)),

                step("The reason given to 'ensure'", () -> happy().ensure(happy -> false, happy -> null)),
                step("The recovery given to 'recover'", () -> technicalFailure().recover(Exception.class, e -> null)),
                step("The mapping given to 'mapToSadPath'", () -> technicalFailure().mapToSadPath(Exception.class, e -> null)),

                step("The action given to 'then'", () -> happy().then(happy -> null)),
                step("The mapping given to 'map'", () -> happy().map(happy -> null)),
                step("The action given to 'attempt'", () -> happy().attempt(happy -> null)),
                step("The action given to 'attempt'", () -> happy().attemptAll(HappyPath.actions(PASSES, RETURNS_NULL))),

                step("The action given to 'then'", () -> sad().then(sad -> null)),
                step("The mapping given to 'map'", () -> sad().map(sad -> null)),
                step("The recovery given to 'recover'", () -> sad().recover(sad -> null)),
                step("The recovery given to 'recover'", () -> sad().recover(() -> null)),

                step("The action given to 'then'", () -> technicalFailure().then(e -> null)),
                step("The mapping given to 'map'", () -> technicalFailure().map(e -> null)),
                step("The recovery given to 'recover'", () -> technicalFailure().recover(e -> null)),
                step("The recovery given to 'recover'", () -> technicalFailure().recover(() -> null)),
                step("The mapping given to 'mapToSadPath'", () -> technicalFailure().mapToSadPath(e -> null)),
                step("The mapping given to 'mapToSadPath'", () -> technicalFailure().mapToSadPath(() -> null)),

                step("A validator", () -> ValidationPath.validateAll("happy", Arrays.asList(PASSES, RETURNS_NULL))),
                step("The mapping of the validation failures", () -> ValidationPath.<String, String, String>validateAllInto("happy", failures -> null, Arrays.asList(PASSES, FAILS)))
        );
    }

    private static Object[] step(String culprit, Supplier<BusinessFlow<?, ?>> flow) {
        return new Object[]{culprit, flow};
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

    @Test
    public void aNullResultIsATechnicalFailureAtThatStep() {
        BusinessFlow<?, ?> result = flow.get();

        assertThat(result.isHappy()).isFalse();
        assertThat(result.isSad()).isFalse();
        assertThat(result.getTechnicalFailure())
                .isInstanceOf(NullPointerException.class)
                .hasMessage(culprit + " returned null");
    }
}
