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
package api.examples;

import io.github.theangrydev.businessflows.HappyPath;
import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shown in README.md.
 */
public class DeliveryExampleTest {

    enum AddressProblem { UNKNOWN_POSTCODE }

    record TooHeavy(int limit) { }

    static class Deliveries {

        HappyPath<Integer, String> price(String postcode, int kilos) {
            return town(postcode)
                    .ifSad().map(problem -> "we don't know that postcode").ifHappy()
                    .then(town -> courier(town, kilos)
                            .ifSad().map(tooHeavy -> "the limit is " + tooHeavy.limit() + " kg").ifHappy());
        }

        private HappyPath<String, AddressProblem> town(String postcode) {
            return postcode.equals("LS1") ? HappyPath.happyPath("Leeds") : HappyPath.sadPath(AddressProblem.UNKNOWN_POSTCODE);
        }

        private HappyPath<Integer, TooHeavy> courier(String town, int kilos) {
            return kilos > 20 ? HappyPath.sadPath(new TooHeavy(20)) : HappyPath.happyPath(town.length() + kilos);
        }
    }

    private final Deliveries deliveries = new Deliveries();

    @Test
    public void aParcel() {
        assertThat(deliveries.price("LS1", 2).getHappy()).isEqualTo(7);
    }

    @Test
    public void eitherStepCanRefuse() {
        assertThat(deliveries.price("XX1", 21).getSad()).isEqualTo("we don't know that postcode");
        assertThat(deliveries.price("LS1", 21).getSad()).isEqualTo("the limit is 20 kg");
    }
}
