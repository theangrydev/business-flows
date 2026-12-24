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

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shown in docs/index.html.
 */
public class ExchangeRateExampleTest {

    interface RateService {
        double latest(String currency) throws IOException;
    }

    static class ExchangeRates {

        final List<String> log = new ArrayList<>();
        private final RateService service;
        private final Map<String, Double> yesterday = Map.of("EUR", 1.15);

        ExchangeRates(RateService service) {
            this.service = service;
        }

        HappyPath<Double, String> rate(String currency) {
            return HappyPath.<Double, String>happyAttempt(() -> service.latest(currency))
                    .ifTechnicalFailure()
                    .peek(failure -> log.add("Using yesterday's rate: " + failure.getMessage()))
                    .recover(failure -> yesterday.get(currency));
        }
    }

    @Test
    public void theServiceAnswers() {
        ExchangeRates rates = new ExchangeRates(currency -> 1.17);

        assertThat(rates.rate("EUR").getHappy()).isEqualTo(1.17);
        assertThat(rates.log).isEqualTo(List.of());
    }

    @Test
    public void theServiceIsDown() {
        ExchangeRates rates = new ExchangeRates(currency -> {throw new IOException("connection refused");});

        assertThat(rates.rate("EUR").getHappy()).isEqualTo(1.15);
        assertThat(rates.log).isEqualTo(List.of("Using yesterday's rate: connection refused"));
    }

    @Test
    public void theServiceIsDownAndThereIsNoOldRate() {
        ExchangeRates rates = new ExchangeRates(currency -> {throw new IOException("connection refused");});

        assertThat(rates.rate("JPY").getTechnicalFailure().getMessage()).isEqualTo("The recovery given to 'recover' returned null");
    }
}
