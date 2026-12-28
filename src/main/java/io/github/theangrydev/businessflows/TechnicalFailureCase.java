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

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.function.Consumer;
import java.util.function.Function;

import static io.github.theangrydev.businessflows.SuppressedExceptions.keep;
import static java.lang.String.format;
import static java.util.Collections.singletonList;

/**
 * A {@link TechnicalFailureCase} is a {@link BusinessCase} that is actually in an unexpected exceptional state.
 */
class TechnicalFailureCase<Happy, Sad> implements BusinessCase<Happy, Sad> {

    private static final System.Logger LOGGER = System.getLogger("io.github.theangrydev.businessflows");

    final Exception technicalFailure;

    TechnicalFailureCase(Exception technicalFailure) {
        this.technicalFailure = technicalFailure;
    }

    /**
     * Every step passes the {@link Exception} it catches through here, before turning it into a technical failure.
     * Throwing an {@link InterruptedException} clears the interrupt flag of the thread, so it has to be set again for
     * the code further up to find out that it was asked to stop.
     * The exception is also logged at debug level, because a flow that nobody ends would hide it.
     *
     * @param exception The {@link Exception} that was just caught on this thread
     * @return The same {@link Exception}
     */
    static Exception caught(Exception exception) {
        if (exception instanceof InterruptedException) {
            Thread.currentThread().interrupt();
        }
        LOGGER.log(System.Logger.Level.DEBUG, "Caught an exception in a business flow", exception);
        return exception;
    }

    /**
     * For a step that handles a technical failure and goes wrong itself. The flow ends with the new {@link Exception},
     * and keeps the one that was being handled as a suppressed exception of it.
     *
     * @param exception The {@link Exception} that was just caught on this thread
     * @param handled   The technical failure that was being handled
     * @return The {@link Exception} that was just caught
     */
    static Exception caughtWhileHandling(Exception exception, Exception handled) {
        return keep(caught(exception), singletonList(handled));
    }

    /**
     * {@return what to throw if something is asked for that is not present, because of this technical failure}
     */
    IllegalStateException notPresent() {
        return new IllegalStateException(format("Not present. This is: '%s'.", this), technicalFailure);
    }

    @Override
    public PotentialFailure<Sad> toPotentialFailure(Function<Exception, Sad> technicalFailureMapping) {
        return PotentialFailure.failure(technicalFailureMapping.apply(technicalFailure));
    }

    @Override
    public <Result> Result join(Mapping<Happy, Result> happyJoiner, Mapping<Sad, Result> sadJoiner, Function<Exception, Result> technicalFailureJoiner) {
        return technicalFailureJoiner.apply(technicalFailure);
    }

    @Override
    public <Result> Result joinOrThrow(Mapping<Happy, Result> happyJoiner, Mapping<Sad, Result> sadJoiner) throws Exception {
        throw technicalFailure;
    }

    @Override
    public void consumeOrThrow(Peek<Happy> happyConsumer, Peek<Sad> sadConsumer) throws Exception {
        throw technicalFailure;
    }

    @Override
    public void consume(Peek<Happy> happyConsumer, Peek<Sad> sadConsumer, Consumer<Exception> technicalFailureConsumer) {
        technicalFailureConsumer.accept(technicalFailure);
    }

    @Override
    public String toString() {
        StringWriter stringWriter = new StringWriter();
        technicalFailure.printStackTrace(new PrintWriter(stringWriter));
        String stackTrace = stringWriter.toString();
        return "Technical Failure: " + stackTrace;
    }
}
