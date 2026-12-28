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
import java.util.Set;
import java.util.stream.Stream;

/**
 * A flow ends with one {@link Exception}. When there were others, they are kept as suppressed exceptions of it.
 */
final class SuppressedExceptions {

    /**
     * Something that is tried again and again, such as a recovery in a loop, would otherwise hold on to every
     * {@link Exception} there ever was.
     */
    private static final int LONGEST_CHAIN = 100;

    private SuppressedExceptions() {
        // This class only has static methods
    }

    /**
     * Add each of the other {@link Exception}s as a suppressed one, unless one of the two can already be found from the
     * other, because it would then be there twice, or the two would go round in a circle.
     *
     * @param exception The {@link Exception} to end with
     * @param others    The {@link Exception}s that would be lost
     * @return The {@link Exception} to end with
     */
    static Exception keep(Exception exception, List<Exception> others) {
        Set<Throwable> kept = nothingFound();
        findAll(exception, kept);
        for (Exception other : others) {
            Set<Throwable> found = nothingFound();
            if (other != null && !kept.contains(other) && findAll(other, found) < LONGEST_CHAIN && !found.contains(exception)) {
                exception.addSuppressed(other);
                kept.addAll(found);
            }
        }
        return exception;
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
