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

import org.assertj.core.api.WithAssertions;
import org.junit.Test;

import java.util.List;

import static io.github.theangrydev.businessflows.PotentialFailure.failure;
import static io.github.theangrydev.businessflows.PotentialFailure.success;
import static java.lang.String.format;


public class BusinessFlowsTest implements WithAssertions {

    private class Sad {
    }

    private class Happy {

    }

    @Test
    public void getBiasThatIsPresentReturnsIt() {
        Happy expectedHappy = new Happy();

        Happy actualHappy = HappyPath.happyPath(expectedHappy)
                .get();

        assertThat(actualHappy).isSameAs(expectedHappy);
    }

    @Test
    public void getBiasThatIsNotPresentThrowsIllegalStateException() {
        Sad sad = new Sad();
        assertThatThrownBy(() -> SadPath.sadPath(sad).ifHappy().get())
            .isInstanceOf(IllegalStateException.class)
            .hasMessage(format("Not present. This is: 'Sad: %s'.", sad));
    }

    @Test
    public void orElseBiasThatIsPresentReturnsIt() {
        Happy expectedHappy = new Happy();

        Happy actualHappy = HappyPath.happyPath(expectedHappy).orElse(new Happy());

        assertThat(actualHappy).isSameAs(expectedHappy);
    }

    @Test
    public void orElseBiasThatIsNotPresentReturnsTheAlternative() {
        Happy expectedHappy = new Happy();
        Happy actualHappy = SadPath.<Happy, Sad>sadPath(new Sad()).ifHappy().orElse(expectedHappy);

        assertThat(actualHappy).isEqualTo(expectedHappy);
    }

    @Test
    public void orElseGetBiasThatIsNotPresentReturnsTheAlternative() {
        Happy expectedHappy = new Happy();
        Happy actualHappy = SadPath.<Happy, Sad>sadPath(new Sad()).ifHappy().orElseGet(() -> expectedHappy);

        assertThat(actualHappy).isEqualTo(expectedHappy);
    }

    @Test
    public void validateWithMultipleFailureTurnsSad() {
        Sad firstSad = new Sad();
        Sad secondSad = new Sad();

        List<Sad> actualSads = ValidationPath.validateAll(new Happy(), happy -> failure(firstSad), happy -> failure(secondSad))
                .ifSad().get();

        assertThat(actualSads).containsExactly(firstSad, secondSad);
    }

    @Test
    public void validationPathKeepsEveryFailureInAList() {
        Sad firstSad = new Sad();
        Sad secondSad = new Sad();

        List<Sad> actualSads = ValidationPath.<Happy, Sad>validationPath(new Happy())
                .validateAll(ValidationPath.validators(happy -> failure(firstSad), happy -> failure(secondSad)))
                .getSad();

        assertThat(actualSads).containsExactly(firstSad, secondSad);
    }

    @Test
    public void validateWithMultiplePassesStaysHappy() {
        Happy originalHappy = new Happy();

        Happy actualHappy = ValidationPath.validateAll(originalHappy, happy -> success(), happy -> success())
                .get();

        assertThat(actualHappy).isSameAs(originalHappy);
    }
}
