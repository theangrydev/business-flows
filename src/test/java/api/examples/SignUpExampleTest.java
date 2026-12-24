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

import io.github.theangrydev.businessflows.PotentialFailure;
import io.github.theangrydev.businessflows.ValidationPath;
import org.junit.Test;

import java.util.List;
import java.util.Set;

import static io.github.theangrydev.businessflows.PotentialFailure.failure;
import static io.github.theangrydev.businessflows.PotentialFailure.success;
import static io.github.theangrydev.businessflows.ValidationPath.validators;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shown in docs/index.html.
 */
public class SignUpExampleTest {

    record SignUp(String name, String email, int age) { }

    static class SignUpPage {

        private final Set<String> takenEmails = Set.of("taken@example.com");

        String submit(SignUp form) {
            return ValidationPath.validateAll(form, this::hasAName, this::hasAnEmail, this::isAnAdult)
                    .validateAll(validators(this::emailIsFree))
                    .join(
                            valid -> "Welcome, " + valid.name(),
                            problems -> "Please fix: " + String.join(", ", problems),
                            technicalFailure -> "Something went wrong, please try again");
        }

        private PotentialFailure<String> hasAName(SignUp form) {
            return form.name().isBlank() ? failure("name is empty") : success();
        }

        private PotentialFailure<String> hasAnEmail(SignUp form) {
            return form.email().contains("@") ? success() : failure("email is not valid");
        }

        private PotentialFailure<String> isAnAdult(SignUp form) {
            return form.age() >= 18 ? success() : failure("you must be 18 or over");
        }

        private PotentialFailure<String> emailIsFree(SignUp form) {
            return takenEmails.contains(form.email()) ? failure("email is already registered") : success();
        }
    }

    private final SignUpPage page = new SignUpPage();

    @Test
    public void aValidFormIsAccepted() {
        assertThat(page.submit(new SignUp("Ada", "ada@example.com", 36))).isEqualTo("Welcome, Ada");
    }

    @Test
    public void everyProblemIsReportedAtOnce() {
        assertThat(page.submit(new SignUp("", "ada", 12))).isEqualTo("Please fix: name is empty, email is not valid, you must be 18 or over");
    }

    @Test
    public void theSecondRoundOnlyRunsWhenTheFirstPasses() {
        assertThat(page.submit(new SignUp("Ada", "taken@example.com", 36))).isEqualTo("Please fix: email is already registered");
        assertThat(page.submit(new SignUp("", "taken@example.com", 36))).isEqualTo("Please fix: name is empty");
    }

    @Test
    public void theProblemsAreAList() {
        List<String> problems = ValidationPath.validateAll(new SignUp("", "ada", 36), page::hasAName, page::hasAnEmail).getSad();

        assertThat(problems).isEqualTo(List.of("name is empty", "email is not valid"));
    }
}
