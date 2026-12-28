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

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static io.github.theangrydev.businessflows.ApiFeatureStability.*;
import static io.github.theangrydev.businessflows.ApiVersionHistory.*;
import static io.github.theangrydev.businessflows.TechnicalFailureCase.caught;
import static java.util.Objects.requireNonNull;

/**
 * A {@link HappyPath} is a {@link BusinessFlow} that is biased towards the result being {@link Happy}.
 *
 * @param <Happy> The type of happy object this {@link HappyPath} may represent
 * @param <Sad>   The type of sad object this {@link HappyPath} may represent
 */
@ApiFeature(since = VERSION_1_0_0, stability = STABLE)
@CheckReturnValue
public interface HappyPath<Happy, Sad> extends BusinessFlow<Happy, Sad>, WithOptional<Happy> {

    /**
     * Attempt an action that produces a {@link HappyPath}.
     *
     * @param happyPathAttempt The {@link Attempt} to execute
     * @param <Happy>          The type of happy object this {@link HappyPath} may represent
     * @param <Sad>            The type of sad object this {@link HappyPath} may represent
     * @return A {@link HappyPath} that is happy or sad or a technical failure on the inside
     */
    @ApiFeature(since = VERSION_2_5_0, stability = STABLE)
    static <Happy, Sad> HappyPath<Happy, Sad> happyPathAttempt(Attempt<? extends BusinessFlow<Happy, Sad>> happyPathAttempt) {
        try {
            return requireNonNull(happyPathAttempt.attempt(), "The attempt given to 'happyPathAttempt' returned null").ifHappy();
        } catch (Exception technicalFailure) {
            return technicalFailure(caught(technicalFailure));
        }
    }

    /**
     * Attempt an action that produces a {@link Happy}.
     *
     * @param attempt The {@link Attempt} to execute
     * @param <Happy> The type of happy object this {@link HappyPath} may represent
     * @param <Sad>   The type of sad object this {@link HappyPath} may represent
     * @return A {@link HappyPath} that is either happy on the inside or a technical failure
     */
    @ApiFeature(since = VERSION_2_5_0, stability = STABLE)
    static <Happy, Sad> HappyPath<Happy, Sad> happyAttempt(Attempt<Happy> attempt) {
        try {
            return happyPath(requireNonNull(attempt.attempt(), "The attempt given to 'happyAttempt' returned null"));
        } catch (Exception technicalFailure) {
            return technicalFailure(caught(technicalFailure));
        }
    }

    /**
     * Attempt an action that produces a {@link Happy}, mapping any technical failure to a {@link Sad}.
     *
     * @param attempt        The {@link Attempt} to execute
     * @param failureMapping What to do if there is a technical failure during the {@link Attempt}
     * @param <Happy>        The type of happy object the resulting {@link HappyPath} may represent
     * @param <Sad>          The type of sad object the resulting {@link HappyPath} may represent
     * @return A {@link HappyPath} that is either happy on the inside, sad on the inside or a technical failure
     */
    @ApiFeature(since = VERSION_2_5_0, stability = STABLE)
    static <Happy, Sad> HappyPath<Happy, Sad> happyAttempt(Attempt<Happy> attempt, Mapping<Exception, Sad> failureMapping) {
        try {
            return happyPath(requireNonNull(attempt.attempt(), "The attempt given to 'happyAttempt' returned null"));
        } catch (Exception technicalFailure) {
            try {
                return sadPath(requireNonNull(failureMapping.map(caught(technicalFailure)), "The failure mapping given to 'happyAttempt' returned null"));
            } catch (Exception technicalFailureDuringFailureMapping) {
                return technicalFailure(TechnicalFailureCase.caughtWhileHandling(technicalFailureDuringFailureMapping, technicalFailure));
            }
        }
    }

