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

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Shown in README.md.
 */
public class DownloadExampleTest {

    interface Server {
        String fetch(String file) throws IOException;
    }

    record Downloads(Server main, Server mirror, Server archive) {

        HappyPath<String, String> download(String file) {
            return HappyPath.<String, String>happyAttempt(() -> main.fetch(file))
                    .ifTechnicalFailure().recover(failure -> mirror.fetch(file))
                    .ifTechnicalFailure().recover(failure -> archive.fetch(file));
        }
    }

    private final Server working = file -> "the contents of " + file;
    private final IOException mainIsDown = new IOException("the main server is down");
    private final IOException mirrorIsDown = new IOException("the mirror is down");
    private final IOException archiveIsDown = new IOException("the archive is down");

    @Test
    public void theFirstServerThatAnswersIsUsed() {
        assertThat(new Downloads(working, down(mirrorIsDown), down(archiveIsDown)).download("a.txt").getHappy()).isEqualTo("the contents of a.txt");
        assertThat(new Downloads(down(mainIsDown), working, down(archiveIsDown)).download("a.txt").getHappy()).isEqualTo("the contents of a.txt");
        assertThat(new Downloads(down(mainIsDown), down(mirrorIsDown), working).download("a.txt").getHappy()).isEqualTo("the contents of a.txt");
    }

    @Test
    public void theyAreAllDown() {
        Exception failure = new Downloads(down(mainIsDown), down(mirrorIsDown), down(archiveIsDown)).download("a.txt").getTechnicalFailure();

        assertThat(failure).isSameAs(archiveIsDown).hasSuppressedException(mirrorIsDown);
        assertThat(mirrorIsDown).hasSuppressedException(mainIsDown);
    }

    private static Server down(IOException reason) {
        return file -> {throw reason;};
    }
}
