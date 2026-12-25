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
import static io.github.theangrydev.businessflows.ApiVersionHistory.VERSION_11_1_0;

/**
 * Combines 5 happy objects into one. It is allowed to throw an {@link Exception}.
 *
 * @param <First>  The type of the first happy object
 * @param <Second> The type of the second happy object
 * @param <Third>  The type of the third happy object
 * @param <Fourth> The type of the fourth happy object
 * @param <Fifth>  The type of the fifth happy object
 * @param <Result> The type of the combined happy object
 */
@FunctionalInterface
@ApiFeature(since = VERSION_11_1_0, stability = BETA)
public interface Combiner5<First, Second, Third, Fourth, Fifth, Result> {

    /**
     * Combine the happy objects.
     *
     * @param first  The first happy object
     * @param second The second happy object
     * @param third  The third happy object
     * @param fourth The fourth happy object
     * @param fifth  The fifth happy object
     * @return The combined happy object
     * @throws Exception If there is a technical failure when combining
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    Result combine(First first, Second second, Third third, Fourth fourth, Fifth fifth) throws Exception;
}
