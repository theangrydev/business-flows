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
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static io.github.theangrydev.businessflows.FlowCollectors.toEndings;
import static io.github.theangrydev.businessflows.FlowCollectors.toHappyPath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class FlowCollectorsTest {

    private final Exception first = new Exception("first");
    private final Exception second = new Exception("second");

    @Test
    public void endingsAreSortedByKindAndKeepTheirOrder() {
        Endings<Integer, String> endings = Stream.of(happy(1), sad("a"), broken(first), happy(2), sad("b"), broken(second)).collect(toEndings());

        assertThat(endings.happy()).containsExactly(1, 2);
        assertThat(endings.sad()).containsExactly("a", "b");
        assertThat(endings.technicalFailures()).containsExactly(first, second);
    }

    @Test
    public void endingsOfAParallelStreamKeepTheirOrder() {
        Endings<Integer, Integer> endings = IntStream.range(0, 9999).parallel()
                .mapToObj(FlowCollectorsTest::eachKindInTurn)
                .collect(toEndings());

        assertThat(endings.happy()).isEqualTo(IntStream.range(0, 3333).mapToObj(i -> i * 3).toList());
        assertThat(endings.sad()).isEqualTo(IntStream.range(0, 3333).mapToObj(i -> i * 3 + 1).toList());
        assertThat(endings.technicalFailures()).extracting(Exception::getMessage).isEqualTo(IntStream.range(0, 3333).mapToObj(i -> String.valueOf(i * 3 + 2)).toList());
    }

    @Test
    public void endingsCannotBeChanged() {
        Endings<Integer, String> endings = Stream.of(happy(1)).collect(toEndings());

        assertThatThrownBy(() -> endings.happy().add(2)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> endings.sad().add("a")).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> endings.technicalFailures().add(first)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    public void otherViewsCanBeCollectedToo() {
        Endings<Integer, String> endings = Stream.of(happy(1), sad("a")).map(HappyPath::ifSad).collect(toEndings());

        assertThat(endings.happy()).containsExactly(1);
        assertThat(endings.sad()).containsExactly("a");
    }

    @Test
    public void allHappyIsHappy() {
        HappyPath<List<Integer>, List<String>> all = Stream.of(happy(1), happy(2)).collect(toHappyPath());

        assertThat(all.getHappy()).containsExactly(1, 2);
        assertThatThrownBy(() -> all.getHappy().add(3)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    public void noFlowsAreHappy() {
        HappyPath<List<Integer>, List<String>> all = Stream.<HappyPath<Integer, String>>empty().collect(toHappyPath());

        assertThat(all.getHappy()).isEmpty();
    }

    @Test
    public void anySadIsSadWithEveryReason() {
        HappyPath<List<Integer>, List<String>> all = Stream.of(happy(1), sad("a"), sad("b")).collect(toHappyPath());

        assertThat(all.getSad()).containsExactly("a", "b");
        assertThatThrownBy(() -> all.getSad().add("c")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    public void anyTechnicalFailureIsTheFirstOneWithTheOthersSuppressed() {
        HappyPath<List<Integer>, List<String>> all = Stream.of(happy(1), sad("a"), broken(first), broken(second)).collect(toHappyPath());

        assertThat(all.getTechnicalFailure()).isSameAs(first);
        assertThat(first.getSuppressed()).containsExactly(second);
    }

    @Test
    public void theSameTechnicalFailureTwiceIsNotSuppressedByItself() {
        HappyPath<List<Integer>, List<String>> all = Stream.of(broken(first), broken(first)).collect(toHappyPath());

        assertThat(all.getTechnicalFailure()).isSameAs(first);
        assertThat(first.getSuppressed()).isEmpty();
    }

    @Test
    public void theSameFlowsCollectedAgainDoNotAddTheirTechnicalFailuresAgain() {
        List<HappyPath<Integer, String>> flows = List.of(broken(first), broken(second), broken(second));

        assertThat(flows.stream().collect(toHappyPath()).getTechnicalFailure()).isSameAs(first);
        assertThat(flows.stream().collect(toHappyPath()).getTechnicalFailure()).isSameAs(first);
        assertThat(first.getSuppressed()).containsExactly(second);
    }

    @Test
    public void aTechnicalFailureThatWrapsTheFirstOneIsKept() {
        Exception wrapped = new Exception("wrapped", first);

        assertThat(Stream.of(broken(first), broken(wrapped)).collect(toHappyPath()).getTechnicalFailure()).isSameAs(first);
        assertThat(first.getSuppressed()).containsExactly(wrapped);
    }

    @Test
    public void eitherOrderOfTheSameFlowsKeepsBothTechnicalFailures() {
        for (int time = 0; time < 2; time++) {
            assertThat(Stream.of(broken(first), broken(second)).collect(toHappyPath()).getTechnicalFailure()).isSameAs(first);
            assertThat(first.getSuppressed()).containsExactly(second);
            assertThat(Stream.of(broken(second), broken(first)).collect(toHappyPath()).getTechnicalFailure()).isSameAs(second);
            assertThat(second.getSuppressed()).containsExactly(first);
        }
    }

    @Test
    public void aTechnicalFailureThatIsUsedAgainAndAgainStopsAtAHundredOthers() {
        for (int time = 0; time < 1_000; time++) {
            assertThat(Stream.of(broken(first), broken(new Exception("another"))).collect(toHappyPath()).isTechnicalFailure()).isTrue();
        }

        assertThat(first.getSuppressed()).hasSize(100);
    }

    @Test
    public void technicalFailuresWithNoExceptionAreLeftOut() {
        assertThat(Stream.of(broken(null), broken(first), broken(null), broken(second)).collect(toHappyPath()).getTechnicalFailure()).isSameAs(first);
        assertThat(first.getSuppressed()).containsExactly(second);
        assertThat(Stream.of(broken(null)).collect(toEndings()).technicalFailures()).hasSize(1);
        assertThatThrownBy(() -> Stream.of(broken(null)).collect(toHappyPath()).getHappy()).isInstanceOf(NullPointerException.class);
    }

    @Test
    public void aTechnicalFailureThatIsSuppressedByAnEarlierOneIsNotAddedAgain() {
        second.addSuppressed(first);
        Exception third = new Exception("third");

        assertThat(Stream.of(broken(third), broken(second), broken(first)).collect(toHappyPath()).getTechnicalFailure()).isSameAs(third);
        assertThat(third.getSuppressed()).containsExactly(second);
    }

    @Test(timeout = 20_000)
    public void aLotOfTechnicalFailuresAreCollectedQuickly() {
        HappyPath<List<Integer>, List<String>> all = IntStream.range(0, 100_000)
                .mapToObj(number -> broken(new Exception("failure " + number)))
                .collect(toHappyPath());

        assertThat(all.getTechnicalFailure().getSuppressed()).hasSize(99_999);
    }

    @Test
    public void aNullFlowIsATechnicalFailureAndTheOthersAreKept() {
        Endings<Integer, String> endings = Stream.of(happy(1), null, sad("a")).collect(toEndings());

        assertThat(endings.happy()).containsExactly(1);
        assertThat(endings.sad()).containsExactly("a");
        assertThat(endings.technicalFailures()).singleElement()
                .isInstanceOf(NullPointerException.class)
                .extracting(Exception::getMessage).isEqualTo("One of the flows is null");
    }

    private static HappyPath<Integer, String> happy(int happy) {
        return HappyPath.happyPath(happy);
    }

    private static HappyPath<Integer, String> sad(String sad) {
        return HappyPath.sadPath(sad);
    }

    private static HappyPath<Integer, String> broken(Exception technicalFailure) {
        return HappyPath.technicalFailure(technicalFailure);
    }

    private static HappyPath<Integer, Integer> eachKindInTurn(int number) {
        return switch (number % 3) {
            case 0 -> HappyPath.happyPath(number);
            case 1 -> HappyPath.sadPath(number);
            default -> HappyPath.technicalFailure(new Exception(String.valueOf(number)));
        };
    }
}
