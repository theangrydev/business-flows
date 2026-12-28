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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shown in README.md.
 */
public class OldGatewayExampleTest {

    enum Refusal { CARD_DECLINED, CARD_EXPIRED }

    static class CardDeclinedException extends Exception {
        private static final long serialVersionUID = 1L;
    }

    static class CardExpiredException extends Exception {
        private static final long serialVersionUID = 1L;
    }

    static class OldGateway {

        String charge(String card) throws Exception {
            return switch (card) {
                case "declined" -> throw new CardDeclinedException();
                case "expired" -> throw new CardExpiredException();
                case "unlucky" -> throw new IOException("connection lost");
                default -> "receipt 123";
            };
        }
    }

    static class Payments {

        private final OldGateway oldGateway = new OldGateway();

        HappyPath<String, Refusal> charge(String card) {
            return HappyPath.<String, Refusal>happyAttempt(() -> oldGateway.charge(card))
                    .ifTechnicalFailure().mapToSadPath(CardDeclinedException.class, declined -> Refusal.CARD_DECLINED)
                    .ifTechnicalFailure().mapToSadPath(CardExpiredException.class, expired -> Refusal.CARD_EXPIRED)
                    .ifHappy();
        }
    }

    private final Payments payments = new Payments();

    @Test
    public void aGoodCard() {
        assertThat(payments.charge("good card").getHappy()).isEqualTo("receipt 123");
    }

    @Test
    public void theExceptionsWeExpectAreRefusals() {
        assertThat(payments.charge("declined").getSad()).isEqualTo(Refusal.CARD_DECLINED);
        assertThat(payments.charge("expired").getSad()).isEqualTo(Refusal.CARD_EXPIRED);
    }

    @Test
    public void anyOtherExceptionIsStillATechnicalFailure() {
        assertThat(payments.charge("unlucky").getTechnicalFailure()).hasMessage("connection lost");
    }
}