    /**
     * Start from an {@link Optional}, where it is a known kind of failure that there is nothing in it.
     *
     * @param optional The {@link Optional} that may hold the happy object to initiate the flow with
     * @param ifEmpty  Produces the sad object to initiate the flow with if the {@link Optional} is empty
     * @param <Happy>  The type of happy object the resulting {@link HappyPath} may represent
     * @param <Sad>    The type of sad object the resulting {@link HappyPath} may represent
     * @return A {@link HappyPath} that is happy if there is something in the {@link Optional}, else sad, or a technical
     * failure if the sad object could not be produced
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    static <Happy, Sad> HappyPath<Happy, Sad> fromOptional(Optional<Happy> optional, Attempt<Sad> ifEmpty) {
        try {
            if (requireNonNull(optional, "The optional given to 'fromOptional' is null").isPresent()) {
                return happyPath(optional.get());
            }
            return sadPath(requireNonNull(ifEmpty.attempt(), "The attempt given to 'fromOptional' returned null"));
        } catch (Exception technicalFailure) {
            return technicalFailure(caught(technicalFailure));
        }
    }

    /**
     * Combine the happy objects of 2 flows that do not depend on each other.
     *
     * @param first    The first flow
     * @param second   The second flow
     * @param combiner Combines the happy objects, if all the flows are happy
     * @param <First>  The type of happy object the first flow may represent
     * @param <Second> The type of happy object the second flow may represent
     * @param <Happy>  The type of happy object the resulting {@link HappyPath} may represent
     * @param <Sad>    The type of sad object that each flow may represent
     * @return A technical failure if any of the flows is (the first one, with the others added to it as suppressed
     * exceptions), else sad with every sad object if any of the flows is sad, else the result of the combiner
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    static <First, Second, Happy, Sad> HappyPath<Happy, List<Sad>> combine(
            BusinessFlow<First, Sad> first,
            BusinessFlow<Second, Sad> second,
            Combiner2<First, Second, Happy> combiner) {
        return CollectedEndings.combine(Arrays.asList(first, second),
                () -> combiner.combine(first.getHappy(), second.getHappy()));
    }

    /**
     * Combine the happy objects of 3 flows that do not depend on each other.
     *
     * @param first    The first flow
     * @param second   The second flow
     * @param third    The third flow
     * @param combiner Combines the happy objects, if all the flows are happy
     * @param <First>  The type of happy object the first flow may represent
     * @param <Second> The type of happy object the second flow may represent
     * @param <Third>  The type of happy object the third flow may represent
     * @param <Happy>  The type of happy object the resulting {@link HappyPath} may represent
     * @param <Sad>    The type of sad object that each flow may represent
     * @return A technical failure if any of the flows is (the first one, with the others added to it as suppressed
     * exceptions), else sad with every sad object if any of the flows is sad, else the result of the combiner
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    static <First, Second, Third, Happy, Sad> HappyPath<Happy, List<Sad>> combine(
            BusinessFlow<First, Sad> first,
            BusinessFlow<Second, Sad> second,
            BusinessFlow<Third, Sad> third,
            Combiner3<First, Second, Third, Happy> combiner) {
        return CollectedEndings.combine(Arrays.asList(first, second, third),
                () -> combiner.combine(first.getHappy(), second.getHappy(), third.getHappy()));
    }

    /**
     * Combine the happy objects of 4 flows that do not depend on each other.
     *
     * @param first    The first flow
     * @param second   The second flow
     * @param third    The third flow
     * @param fourth   The fourth flow
     * @param combiner Combines the happy objects, if all the flows are happy
     * @param <First>  The type of happy object the first flow may represent
     * @param <Second> The type of happy object the second flow may represent
     * @param <Third>  The type of happy object the third flow may represent
     * @param <Fourth> The type of happy object the fourth flow may represent
     * @param <Happy>  The type of happy object the resulting {@link HappyPath} may represent
     * @param <Sad>    The type of sad object that each flow may represent
     * @return A technical failure if any of the flows is (the first one, with the others added to it as suppressed
     * exceptions), else sad with every sad object if any of the flows is sad, else the result of the combiner
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    static <First, Second, Third, Fourth, Happy, Sad> HappyPath<Happy, List<Sad>> combine(
            BusinessFlow<First, Sad> first,
            BusinessFlow<Second, Sad> second,
            BusinessFlow<Third, Sad> third,
            BusinessFlow<Fourth, Sad> fourth,
            Combiner4<First, Second, Third, Fourth, Happy> combiner) {
        return CollectedEndings.combine(Arrays.asList(first, second, third, fourth),
                () -> combiner.combine(first.getHappy(), second.getHappy(), third.getHappy(), fourth.getHappy()));
    }

    /**
     * Combine the happy objects of 5 flows that do not depend on each other.
     *
     * @param first    The first flow
     * @param second   The second flow
     * @param third    The third flow
     * @param fourth   The fourth flow
     * @param fifth    The fifth flow
     * @param combiner Combines the happy objects, if all the flows are happy
     * @param <First>  The type of happy object the first flow may represent
     * @param <Second> The type of happy object the second flow may represent
     * @param <Third>  The type of happy object the third flow may represent
     * @param <Fourth> The type of happy object the fourth flow may represent
     * @param <Fifth>  The type of happy object the fifth flow may represent
     * @param <Happy>  The type of happy object the resulting {@link HappyPath} may represent
     * @param <Sad>    The type of sad object that each flow may represent
     * @return A technical failure if any of the flows is (the first one, with the others added to it as suppressed
     * exceptions), else sad with every sad object if any of the flows is sad, else the result of the combiner
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    static <First, Second, Third, Fourth, Fifth, Happy, Sad> HappyPath<Happy, List<Sad>> combine(
            BusinessFlow<First, Sad> first,
            BusinessFlow<Second, Sad> second,
            BusinessFlow<Third, Sad> third,
            BusinessFlow<Fourth, Sad> fourth,
            BusinessFlow<Fifth, Sad> fifth,
            Combiner5<First, Second, Third, Fourth, Fifth, Happy> combiner) {
        return CollectedEndings.combine(Arrays.asList(first, second, third, fourth, fifth),
                () -> combiner.combine(first.getHappy(), second.getHappy(), third.getHappy(), fourth.getHappy(), fifth.getHappy()));
    }

    /**
     * Provides a {@link HappyPath} view over a known {@link Happy} object.
     *
     * @param happy   The happy object to initiate the flow with
     * @param <Happy> The type of happy object the resulting {@link HappyPath} may represent
     * @param <Sad>   The type of sad object the resulting {@link HappyPath} may represent
     * @return A {@link HappyPath} that is happy on the inside
     */
    @ApiFeature(since = VERSION_1_0_0, stability = STABLE)
    static <Happy, Sad> HappyPath<Happy, Sad> happyPath(Happy happy) {
        return new HappyCaseHappyPath<>(happy);
    }

