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
 * Shown in docs/index.html.
 */
public class SessionExampleTest {

    enum Problem { EXPIRED, BANNED }

    record Session(String user, boolean renewed) { }

    static class Sessions {

        HappyPath<Session, Problem> resume(String token) {
            return open(token)
                    .ifSad()
                    .then(problem -> problem == Problem.EXPIRED ? renew(token) : HappyPath.sadPath(problem))
                    .ifHappy();
        }

        private HappyPath<Session, Problem> open(String token) {
            return switch (token) {
                case "old" -> HappyPath.sadPath(Problem.EXPIRED);
                case "bad" -> HappyPath.sadPath(Problem.BANNED);
                default -> HappyPath.happyPath(new Session("ada", false));
            };
        }

        private HappyPath<Session, Problem> renew(String token) {
            return HappyPath.happyPath(new Session("ada", true));
        }
    }

    private final Sessions sessions = new Sessions();

    @Test
    public void onlyAnExpiredSessionIsRenewed() {
        assertThat(sessions.resume("good").getHappy()).isEqualTo(new Session("ada", false));
        assertThat(sessions.resume("old").getHappy()).isEqualTo(new Session("ada", true));
        assertThat(sessions.resume("bad").getSad()).isEqualTo(Problem.BANNED);
    }
}
