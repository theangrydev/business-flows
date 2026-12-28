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

import static io.github.theangrydev.businessflows.ApiFeatureStability.BETA;
import static io.github.theangrydev.businessflows.ApiFeatureStability.STABLE;
import static io.github.theangrydev.businessflows.ApiVersionHistory.*;
import static java.util.Objects.requireNonNull;

/**
 * A {@link TechnicalFailure} is a {@link BusinessFlow} that is biased towards the result being an {@link Exception}.
 *
 * @param <Happy> The type of happy object this {@link TechnicalFailure} may represent
 * @param <Sad>   The type of sad object this {@link TechnicalFailure} may represent
 */
@ApiFeature(since = VERSION_1_0_0, stability = STABLE)
@CheckReturnValue
public interface TechnicalFailure<Happy, Sad> extends BusinessFlow<Happy, Sad>, WithOptional<Exception> {

    /**
     * Provides a {@link TechnicalFailure} view over a known {@link Exception} object.
     *
     * @param technicalFailure The technical failure to initiate the flow with
     * @param <Happy>          The type of happy object the resulting {@link TechnicalFailure} may represent
     * @param <Sad>            The type of sad object the resulting {@link TechnicalFailure} may represent
     * @return A {@link TechnicalFailure} that is a technical failure on the inside
     */
    @ApiFeature(since = VERSION_1_0_0, stability = STABLE)
    static <Happy, Sad> TechnicalFailure<Happy, Sad> technicalFailure(Exception technicalFailure) {
        return new TechnicalFailureCaseTechnicalFailure<>(technicalFailure);
    }

    /**
     * Provides a {@link TechnicalFailure} view over a known {@link Sad} object.
     *
     * @param sad     The sad object to initiate the flow with
     * @param <Happy> The type of happy object the resulting {@link TechnicalFailure} may represent
     * @param <Sad>   The type of sad object the resulting {@link TechnicalFailure} may represent
     * @return A {@link TechnicalFailure} that is sad on the inside
     */
    @ApiFeature(since = VERSION_2_3_0, stability = STABLE)
    static <Happy, Sad> TechnicalFailure<Happy, Sad> sadPath(Sad sad) {
        return new SadCaseTechnicalFailure<>(sad);
    }

    /**
     * Provides a {@link TechnicalFailure} view over a known {@link Happy} object.
     *
     * @param happy   The happy object to initiate the flow with
     * @param <Happy> The type of happy object the resulting {@link TechnicalFailure} may represent
     * @param <Sad>   The type of sad object the resulting {@link TechnicalFailure} may represent
     * @return A {@link TechnicalFailure} that is happy on the inside
     */
    @ApiFeature(since = VERSION_2_3_0, stability = STABLE)
    static <Happy, Sad> TechnicalFailure<Happy, Sad> happyPath(Happy happy) {
        return new HappyCaseTechnicalFailure<>(happy);
    }

    /**
     * If the underlying business case is a technical failure, then apply the given action, otherwise do nothing to the
     * underlying case.
     *
     * @param action The action to apply to an existing technical failure
     * @return The result of applying the action to the existing technical failure, if applicable
     */
    @ApiFeature(since = VERSION_1_0_0, stability = STABLE)
    TechnicalFailure<Happy, Sad> then(Mapping<Exception, ? extends BusinessFlow<Happy, Sad>> action);

    /**
     * If the underlying business case is a technical failure, then apply the given mapping, otherwise do nothing to the
     * underlying case.
     *
     * @param mapping The mapping to apply to an existing technical failure
     * @return The result of applying the mapping to the existing technical failure, if applicable
     */
    @ApiFeature(since = VERSION_1_0_0, stability = STABLE)
    TechnicalFailure<Happy, Sad> map(Mapping<Exception, Exception> mapping);

    /**
     * If the underlying business case is a technical failure, recover to a {@link Happy} path using the given recovery mapping.
     *
     * @param recovery The recovery to apply to an existing technical failure
     * @return The result of applying the recovery to the existing technical failure, if applicable
     */
    @ApiFeature(since = VERSION_1_0_0, stability = STABLE)
    HappyPath<Happy, Sad> recover(Mapping<Exception, Happy> recovery);

