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

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The exceptions that a flow catches are logged at debug level, which java.util.logging calls FINE and leaves out
 * unless it is asked for.
 */
public class LoggingTest {

    private final Logger logger = Logger.getLogger("io.github.theangrydev.businessflows");
    private final List<LogRecord> records = new ArrayList<>();
    private final Handler handler = new Handler() {
        @Override
        public void publish(LogRecord record) {
            records.add(record);
        }

        @Override
        public void flush() {
            // Nothing is held back
        }

        @Override
        public void close() {
            // Nothing is open
        }
    };

    @Before
    public void listen() {
        logger.addHandler(handler);
    }

    @After
    public void stopListening() {
        logger.removeHandler(handler);
        logger.setLevel(null);
    }

    @Test
    public void nothingIsLoggedByDefault() {
        assertThat(anExceptionInAFlow(new Exception()).isTechnicalFailure()).isTrue();

        assertThat(records).isEmpty();
    }

    @Test
    public void caughtExceptionsAreLoggedAtDebugLevel() {
        logger.setLevel(Level.FINE);
        Exception exception = new Exception();

        assertThat(anExceptionInAFlow(exception).isTechnicalFailure()).isTrue();

        assertThat(records).hasSize(1);
        assertThat(records.get(0).getLevel()).isEqualTo(Level.FINE);
        assertThat(records.get(0).getMessage()).isEqualTo("Caught an exception in a business flow");
        assertThat(records.get(0).getThrown()).isSameAs(exception);
    }

    @Test
    public void aNullFlowInACollectionIsLogged() {
        logger.setLevel(Level.FINE);

        assertThat(Stream.of((HappyPath<String, String>) null).collect(FlowCollectors.toHappyPath()).isTechnicalFailure()).isTrue();

        assertThat(records).hasSize(1);
        assertThat(records.get(0).getThrown()).isInstanceOf(NullPointerException.class);
    }

    @Test
    public void aNullListOfAttemptsIsLogged() {
        logger.setLevel(Level.FINE);

        assertThat(HappyPath.<String, String>happyPath("happy").attemptAll(null).isTechnicalFailure()).isTrue();

        assertThat(records).hasSize(1);
        assertThat(records.get(0).getThrown()).isInstanceOf(NullPointerException.class);
    }

    private static HappyPath<String, String> anExceptionInAFlow(Exception exception) {
        return HappyPath.<String, String>happyPath("happy").map(happy -> {throw exception;});
    }
}