    /**
     * Provides a {@link HappyPath} view over a known {@link Sad} object.
     *
     * @param sad     The sad object to initiate the flow with
     * @param <Happy> The type of happy object the resulting {@link HappyPath} may represent
     * @param <Sad>   The type of sad object the resulting {@link HappyPath} may represent
     * @return A {@link HappyPath} that is sad on the inside
     */
    @ApiFeature(since = VERSION_2_3_0, stability = STABLE)
    static <Happy, Sad> HappyPath<Happy, Sad> sadPath(Sad sad) {
        return new SadCaseHappyPath<>(sad);
    }

    /**
     * Provides a {@link HappyPath} view over a known {@link Exception} object.
     *
     * @param technicalFailure The technical failure object to initiate the flow with
     * @param <Happy>          The type of happy object the resulting {@link HappyPath} may represent
     * @param <Sad>            The type of sad object the resulting {@link HappyPath} may represent
     * @return A {@link HappyPath} that is a technical failure on the inside
     */
    @ApiFeature(since = VERSION_2_3_0, stability = STABLE)
    static <Happy, Sad> HappyPath<Happy, Sad> technicalFailure(Exception technicalFailure) {
        return new TechnicalFailureCaseHappyPath<>(technicalFailure);
    }

    /**
     * If the underlying business case is happy, then apply the given action, otherwise do nothing to the underlying case.
     *
     * @param action     The action to apply to an existing happy case
     * @param <NewHappy> The type of happy object that will be present after the action is applied to an existing happy object
     * @return The result of applying the action to the existing happy path, if applicable
     */
    @ApiFeature(since = VERSION_1_0_0, stability = STABLE)
    <NewHappy> HappyPath<NewHappy, Sad> then(Mapping<Happy, ? extends BusinessFlow<NewHappy, Sad>> action);

