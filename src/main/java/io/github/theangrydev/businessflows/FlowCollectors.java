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
import java.util.stream.Collector;

import static io.github.theangrydev.businessflows.ApiFeatureStability.BETA;
import static io.github.theangrydev.businessflows.ApiVersionHistory.VERSION_11_1_0;

/**
 * Collectors that bring the flows of a {@link java.util.stream.Stream} together.
 */
@ApiFeature(since = VERSION_11_1_0, stability = BETA)
public final class FlowCollectors {

    private FlowCollectors() {
        // This class only has static methods
    }

    /**
     * Sort the flows into lists by how they ended. One flow that goes wrong does not affect the others.
     *
     * @param <Happy> The type of happy object the flows may represent
     * @param <Sad>   The type of sad object the flows may represent
     * @return A {@link Collector} that produces the {@link Endings} of the flows
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    public static <Happy, Sad> Collector<BusinessFlow<Happy, Sad>, ?, Endings<Happy, Sad>> toEndings() {
        return Collector.<BusinessFlow<Happy, Sad>, CollectedEndings<Happy, Sad>, Endings<Happy, Sad>>of(
                CollectedEndings::new, CollectedEndings::add, CollectedEndings::addAll, endings -> endings);
    }

    /**
     * Turn the flows into a single {@link HappyPath}, which is:
     * <ul>
     * <li>A technical failure, if any of the flows is. It is the first one, with the others added to it as
     * {@link Throwable#getSuppressed() suppressed} exceptions</li>
     * <li>Otherwise sad, with every {@link Sad} object, if any of the flows is sad</li>
     * <li>Otherwise happy, with every {@link Happy} object. This includes the case that there are no flows</li>
     * </ul>
     *
     * @param <Happy> The type of happy object the flows may represent
     * @param <Sad>   The type of sad object the flows may represent
     * @return A {@link Collector} that produces a {@link HappyPath} that is only happy if all the flows are
     */
    @ApiFeature(since = VERSION_11_1_0, stability = BETA)
    public static <Happy, Sad> Collector<BusinessFlow<Happy, Sad>, ?, HappyPath<List<Happy>, List<Sad>>> toHappyPath() {
        return Collector.<BusinessFlow<Happy, Sad>, CollectedEndings<Happy, Sad>, HappyPath<List<Happy>, List<Sad>>>of(
                CollectedEndings::new, CollectedEndings::add, CollectedEndings::addAll, CollectedEndings::toHappyPath);
    }
}
