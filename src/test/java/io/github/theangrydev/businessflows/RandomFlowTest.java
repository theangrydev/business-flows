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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.UnaryOperator;

import static io.github.theangrydev.businessflows.PotentialFailure.failure;
import static io.github.theangrydev.businessflows.PotentialFailure.success;
import static io.github.theangrydev.businessflows.RandomFlowTest.Kind.HAPPY;
import static io.github.theangrydev.businessflows.RandomFlowTest.Kind.SAD;
import static io.github.theangrydev.businessflows.RandomFlowTest.Kind.TECHNICAL_FAILURE;
import static org.assertj.core.api.Assertions.fail;

/**
 * Runs chains of random steps, and checks each one against the only two rules there are:
 * <ul>
 * <li>A step runs if the flow is on the step's own track, and otherwise the flow stays exactly as it is</li>
 * <li>A step that throws, or returns null where it should not, turns the flow into a technical failure</li>
 * </ul>
 */
@SuppressWarnings("StaticAssignmentOfThrowable") // They only mark an ending: they have no stack trace
public class RandomFlowTest {

    private static final int CHAINS = 20_000;
    private static final int LONGEST_CHAIN = 8;

    private static final RuntimeException THROWN = new Shared("thrown by a step");
    private static final RuntimeException MADE = new Shared("made by a step");

    /** The same one is used in every chain, so it must not collect suppressed exceptions. */
    private static final class Shared extends RuntimeException {

        private static final long serialVersionUID = 1;

        private Shared(String message) {
            super(message, null, false, false);
        }
    }

    enum Kind {HAPPY, SAD, TECHNICAL_FAILURE}

    record Ending(Kind kind, Object content) {

        static final Ending THREW = new Ending(TECHNICAL_FAILURE, THROWN);
        static final Ending RETURNED_NULL = new Ending(TECHNICAL_FAILURE, NullPointerException.class);

        static Ending of(BusinessFlow<Integer, String> flow) {
            return flow.join(
                    happy -> new Ending(HAPPY, happy),
                    sad -> new Ending(SAD, sad),
                    exception -> new Ending(TECHNICAL_FAILURE, exception instanceof NullPointerException ? NullPointerException.class : exception));
        }
    }

    record Step(String name, Kind track, UnaryOperator<BusinessFlow<Integer, String>> apply, UnaryOperator<Object> result) {

