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

import io.github.theangrydev.businessflows.Endings;
import io.github.theangrydev.businessflows.HappyPath;
import org.junit.Test;

import java.util.List;

import static io.github.theangrydev.businessflows.FlowCollectors.toEndings;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shown in README.md.
 */
public class ImportExampleTest {

    record Product(String name, int price) { }

    static class ProductImport {

        Endings<Product, String> run(List<String> lines) {
            return lines.stream()
                    .map(this::parse)
                    .collect(toEndings());
        }

        private HappyPath<Product, String> parse(String line) {
            String[] columns = line.split(",", -1);
            if (columns.length != 2) {
                return HappyPath.sadPath(line + ": expected a name and a price");
            }
            return HappyPath.happyAttempt(
                    () -> new Product(columns[0], Integer.parseInt(columns[1])),
                    failure -> line + ": the price is not a number");
        }
    }

    @Test
    public void oneBadLineDoesNotStopTheRest() {
        Endings<Product, String> endings = new ProductImport().run(List.of("teapot,20", "mug", "spoon,cheap", "kettle,35"));

        assertThat(endings.happy()).containsExactly(new Product("teapot", 20), new Product("kettle", 35));
        assertThat(endings.sad()).containsExactly("mug: expected a name and a price", "spoon,cheap: the price is not a number");
        assertThat(endings.technicalFailures()).isEmpty();
    }
}
