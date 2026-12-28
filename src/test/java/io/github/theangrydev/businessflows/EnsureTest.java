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

import java.util.Set;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

public class EnsureTest {

    @Test
    public void aConditionThatIsTrueStaysHappy() {
        HappyPath<Integer, String> flow = age(18).ensure(age -> age >= 18, age -> age + " is too young");

        assertThat(flow.getHappy()).isEqualTo(18);
    }

    @Test
    public void aConditionThatIsNotTrueIsSadWithTheReason() {
        HappyPath<Integer, String> flow = age(17).ensure(age -> age >= 18, age -> age + " is too young");

        assertThat(flow.getSad()).isEqualTo("17 is too young");
    }

    @Test
    public void onlyTheFirstReasonIsGiven() {
        HappyPath<Integer, String> flow = age(17).ensure(age -> age >= 18, age -> "first").ensure(age -> age >= 21, age -> "second");

        assertThat(flow.getSad()).isEqualTo("first");
    }

    @Test
    public void anExceptionInTheConditionIsATechnicalFailure() {
        IllegalStateException exception = new IllegalStateException();
        HappyPath<Integer, String> flow = age(18).ensure(age -> {throw exception;}, age -> "sad");

        assertThat(flow.getTechnicalFailure()).isSameAs(exception);
    }

    @Test
    public void theConditionCanBeAboutASuperType() {
        Predicate<Object> isKnown = Set.of(18, 21)::contains;

        assertThat(age(18).ensure(isKnown, age -> "unknown").getHappy()).isEqualTo(18);
        assertThat(age(19).ensure(isKnown, age -> "unknown").getSad()).isEqualTo("unknown");
    }

    private static HappyPath<Integer, String> age(int age) {
        return HappyPath.happyPath(age);
    }
}
