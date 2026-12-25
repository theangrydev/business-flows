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

import java.util.List;

import static io.github.theangrydev.businessflows.ApiFeatureStability.BETA;
import static io.github.theangrydev.businessflows.ApiVersionHistory.VERSION_11_1_0;

/**
 * How several flows ended, sorted by the kind of ending. Each list is in the order of the flows and can't be changed.
 *
 * @param <Happy> The type of happy object the flows may represent
 * @param <Sad>   The type of sad object the flows may represent
 * @see FlowCollectors#toEndings()
 */
@ApiFeature(since = VERSION_11_1_0, stability = BETA)
public interface Endings<Happy, Sad> {

    /**
     * {@return the {@link Happy} object of each flow that ended happy}
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    List<Happy> happy();

    /**
     * {@return the {@link Sad} object of each flow that ended sad}
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    List<Sad> sad();

    /**
     * {@return the {@link Exception} of each flow that ended in a technical failure}
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    List<Exception> technicalFailures();
}
