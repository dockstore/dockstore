/*
 *    Copyright 2026 OICR and UCSC
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package io.dockstore.webservice.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class SharedStringTest {

    private static final String EMPTY_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    private static final String ABC_SHA256 = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

    private SourceFile createSourceFile() {
        SourceFile file = new SourceFile();
        file.setPath("/Dockstore.wdl");
        file.setAbsolutePath("/Dockstore.wdl");
        return file;
    }

    @Test
    void testCreation() {
        assertNull(SharedString.of(null));
        assertNull(SharedString.contentOf(null));
        SharedString sharedString = SharedString.of("abc");
        assertEquals("abc", sharedString.getContent());
        assertEquals("abc", SharedString.contentOf(sharedString));
        assertEquals(ABC_SHA256, sharedString.getSha256());
        assertEquals(EMPTY_SHA256, SharedString.of("").getSha256());
    }

    @Test
    void testSourceFileContent() {
        SourceFile file = createSourceFile();
        assertNull(file.getContent());
        assertEquals(EMPTY_SHA256, file.getChecksums().get(0).getChecksum());
        file.setContent(SharedString.of("abc"));
        assertEquals("abc", file.getContent());
        assertEquals(SourceFile.SHA_TYPE, file.getChecksums().get(0).getType());
        assertEquals(ABC_SHA256, file.getChecksums().get(0).getChecksum());
        assertEquals("abc", file.duplicate().getContent());
        assertEquals("abc", SourceFile.copy(file).getContent());
        file.setContent(null);
        assertNull(file.getContent());
    }

    @Test
    void testSourceFileJson() throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        SourceFile file = createSourceFile();
        file.setContent(SharedString.of("abc"));
        JsonNode json = mapper.readTree(mapper.writeValueAsString(file));
        assertEquals("abc", json.get("content").textValue());
        assertEquals("abc", mapper.readValue(json.toString(), SourceFile.class).getContent());
        assertNull(mapper.readValue("{\"content\": null, \"path\": \"/a.wdl\"}", SourceFile.class).getContent());
    }

    @Test
    void testVersionDescription() {
        Version<?> version = new WorkflowVersion();
        assertNull(version.getDescription());
        version.setDescription(SharedString.of("abc"));
        assertEquals("abc", version.getDescription());
        version.setDescriptionAndDescriptionSource("def", DescriptionSource.README);
        assertEquals("def", version.getDescription());
        version.setDescription(null);
        assertNull(version.getDescription());
    }
}
