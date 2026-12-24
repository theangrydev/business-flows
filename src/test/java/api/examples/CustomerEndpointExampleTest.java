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

import java.sql.SQLException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shown in docs/index.html.
 */
public class CustomerEndpointExampleTest {

    record Customer(String id, String name, String owner) { }

    record Response(int status, String body) { }

    interface Customers {
        Optional<Customer> find(String id) throws SQLException;
    }

    static class CustomerEndpoint {

        private final Customers customers;

        CustomerEndpoint(Customers customers) {
            this.customers = customers;
        }

        Response get(String id, String user) {
            return HappyPath.<Optional<Customer>, Response>happyAttempt(() -> customers.find(id))
                    .then(found -> found.map(HappyPath::<Customer, Response>happyPath)
                            .orElse(HappyPath.sadPath(new Response(404, "No such customer"))))
                    .then(customer -> allowed(customer, user))
                    .join(
                            customer -> new Response(200, customer.name()),
                            refusal -> refusal,
                            technicalFailure -> new Response(500, "Please try again later"));
        }

        private HappyPath<Customer, Response> allowed(Customer customer, String user) {
            return customer.owner().equals(user)
                    ? HappyPath.happyPath(customer)
                    : HappyPath.sadPath(new Response(403, "Not your customer"));
        }
    }

    private final CustomerEndpoint endpoint = new CustomerEndpoint(id -> switch (id) {
        case "1" -> Optional.of(new Customer("1", "Acme", "ada"));
        case "broken" -> throw new SQLException("connection lost");
        default -> Optional.empty();
    });

    @Test
    public void eachEndingHasItsOwnStatus() {
        assertThat(endpoint.get("1", "ada")).isEqualTo(new Response(200, "Acme"));
        assertThat(endpoint.get("1", "bob")).isEqualTo(new Response(403, "Not your customer"));
        assertThat(endpoint.get("2", "ada")).isEqualTo(new Response(404, "No such customer"));
        assertThat(endpoint.get("broken", "ada")).isEqualTo(new Response(500, "Please try again later"));
    }
}
