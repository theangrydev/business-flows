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

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every piece of Java in docs/index.html has to be in the test that it names, apart from the white space. So all of it
 * compiles, and all of it is run.
 */
public class DocumentationTest {

    private static final Pattern EXAMPLE = Pattern.compile("<pre data-test=\"([^\"]+)\"><code>(.*?)</code></pre>", Pattern.DOTALL);

    @Test
    public void everyExampleIsInItsTest() throws IOException {
        String page = Files.readString(Path.of("docs/index.html"));
        Matcher example = EXAMPLE.matcher(page);

        int examples = 0;
        while (example.find()) {
            String test = Files.readString(Path.of("src/test/java", example.group(1)));
            String code = example.group(2).replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&amp;", "&");
            assertThat(withoutWhiteSpace(test)).contains(withoutWhiteSpace(code));
            examples++;
        }

        assertThat(examples).isEqualTo(page.split("<pre data-test").length - 1);
        assertThat(examples).isGreaterThan(0);
    }

    private static String withoutWhiteSpace(String text) {
        return text.replaceAll("\\s+", "");
    }
}
