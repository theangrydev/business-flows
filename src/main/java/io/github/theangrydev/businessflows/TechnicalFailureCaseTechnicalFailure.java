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

import java.util.Optional;

import static java.util.Objects.requireNonNull;

/**
 * A {@link TechnicalFailureCaseTechnicalFailure} is a {@link TechnicalFailure} that is actually a {@link TechnicalFailureCase}.
 */
class TechnicalFailureCaseTechnicalFailure<Happy, Sad> extends TechnicalFailureCase<Happy, Sad> implements TechnicalFailure<Happy, Sad> {

    TechnicalFailureCaseTechnicalFailure(Exception technicalFailure) {
        super(technicalFailure);
    }

    @Override
    public Optional<Exception> toOptional() {
        return Optional.of(technicalFailure);
    }

    @Override
    public SadPath<Happy, Sad> ifSad() {
        return SadPath.technicalFailure(technicalFailure);
    }

    @Override
    public TechnicalFailure<Happy, Sad> then(Mapping<Exception, ? extends BusinessFlow<Happy, Sad>> action) {
        try {
            return requireNonNull(action.map(technicalFailure), "The action given to 'then' returned null").ifTechnicalFailure();
        } catch (Exception e) {
            return TechnicalFailure.technicalFailure(caughtWhileHandling(e, technicalFailure));
        }
    }

    @Override
    public TechnicalFailure<Happy, Sad> map(Mapping<Exception, Exception> mapping) {
        try {
            return TechnicalFailure.technicalFailure(requireNonNull(mapping.map(technicalFailure), "The mapping given to 'map' returned null"));
        } catch (Exception e) {
            return TechnicalFailure.technicalFailure(caughtWhileHandling(e, technicalFailure));
        }
    }

    @Override
    public HappyPath<Happy, Sad> recover(Mapping<Exception, Happy> recovery) {
        try {
            return HappyPath.happyPath(requireNonNull(recovery.map(technicalFailure), "The recovery given to 'recover' returned null"));
        } catch (Exception e) {
            return HappyPath.technicalFailure(caughtWhileHandling(e, technicalFailure));
        }
    }

    @Override
    public HappyPath<Happy, Sad> recover(Attempt<Happy> recovery) {
        try {
            return HappyPath.happyPath(requireNonNull(recovery.attempt(), "The recovery given to 'recover' returned null"));
        } catch (Exception e) {
            return HappyPath.technicalFailure(caughtWhileHandling(e, technicalFailure));
        }
    }

    @Override
    public SadPath<Happy, Sad> mapToSadPath(Mapping<Exception, Sad> mapping) {
        try {
            return SadPath.sadPath(requireNonNull(mapping.map(technicalFailure), "The mapping given to 'mapToSadPath' returned null"));
        } catch (Exception e) {
            return SadPath.technicalFailure(caughtWhileHandling(e, technicalFailure));
        }
    }

    @Override
    public SadPath<Happy, Sad> mapToSadPath(Attempt<Sad> mapping) {
        try {
            return SadPath.sadPath(requireNonNull(mapping.attempt(), "The mapping given to 'mapToSadPath' returned null"));
        } catch (Exception e) {
            return SadPath.technicalFailure(caughtWhileHandling(e, technicalFailure));
        }
    }

    @Override
    public TechnicalFailure<Happy, Sad> peek(Peek<Exception> peek) {
        try {
            peek.peek(technicalFailure);
            return this;
        } catch (Exception e) {
            return TechnicalFailure.technicalFailure(caughtWhileHandling(e, technicalFailure));
        }
    }

    @Override
    public TechnicalFailure<Happy, Sad> throwIt() throws Exception {
        throw technicalFailure;
    }

    @Override
    public TechnicalFailure<Happy, Sad> throwItAsARuntimeException() throws RuntimeException {
        throw new RuntimeException(technicalFailure);
    }

    @Override
    public HappyPath<Happy, Sad> ifHappy() {
        return HappyPath.technicalFailure(technicalFailure);
    }
}
