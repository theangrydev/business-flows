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

import java.util.ArrayList;
import java.util.List;

import static java.util.Collections.unmodifiableList;
import static java.util.Objects.requireNonNull;

/**
 * The {@link Endings} of the flows that have been added so far.
 */
record CollectedEndings<Happy, Sad>(List<Happy> happy, List<Sad> sad, List<Exception> technicalFailures) implements Endings<Happy, Sad> {

    CollectedEndings() {
        this(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    }

    static <Happy, Sad> HappyPath<Happy, List<Sad>> combine(List<BusinessFlow<?, Sad>> flows, Attempt<Happy> combiner) {
        CollectedEndings<Object, Sad> endings = new CollectedEndings<>();
        flows.forEach(endings::add);
        return endings.toHappyPath().map(allHappy -> requireNonNull(combiner.attempt(), "The combiner given to 'combine' returned null"));
    }

    void add(BusinessFlow<? extends Happy, ? extends Sad> flow) {
        flow.consume(happy::add, sad::add, technicalFailures::add);
    }

    CollectedEndings<Happy, Sad> addAll(CollectedEndings<Happy, Sad> later) {
        happy.addAll(later.happy);
        sad.addAll(later.sad);
        technicalFailures.addAll(later.technicalFailures);
        return this;
    }

    @Override
    public List<Happy> happy() {
        return unmodifiableList(happy);
    }

    @Override
    public List<Sad> sad() {
        return unmodifiableList(sad);
    }

    @Override
    public List<Exception> technicalFailures() {
        return unmodifiableList(technicalFailures);
    }

    HappyPath<List<Happy>, List<Sad>> toHappyPath() {
        if (!technicalFailures.isEmpty()) {
            return HappyPath.technicalFailure(firstTechnicalFailure());
        }
        return sad.isEmpty() ? HappyPath.happyPath(happy()) : HappyPath.sadPath(sad());
    }

    @SuppressWarnings({"ReferenceEquality", "PMD.CompareObjectsWithEquals"}) // The same exception can't suppress itself
    private Exception firstTechnicalFailure() {
        Exception first = technicalFailures.get(0);
        technicalFailures.stream().filter(other -> other != first).forEach(first::addSuppressed);
        return first;
    }
}