        Ending expected(Ending before) {
            return before.kind() == track ? (Ending) result.apply(before.content()) : before;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static final List<Step> STEPS = steps();

    @Test
    public void everyChainOfStepsFollowsTheRules() {
        for (int seed = 0; seed < CHAINS; seed++) {
            check(new Random(seed));
        }
    }

    private static void check(Random random) {
        BusinessFlow<Integer, String> flow = start(random.nextInt(3));
        Ending expected = Ending.of(flow);
        List<Step> chain = new ArrayList<>();
        for (int length = 1 + random.nextInt(LONGEST_CHAIN); length > 0; length--) {
            Step step = STEPS.get(random.nextInt(STEPS.size()));
            chain.add(step);
            expected = step.expected(expected);
            flow = step.apply().apply(flow);
            assertEnding(chain, flow, expected);
        }
    }

    private static void assertEnding(List<Step> chain, BusinessFlow<Integer, String> flow, Ending expected) {
        for (BusinessFlow<Integer, String> view : List.of(flow, flow.ifHappy(), flow.ifSad(), flow.ifTechnicalFailure())) {
            if (!Ending.of(view).equals(expected)) {
                fail("After %s expected %s but was %s", chain, expected, view);
            }
            if (view.isHappy() != (expected.kind() == HAPPY) || view.isSad() != (expected.kind() == SAD) || view.isTechnicalFailure() != (expected.kind() == TECHNICAL_FAILURE)) {
                fail("After %s the methods isHappy, isSad and isTechnicalFailure should agree with %s", chain, expected);
            }
        }
    }

    private static BusinessFlow<Integer, String> start(int kind) {
        return switch (kind) {
            case 0 -> HappyPath.happyPath(1);
            case 1 -> HappyPath.sadPath("sad");
            default -> HappyPath.technicalFailure(MADE);
        };
    }

    private static List<Step> steps() {
        List<Step> steps = new ArrayList<>();

        happy(steps, "map", flow -> flow.map(happy -> happy + 1), happy -> new Ending(HAPPY, happy + 1));
        happy(steps, "map that throws", flow -> flow.map(happy -> {throw THROWN;}), happy -> Ending.THREW);
        happy(steps, "map to null", flow -> flow.map(happy -> null), happy -> Ending.RETURNED_NULL);
        happy(steps, "then happy", flow -> flow.then(happy -> SadPath.happyPath(happy * 2)), happy -> new Ending(HAPPY, happy * 2));
        happy(steps, "then sad", flow -> flow.then(happy -> SadPath.sadPath("not " + happy)), happy -> new Ending(SAD, "not " + happy));
        happy(steps, "then broken", flow -> flow.then(happy -> TechnicalFailure.technicalFailure(MADE)), happy -> new Ending(TECHNICAL_FAILURE, MADE));
        happy(steps, "then that throws", flow -> flow.then(happy -> {throw THROWN;}), happy -> Ending.THREW);
        happy(steps, "then null", flow -> flow.then(happy -> null), happy -> Ending.RETURNED_NULL);
        happy(steps, "attempt that works", flow -> flow.attempt(happy -> success()), happy -> new Ending(HAPPY, happy));
        happy(steps, "attempt that fails", flow -> flow.attempt(happy -> failure("no " + happy)), happy -> new Ending(SAD, "no " + happy));
        happy(steps, "attempt that throws", flow -> flow.attempt(happy -> {throw THROWN;}), happy -> Ending.THREW);
        happy(steps, "attempt that returns null", flow -> flow.attempt(happy -> null), happy -> Ending.RETURNED_NULL);
        happy(steps, "attemptAll that works", flow -> flow.attemptAll(HappyPath.actions(happy -> success(), happy -> success())), happy -> new Ending(HAPPY, happy));
        happy(steps, "attemptAll where the first failure wins", flow -> flow.attemptAll(HappyPath.actions(happy -> success(), happy -> failure("one"), happy -> {throw THROWN;})), happy -> new Ending(SAD, "one"));
        happy(steps, "attemptAll null", flow -> flow.attemptAll(null), happy -> Ending.RETURNED_NULL);
        happy(steps, "ensure", flow -> flow.ensure(happy -> happy % 2 == 0, happy -> happy + " is odd"), happy -> happy % 2 == 0 ? new Ending(HAPPY, happy) : new Ending(SAD, happy + " is odd"));
        happy(steps, "ensure that throws", flow -> flow.ensure(happy -> {throw THROWN;}, happy -> ""), happy -> Ending.THREW);
        happy(steps, "peek", flow -> flow.peek(happy -> { }), happy -> new Ending(HAPPY, happy));
        happy(steps, "peek that throws", flow -> flow.peek(happy -> {throw THROWN;}), happy -> Ending.THREW);

        sad(steps, "map", flow -> flow.map(sad -> sad + "!"), sad -> new Ending(SAD, sad + "!"));
        sad(steps, "map that throws", flow -> flow.map(sad -> {throw THROWN;}), sad -> Ending.THREW);
        sad(steps, "map to null", flow -> flow.map(sad -> null), sad -> Ending.RETURNED_NULL);
        sad(steps, "then happy", flow -> flow.then(sad -> HappyPath.happyPath(sad.length())), sad -> new Ending(HAPPY, sad.length()));
        sad(steps, "then sad", flow -> flow.then(sad -> HappyPath.sadPath("still " + sad)), sad -> new Ending(SAD, "still " + sad));
        sad(steps, "then that throws", flow -> flow.then(sad -> {throw THROWN;}), sad -> Ending.THREW);
        sad(steps, "recover", flow -> flow.recover(String::length), sad -> new Ending(HAPPY, sad.length()));
        sad(steps, "recover that throws", flow -> flow.recover(sad -> {throw THROWN;}), sad -> Ending.THREW);
        sad(steps, "recover with an attempt", flow -> flow.recover(() -> 7), sad -> new Ending(HAPPY, 7));
        sad(steps, "recover to null", flow -> flow.recover(() -> null), sad -> Ending.RETURNED_NULL);
        sad(steps, "peek", flow -> flow.peek(sad -> { }), sad -> new Ending(SAD, sad));
        sad(steps, "peek that throws", flow -> flow.peek(sad -> {throw THROWN;}), sad -> Ending.THREW);

        broken(steps, "map", flow -> flow.map(exception -> MADE), new Ending(TECHNICAL_FAILURE, MADE));
        broken(steps, "map to null", flow -> flow.map(exception -> null), Ending.RETURNED_NULL);
        broken(steps, "then happy", flow -> flow.then(exception -> HappyPath.happyPath(3)), new Ending(HAPPY, 3));
        broken(steps, "then sad", flow -> flow.then(exception -> SadPath.sadPath("sorry")), new Ending(SAD, "sorry"));
        broken(steps, "then that throws", flow -> flow.then(exception -> {throw THROWN;}), Ending.THREW);
        broken(steps, "recover", flow -> flow.recover(exception -> 4), new Ending(HAPPY, 4));
        broken(steps, "recover with an attempt", flow -> flow.recover(() -> 5), new Ending(HAPPY, 5));
        broken(steps, "recover any type", flow -> flow.recover(Exception.class, exception -> 6), new Ending(HAPPY, 6));
        broken(steps, "mapToSadPath", flow -> flow.mapToSadPath(exception -> "broken"), new Ending(SAD, "broken"));
        broken(steps, "mapToSadPath with an attempt", flow -> flow.mapToSadPath(() -> "broke"), new Ending(SAD, "broke"));
        broken(steps, "mapToSadPath any type", flow -> flow.mapToSadPath(Exception.class, exception -> "broke"), new Ending(SAD, "broke"));
        broken(steps, "peek that throws", flow -> flow.peek(exception -> {throw THROWN;}), Ending.THREW);

        return steps;
    }

    private interface On<View> {
        BusinessFlow<Integer, String> apply(View view);
    }

    private interface Expect<Content> {
        Ending of(Content content);
    }

    private static void happy(List<Step> steps, String name, On<HappyPath<Integer, String>> step, Expect<Integer> expect) {
        steps.add(new Step("happy " + name, HAPPY, flow -> step.apply(flow.ifHappy()), content -> expect.of((Integer) content)));
    }

    private static void sad(List<Step> steps, String name, On<SadPath<Integer, String>> step, Expect<String> expect) {
        steps.add(new Step("sad " + name, SAD, flow -> step.apply(flow.ifSad()), content -> expect.of((String) content)));
    }

    private static void broken(List<Step> steps, String name, On<TechnicalFailure<Integer, String>> step, Ending expect) {
        steps.add(new Step("failure " + name, TECHNICAL_FAILURE, flow -> step.apply(flow.ifTechnicalFailure()), content -> expect));
    }
}