    /**
     * If the underlying business case is a technical failure, recover to a {@link Happy} path using the given {@link Attempt}.
     *
     * @param recovery The recovery to apply to an existing technical failure
     * @return The result of applying {@link Attempt}, if applicable
     */
    @ApiFeature(since = VERSION_2_5_0, stability = STABLE)
    HappyPath<Happy, Sad> recover(Attempt<Happy> recovery);

    /**
     * If the underlying business case is a technical failure, map to a {@link Sad} path using the given recovery mapping.
     *
     * @param mapping The mapping to apply to an existing technical failure
     * @return The result of applying the mapping to the existing technical failure, if applicable
     */
    @ApiFeature(since = VERSION_1_0_0, stability = STABLE)
    SadPath<Happy, Sad> mapToSadPath(Mapping<Exception, Sad> mapping);

    /**
     * If the underlying business case is a technical failure, map to a {@link Sad} path using the given {@link Attempt}
     *
     * @param mapping The mapping to apply to an existing technical failure
     * @return The result of applying {@link Attempt}, if applicable
     */
    @ApiFeature(since = VERSION_2_5_0, stability = STABLE)
    SadPath<Happy, Sad> mapToSadPath(Attempt<Sad> mapping);

    /**
     * If the underlying business case is a technical failure of the given type, recover to a {@link Happy} path using
     * the given recovery mapping. A technical failure of another type stays as it is.
     *
     * @param type       The type of technical failure to recover from, including its subtypes
     * @param recovery   The recovery to apply to an existing technical failure of that type
     * @param <Specific> The type of technical failure to recover from
     * @return The result of applying the recovery to the existing technical failure, if applicable
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    default <Specific extends Exception> HappyPath<Happy, Sad> recover(Class<Specific> type, Mapping<Specific, Happy> recovery) {
        return then(failure -> type.isInstance(failure)
                ? happyPath(requireNonNull(recovery.map(type.cast(failure)), "The recovery given to 'recover' returned null"))
                : this).ifHappy();
    }

    /**
     * If the underlying business case is a technical failure of the given type, map to a {@link Sad} path using the
     * given mapping. A technical failure of another type stays as it is.
     *
     * @param type       The type of technical failure to map, including its subtypes
     * @param mapping    The mapping to apply to an existing technical failure of that type
     * @param <Specific> The type of technical failure to map
     * @return The result of applying the mapping to the existing technical failure, if applicable
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    default <Specific extends Exception> SadPath<Happy, Sad> mapToSadPath(Class<Specific> type, Mapping<Specific, Sad> mapping) {
        return then(failure -> type.isInstance(failure)
                ? sadPath(requireNonNull(mapping.map(type.cast(failure)), "The mapping given to 'mapToSadPath' returned null"))
                : this).ifSad();
    }

    /**
     * Take a look at the technical failure (if there really is one).
     *
     * @param peek What to do if the underlying business case is a technical failure
     * @return The same {@link TechnicalFailure}
     */
    @ApiFeature(since = VERSION_1_0_0, stability = STABLE)
    TechnicalFailure<Happy, Sad> peek(Peek<Exception> peek);

    /**
     * Throw the technical failure, if it is present.
     *
     * @throws Exception if the underlying business case is a technical failure
     * @return This {@link TechnicalFailure} if there is not an {@link Exception} to throw
     */
    @ApiFeature(since = VERSION_7_2_0, stability = STABLE)
    @CanIgnoreReturnValue
    TechnicalFailure<Happy, Sad> throwIt() throws Exception;

    /**
     * Throw the technical failure, if it is present, wrapped in a {@link RuntimeException}.
     *
     * @throws RuntimeException if the underlying business case is a technical failure
     * @return This {@link TechnicalFailure} if there is not an {@link RuntimeException} to throw
     */
    @ApiFeature(since = VERSION_7_3_0, stability = STABLE)
    @CanIgnoreReturnValue
    TechnicalFailure<Happy, Sad> throwItAsARuntimeException() throws RuntimeException;

    /**
     * {@inheritDoc}
     */
    @ApiFeature(since = VERSION_3_1_1, stability = STABLE)
    @Override
    default TechnicalFailure<Happy, Sad> ifTechnicalFailure() {
        return this;
    }
}
