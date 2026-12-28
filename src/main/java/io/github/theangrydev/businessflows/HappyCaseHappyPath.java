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
import java.util.Optional;

import static io.github.theangrydev.businessflows.TechnicalFailureCase.caught;
import static java.util.Objects.requireNonNull;

/**
 * A {@link HappyCaseHappyPath} is a {@link HappyPath} that is actually a {@link HappyCase}.
 */
class HappyCaseHappyPath<Happy, Sad> extends HappyCase<Happy, Sad> implements HappyPath<Happy, Sad> {

    HappyCaseHappyPath(Happy happy) {
        super(happy);
    }

    @Override
    public Optional<Happy> toOptional() {
        return Optional.of(happy);
    }

    @Override
    public TechnicalFailure<Happy, Sad> ifTechnicalFailure() {
        return TechnicalFailure.happyPath(happy);
    }

    @Override
    public SadPath<Happy, Sad> ifSad() {
        return SadPath.happyPath(happy);
    }

    @Override
    public <NewHappy> HappyPath<NewHappy, Sad> then(Mapping<Happy, ? extends BusinessFlow<NewHappy, Sad>> action) {
        try {
            return requireNonNull(action.map(happy), "The action given to 'then' returned null").ifHappy();
        } catch (Exception e) {
            return HappyPath.technicalFailure(caught(e));
        }
    }

    @Override
    public <NewHappy> HappyPath<NewHappy, Sad> map(Mapping<Happy, NewHappy> mapping) {
        try {
            return HappyPath.happyPath(requireNonNull(mapping.map(happy), "The mapping given to 'map' returned null"));
        } catch (Exception e) {
            return HappyPath.technicalFailure(caught(e));
        }
    }

    @Override
    public HappyPath<Happy, Sad> peek(Peek<Happy> peek) {
        try {
            peek.peek(happy);
            return this;
        } catch (Exception e) {
            return HappyPath.technicalFailure(caught(e));
        }
    }

    @Override
    public HappyPath<Happy, Sad> attempt(ActionThatMightFail<Happy, Sad> actionThatMightFail) {
        try {
            return requireNonNull(actionThatMightFail.attempt(happy), "The action given to 'attempt' returned null").toHappyPath(happy);
        } catch (Exception e) {
            return HappyPath.technicalFailure(caught(e));
        }
    }

    @Override
    public HappyPath<Happy, Sad> attemptAll(List<? extends ActionThatMightFail<Happy, Sad>> actionsThatMightFail) {
        try {
            HappyPath<Happy, Sad> result = this;
            for (ActionThatMightFail<Happy, Sad> actionThatMightFail : actionsThatMightFail) {
                result = result.attempt(actionThatMightFail);
            }
            return result;
        } catch (Exception e) {
            return HappyPath.technicalFailure(caught(e));
        }
    }
}
