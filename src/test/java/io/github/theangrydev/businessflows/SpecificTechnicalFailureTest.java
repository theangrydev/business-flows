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

import org.junit.Test;

import java.io.FileNotFoundException;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Handling one type of technical failure, and leaving the others as they are.
 */
public class SpecificTechnicalFailureTest {

    @Test
    public void recoverFromTheTypeAndItsSubtypes() {
        assertThat(broken(new IOException("gone")).recover(IOException.class, IOException::getMessage).getHappy()).isEqualTo("gone");
        assertThat(broken(new FileNotFoundException("gone")).recover(IOException.class, IOException::getMessage).getHappy()).isEqualTo("gone");
    }

    @Test
    public void doNotRecoverFromAnotherType() {
        Exception other = new IllegalStateException();

        assertThat(broken(other).recover(IOException.class, IOException::getMessage).getTechnicalFailure()).isSameAs(other);
    }

    @Test
    public void mapTheTypeAndItsSubtypesToSad() {
        assertThat(broken(new IOException("gone")).mapToSadPath(IOException.class, IOException::getMessage).getSad()).isEqualTo("gone");
        assertThat(broken(new FileNotFoundException("gone")).mapToSadPath(IOException.class, IOException::getMessage).getSad()).isEqualTo("gone");
    }

    @Test
    public void doNotMapAnotherTypeToSad() {
        Exception other = new IllegalStateException();

        assertThat(broken(other).mapToSadPath(IOException.class, IOException::getMessage).getTechnicalFailure()).isSameAs(other);
    }

    @Test
    public void happyAndSadStayAsTheyAre() {
        TechnicalFailure<String, String> happy = TechnicalFailure.happyPath("happy");
        TechnicalFailure<String, String> sad = TechnicalFailure.sadPath("sad");

        assertThat(happy.recover(IOException.class, e -> "recovered").getHappy()).isEqualTo("happy");
        assertThat(happy.mapToSadPath(IOException.class, e -> "mapped").getHappy()).isEqualTo("happy");
        assertThat(sad.recover(IOException.class, e -> "recovered").getSad()).isEqualTo("sad");
        assertThat(sad.mapToSadPath(IOException.class, e -> "mapped").getSad()).isEqualTo("sad");
    }

    private static TechnicalFailure<String, String> broken(Exception technicalFailure) {
        return TechnicalFailure.technicalFailure(technicalFailure);
    }
}
