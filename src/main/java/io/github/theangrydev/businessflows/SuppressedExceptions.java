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

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * A flow ends with one {@link Exception}. When there were others, they are kept as suppressed exceptions of it.
 */
final class SuppressedExceptions {

    /**
     * An {@link Exception} can live for as long as the program does, for example in a constant, and a recovery can be
     * tried again and again in a loop. Without a limit, they would hold on to every {@link Exception} there ever was.
     */
    private static final int ENOUGH = 100;

    private SuppressedExceptions() {
        // This class only has static methods
    }

    /**
     * Keep the {@link Exception} that was being handled when a new one was thrown. Nothing is added if one of the two
     * can already be found from the other: it would then be there twice, or the two would go round in a circle.
     *
     * @param exception The new {@link Exception}
     * @param handled   The {@link Exception} that would be lost
     * @return The new {@link Exception}
     */
    static Exception keep(Exception exception, Exception handled) {
        Set<Throwable> behindHandled = nothingFound();
        boolean shortEnough = findAll(handled, behindHandled) < ENOUGH;
        if (handled != null && shortEnough && hasRoom(exception) && !behindHandled.contains(exception)) {
            add(handled, exception, everythingFrom(exception));
        }
        return exception;
    }

    /**
     * Join several technical failures. Those that can already be found from the first one are not added again.
     *
     * @param technicalFailures The {@link Exception}s, which can include null
     * @return The first one that is not null, with the others added to it as suppressed exceptions
     */
    static Exception join(List<Exception> technicalFailures) {
        List<Exception> known = technicalFailures.stream().filter(Objects::nonNull).toList();
        if (known.isEmpty()) {
            return null;
        }
        Exception first = known.get(0);
        if (hasRoom(first)) {
            Set<Throwable> kept = everythingFrom(first);
            known.forEach(other -> add(other, first, kept));
        }
        return first;
    }

    private static boolean hasRoom(Exception exception) {
        return exception.getSuppressed().length < ENOUGH;
    }

    private static void add(Exception other, Exception exception, Set<Throwable> kept) {
        if (!kept.contains(other)) {
            exception.addSuppressed(other);
            findAll(other, kept);
        }
    }

    private static Set<Throwable> everythingFrom(Exception exception) {
        Set<Throwable> found = nothingFound();
        findAll(exception, found);
        return found;
    }

    private static Set<Throwable> nothingFound() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    /**
     * Find the causes and the suppressed exceptions, then theirs, and so on. This is a loop because a method that calls
     * itself could run out of stack.
     *
     * @return The length of the longest chain
     */
    private static int findAll(Throwable start, Set<Throwable> found) {
        int length = 0;
        List<Throwable> next = Stream.ofNullable(start).toList();
        while (!next.isEmpty()) {
            next = next.stream().filter(found::add).flatMap(SuppressedExceptions::causeAndSuppressed).toList();
            length++;
        }
        return length;
    }

    private static Stream<Throwable> causeAndSuppressed(Throwable throwable) {
        return Stream.concat(Stream.ofNullable(throwable.getCause()), Stream.of(throwable.getSuppressed()));
    }
}
