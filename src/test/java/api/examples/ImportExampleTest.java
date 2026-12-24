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

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shown in docs/index.html.
 */
public class ImportExampleTest {

    record Product(String name, int price) { }

    static class ProductImport {

        final List<Product> imported = new ArrayList<>();
        final List<String> rejected = new ArrayList<>();
        final List<String> failed = new ArrayList<>();

        void run(List<String> lines) {
            for (String line : lines) {
                parse(line).consume(
                        imported::add,
                        rejected::add,
                        failure -> failed.add(line + ": " + failure.getMessage()));
            }
        }

        private HappyPath<Product, String> parse(String line) {
            String[] columns = line.split(",");
            if (columns.length != 2) {
                return HappyPath.sadPath(line + ": expected a name and a price");
            }
            return HappyPath.happyAttempt(() -> new Product(columns[0], Integer.parseInt(columns[1])));
        }
    }

    @Test
    public void oneBadLineDoesNotStopTheRest() {
        ProductImport productImport = new ProductImport();

        productImport.run(List.of("teapot,20", "mug", "spoon,cheap", "kettle,35"));

        assertThat(productImport.imported).isEqualTo(List.of(new Product("teapot", 20), new Product("kettle", 35)));
        assertThat(productImport.rejected).isEqualTo(List.of("mug: expected a name and a price"));
        assertThat(productImport.failed).isEqualTo(List.of("spoon,cheap: For input string: \"cheap\""));
    }
}
