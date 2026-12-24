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
import io.github.theangrydev.businessflows.PotentialFailure;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static io.github.theangrydev.businessflows.PotentialFailure.failure;
import static io.github.theangrydev.businessflows.PotentialFailure.success;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shown in docs/index.html.
 */
public class CheckoutExampleTest {

    enum Refusal { BASKET_IS_EMPTY, OUT_OF_STOCK, CARD_DECLINED }

    record Basket(String item, int quantity, String card) { }

    record Receipt(String item, int total) { }

    static class Checkout {

        final List<String> emails = new ArrayList<>();

        HappyPath<Receipt, Refusal> buy(Basket basket) {
            return HappyPath.<Basket, Refusal>happyPath(basket)
                    .attempt(this::isNotEmpty)
                    .attempt(this::isInStock)
                    .then(this::charge)
                    .peek(receipt -> emails.add("You bought " + receipt.item()));
        }

        private PotentialFailure<Refusal> isNotEmpty(Basket basket) {
            return basket.quantity() > 0 ? success() : failure(Refusal.BASKET_IS_EMPTY);
        }

        private PotentialFailure<Refusal> isInStock(Basket basket) {
            return basket.quantity() <= 5 ? success() : failure(Refusal.OUT_OF_STOCK);
        }

        private HappyPath<Receipt, Refusal> charge(Basket basket) {
            if (basket.card().equals("declined")) {
                return HappyPath.sadPath(Refusal.CARD_DECLINED);
            }
            return HappyPath.happyPath(new Receipt(basket.item(), basket.quantity() * 10));
        }
    }

    private final Checkout checkout = new Checkout();

    @Test
    public void buyingSomething() {
        HappyPath<Receipt, Refusal> purchase = checkout.buy(new Basket("teapot", 2, "good card"));

        assertThat(purchase.getHappy()).isEqualTo(new Receipt("teapot", 20));
        assertThat(checkout.emails).isEqualTo(List.of("You bought teapot"));
    }

    @Test
    public void aDeclinedCard() {
        HappyPath<Receipt, Refusal> purchase = checkout.buy(new Basket("teapot", 2, "declined"));

        assertThat(purchase.getSad()).isEqualTo(Refusal.CARD_DECLINED);
        assertThat(checkout.emails).isEqualTo(List.of());
    }

    @Test
    public void theFirstRefusalStopsTheFlow() {
        assertThat(checkout.buy(new Basket("teapot", 0, "declined")).getSad()).isEqualTo(Refusal.BASKET_IS_EMPTY);
        assertThat(checkout.buy(new Basket("teapot", 6, "declined")).getSad()).isEqualTo(Refusal.OUT_OF_STOCK);
    }
}
