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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class CombineTest {

    private final Exception first = new Exception("first");
    private final Exception second = new Exception("second");

    @Test
    public void happyFlowsOfDifferentTypesAreCombinedInOrder() {
        HappyPath<Integer, String> number = HappyPath.happyPath(1);
        HappyPath<String, String> text = HappyPath.happyPath("two");
        HappyPath<Character, String> character = HappyPath.happyPath('3');
        HappyPath<Long, String> big = HappyPath.happyPath(4L);
        HappyPath<Boolean, String> yes = HappyPath.happyPath(true);

        assertThat(HappyPath.combine(number, text, (a, b) -> a + " " + b).getHappy()).isEqualTo("1 two");
        assertThat(HappyPath.combine(number, text, character, (a, b, c) -> a + " " + b + " " + c).getHappy()).isEqualTo("1 two 3");
        assertThat(HappyPath.combine(number, text, character, big, (a, b, c, d) -> a + " " + b + " " + c + " " + d).getHappy()).isEqualTo("1 two 3 4");
        assertThat(HappyPath.combine(number, text, character, big, yes, (a, b, c, d, e) -> a + " " + b + " " + c + " " + d + " " + e).getHappy()).isEqualTo("1 two 3 4 true");
    }

    @Test
    public void everySadReasonIsKept() {
        assertThat(HappyPath.combine(sad("a"), sad("b"), (a, b) -> "").getSad()).containsExactly("a", "b");
        assertThat(HappyPath.combine(sad("a"), happy(), sad("c"), (a, b, c) -> "").getSad()).containsExactly("a", "c");
        assertThat(HappyPath.combine(sad("a"), sad("b"), sad("c"), sad("d"), (a, b, c, d) -> "").getSad()).containsExactly("a", "b", "c", "d");
        assertThat(HappyPath.combine(sad("a"), sad("b"), sad("c"), sad("d"), sad("e"), (a, b, c, d, e) -> "").getSad()).containsExactly("a", "b", "c", "d", "e");
    }

    @Test
    public void aTechnicalFailureComesBeforeSadReasons() {
        HappyPath<String, List<String>> combined = HappyPath.combine(sad("a"), broken(first), broken(second), (a, b, c) -> "");

        assertThat(combined.getTechnicalFailure()).isSameAs(first);
        assertThat(first.getSuppressed()).containsExactly(second);
    }

    @Test
    public void anExceptionInTheCombinerIsATechnicalFailure() {
        HappyPath<String, List<String>> combined = HappyPath.combine(happy(), happy(), (a, b) -> {throw first;});

        assertThat(combined.getTechnicalFailure()).isSameAs(first);
    }

    @Test
    public void aNullFlowIsATechnicalFailure() {
        assertOneIsNull(HappyPath.combine(happy(), nullFlow(), (a, b) -> ""));
        assertOneIsNull(HappyPath.combine(happy(), nullFlow(), happy(), (a, b, c) -> ""));
        assertOneIsNull(HappyPath.combine(happy(), nullFlow(), happy(), happy(), (a, b, c, d) -> ""));
        assertOneIsNull(HappyPath.combine(happy(), nullFlow(), happy(), happy(), happy(), (a, b, c, d, e) -> ""));
    }

    private static HappyPath<String, String> nullFlow() {
        return null;
    }

    private static void assertOneIsNull(HappyPath<String, List<String>> combined) {
        assertThat(combined.getTechnicalFailure()).isInstanceOf(NullPointerException.class).hasMessage("One of the flows is null");
    }

    @Test
    public void otherViewsCanBeCombinedToo() {
        HappyPath<String, List<String>> combined = HappyPath.combine(happy().ifSad(), happy().ifTechnicalFailure(), (a, b) -> a + b);

        assertThat(combined.getHappy()).isEqualTo("happyhappy");
    }

    private static HappyPath<String, String> happy() {
        return HappyPath.happyPath("happy");
    }

    private static HappyPath<String, String> sad(String sad) {
        return HappyPath.sadPath(sad);
    }

    private static HappyPath<String, String> broken(Exception technicalFailure) {
        return HappyPath.technicalFailure(technicalFailure);
    }
}
