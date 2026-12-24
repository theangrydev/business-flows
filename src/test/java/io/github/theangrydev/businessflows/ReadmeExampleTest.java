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

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The before and after example in README.md: keep the two orderPage methods the same as the ones there.
 */
public class ReadmeExampleTest {

    private static class Order {
        private final String id;

        Order(String id) {
            this.id = id;
        }
    }

    private static class CardDeclinedException extends Exception {
        private static final long serialVersionUID = 1L;

        CardDeclinedException(String message) {
            super(message);
        }
    }

    private interface Shop {
        String orderPage(String orderId);
    }

    private static class Before implements Shop {

        @Override
        public String orderPage(String orderId) {
            try {
                Order order = findOrder(orderId);
                if (order == null) {
                    return "Sorry: there is no order " + orderId;
                }
                return "Paid: " + pay(order);
            } catch (CardDeclinedException e) {
                return "Sorry: " + e.getMessage();
            } catch (Exception e) {
                return "Something went wrong";
            }
        }

        private Order findOrder(String orderId) throws IOException {
            if ("offline".equals(orderId)) {
                throw new IOException("The database is offline");
            }
            return "missing".equals(orderId) ? null : new Order(orderId);
        }

        private String pay(Order order) throws CardDeclinedException {
            if ("declined".equals(order.id)) {
                throw new CardDeclinedException("your card was declined");
            }
            return "receipt for " + order.id;
        }
    }

    private static class After implements Shop {

        @Override
        public String orderPage(String orderId) {
            return HappyPath.happyPathAttempt(() -> findOrder(orderId))
                    .then(order -> pay(order))
                    .join(
                            receipt -> "Paid: " + receipt,
                            reason -> "Sorry: " + reason,
                            technicalFailure -> "Something went wrong");
        }

        private HappyPath<Order, String> findOrder(String orderId) throws IOException {
            if ("offline".equals(orderId)) {
                throw new IOException("The database is offline");
            }
            return "missing".equals(orderId) ? HappyPath.sadPath("there is no order " + orderId) : HappyPath.happyPath(new Order(orderId));
        }

        private HappyPath<String, String> pay(Order order) {
            return "declined".equals(order.id) ? HappyPath.sadPath("your card was declined") : HappyPath.happyPath("receipt for " + order.id);
        }
    }

    @Test
    public void bothVersionsGiveTheSamePages() {
        for (Shop shop : new Shop[]{new Before(), new After()}) {
            assertThat(shop.orderPage("123")).isEqualTo("Paid: receipt for 123");
            assertThat(shop.orderPage("missing")).isEqualTo("Sorry: there is no order missing");
            assertThat(shop.orderPage("declined")).isEqualTo("Sorry: your card was declined");
            assertThat(shop.orderPage("offline")).isEqualTo("Something went wrong");
        }
    }
}