    /**
     * If the underlying business case is happy, then apply the given mapping, otherwise do nothing to the underlying case.
     *
     * @param mapping    The action to apply to an existing happy case
     * @param <NewHappy> The type of happy object that will be present after the mapping is applied to an existing happy object
     * @return The result of applying the mapping to the existing happy path, if applicable
     */
    @ApiFeature(since = VERSION_1_0_0, stability = STABLE)
    <NewHappy> HappyPath<NewHappy, Sad> map(Mapping<Happy, NewHappy> mapping);

    /**
     * Attempt an action that might fail and be mapped to a {@link Sad} object.
     *
     * @param actionThatMightFail The {@link ActionThatMightFail} to apply if the underlying business case is happy
     * @return The same {@link HappyPath} if the action did not fail; if the action failure then a {@link HappyPath} that is now sad inside
     */
    @ApiFeature(since = VERSION_1_0_0, stability = STABLE)
    HappyPath<Happy, Sad> attempt(ActionThatMightFail<Happy, Sad> actionThatMightFail);

    /**
     * Attempt several actions that might fail and be mapped to a {@link Sad} object.
     * The first action that fails will result in an early exit with the underlying sad case.
     * The first technical failure encountered will result in a technical failure overall. That includes a list that is
     * null.
     *
     * @param actionsThatMightFail The actions to apply if the underlying business case is happy
     * @return The same {@link HappyPath} if all the actions did not fail; if an action fails then a {@link HappyPath} that is now sad inside
     */
    @ApiFeature(since = VERSION_7_4_0, stability = STABLE)
    HappyPath<Happy, Sad> attemptAll(List<? extends ActionThatMightFail<Happy, Sad>> actionsThatMightFail);

    /**
     * Helper method to turn an array of {@link ActionThatMightFail} into a list of {@link ActionThatMightFail}.
     *
     * @param actionsThatMightFail The actions that might fail
     * @param <Happy>              The type of happy object the list of {@link Validator} can validate
     * @param <Sad>                The type of validation error the list of {@link Validator} can produce
     * @return A list of {@link ActionThatMightFail}
     */
    @ApiFeature(since = VERSION_7_5_0, stability = STABLE)
    @SafeVarargs
    @SuppressWarnings("varargs")
    static <Happy, Sad> List<ActionThatMightFail<Happy, Sad>> actions(ActionThatMightFail<Happy, Sad>... actionsThatMightFail) {
        return Arrays.asList(actionsThatMightFail);
    }

    /**
     * Check a condition that has to be true for the flow to stay happy.
     *
     * @param condition The condition to check if the underlying business case is happy
     * @param reason    Produces the sad object if the condition is not true
     * @return The same {@link HappyPath} if the condition is true; if it is not then a {@link HappyPath} that is now sad inside
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    default HappyPath<Happy, Sad> ensure(Predicate<? super Happy> condition, Mapping<Happy, Sad> reason) {
        return attempt(happy -> condition.test(happy)
                ? PotentialFailure.success()
                : PotentialFailure.failure(requireNonNull(reason.map(happy), "The reason given to 'ensure' returned null")));
    }

    /**
     * Take a look at the happy case (if there really is one).
     *
     * @param peek What to do if the underlying business case is happy
     * @return The same {@link HappyPath}
     */
    @ApiFeature(since = VERSION_1_0_0, stability = STABLE)
    HappyPath<Happy, Sad> peek(Peek<Happy> peek);

    /**
     * {@inheritDoc}
     */
    @ApiFeature(since = VERSION_3_1_1, stability = STABLE)
    @Override
    default HappyPath<Happy, Sad> ifHappy() {
        return this;
    }
}
