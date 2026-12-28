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
public class SeatExampleTest {

    record Reservation(String seat, int price) { }

    record Ticket(String seat, String receipt) { }

    static class BoxOffice {

        HappyPath<Ticket, String> buy(String seat, String card) {
            return reserve(seat)
                    .then(reservation -> pay(card, reservation.price())
                            .map(receipt -> new Ticket(reservation.seat(), receipt)));
        }

        private HappyPath<Reservation, String> reserve(String seat) {
            return seat.equals("A1") ? HappyPath.sadPath("A1 is taken") : HappyPath.happyPath(new Reservation(seat, 30));
        }

        private HappyPath<String, String> pay(String card, int price) {
            return card.equals("declined") ? HappyPath.sadPath("card declined") : HappyPath.happyPath("paid " + price);
        }
    }

    private final BoxOffice boxOffice = new BoxOffice();

    @Test
    public void theTicketHasSomethingFromBothSteps() {
        assertThat(boxOffice.buy("B2", "good card").getHappy()).isEqualTo(new Ticket("B2", "paid 30"));
    }

    @Test
    public void eitherStepCanRefuse() {
        assertThat(boxOffice.buy("A1", "declined").getSad()).isEqualTo("A1 is taken");
        assertThat(boxOffice.buy("B2", "declined").getSad()).isEqualTo("card declined");
    }
}
