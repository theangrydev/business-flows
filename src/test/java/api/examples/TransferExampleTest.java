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
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Shown in README.md.
 */
public class TransferExampleTest {

    static class TransferRefusedException extends Exception {
        private static final long serialVersionUID = 1L;

        TransferRefusedException(String reason) {
            super(reason);
        }
    }

    /**
     * Like most of them, it only rolls back if there is an exception.
     */
    static class Database {

        private Map<String, Integer> balances = new HashMap<>(Map.of("savings", 100, "holiday", 0));

        <Result> Result inTransaction(Callable<Result> work) throws Exception {
            Map<String, Integer> before = new HashMap<>(balances);
            try {
                return work.call();
            } catch (Exception e) {
                balances = before;
                throw e;
            }
        }
    }

    static class Bank {

        private final Database database = new Database();

        String transfer(int amount, String from, String to) throws Exception {
            return database.inTransaction(() ->
                withdraw(amount, from)
                    .then(money -> deposit(money, to))
                    .joinOrThrow(
                        receipt -> receipt,
                        reason -> {throw new TransferRefusedException(reason);}));
        }

        private HappyPath<Integer, String> withdraw(int amount, String from) {
            int left = database.balances.merge(from, -amount, Integer::sum);
            return left < 0 ? HappyPath.sadPath("not enough in " + from) : HappyPath.happyPath(amount);
        }

        private HappyPath<String, String> deposit(int amount, String to) {
            if (to.equals("broken")) {
                return HappyPath.technicalFailure(new IOException("connection lost"));
            }
            int balance = database.balances.merge(to, amount, Integer::sum);
            return HappyPath.happyPath(to + " now has " + balance);
        }
    }

    private final Bank bank = new Bank();

    @Test
    public void aTransfer() throws Exception {
        assertThat(bank.transfer(30, "savings", "holiday")).isEqualTo("holiday now has 30");
        assertThat(bank.database.balances).isEqualTo(Map.of("savings", 70, "holiday", 30));
    }

    @Test
    public void aRefusalRollsBack() {
        assertThatThrownBy(() -> bank.transfer(101, "savings", "holiday")).isInstanceOf(TransferRefusedException.class).hasMessage("not enough in savings");
        assertThat(bank.database.balances).isEqualTo(Map.of("savings", 100, "holiday", 0));
    }

    @Test
    public void aTechnicalFailureRollsBack() {
        assertThatThrownBy(() -> bank.transfer(30, "savings", "broken")).isInstanceOf(IOException.class).hasMessage("connection lost");
        assertThat(bank.database.balances).isEqualTo(Map.of("savings", 100, "holiday", 0));
    }
}
