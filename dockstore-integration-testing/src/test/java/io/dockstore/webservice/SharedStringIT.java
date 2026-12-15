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

package io.dockstore.webservice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.dockstore.client.cli.BaseIT;
import io.dockstore.client.cli.BaseIT.TestStatus;
import io.dockstore.common.ConfidentialTest;
import io.dockstore.common.DescriptorLanguage;
import io.dockstore.common.MuteForSuccessfulTests;
import io.dockstore.webservice.core.SharedString;
import io.dockstore.webservice.core.SourceFile;
import io.dockstore.webservice.helpers.TransactionHelper;
import io.dockstore.webservice.jdbi.FileDAO;
import io.dockstore.webservice.jdbi.SharedStringDAO;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.context.internal.ManagedSessionContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;
import uk.org.webcompere.systemstubs.stream.SystemErr;
import uk.org.webcompere.systemstubs.stream.SystemOut;

/**
 * Test the storage and sharing of SharedStrings.
 */
@ExtendWith(SystemStubsExtension.class)
@ExtendWith(MuteForSuccessfulTests.class)
@ExtendWith(TestStatus.class)
@Tag(ConfidentialTest.NAME)
class SharedStringIT extends BaseIT {

    private static final String CONTENT = "some content that is not in the test database";
    private static final String OTHER_CONTENT = "some other content that is not in the test database";

    @SystemStub
    public final SystemOut systemOut = new SystemOut();
    @SystemStub
    public final SystemErr systemErr = new SystemErr();

    private Session session;
    private TransactionHelper helper;
    private SharedStringDAO sharedStringDAO;
    private FileDAO fileDAO;

    @BeforeEach
    public void setup() {
        DockstoreWebserviceApplication application = SUPPORT.getApplication();
        SessionFactory sessionFactory = application.getHibernate().getSessionFactory();
        session = sessionFactory.openSession();
        ManagedSessionContext.bind(session);
        helper = new TransactionHelper(session);
        sharedStringDAO = new SharedStringDAO(sessionFactory);
        fileDAO = new FileDAO(sessionFactory);
    }

    @AfterEach
    public void close() {
        session.close();
    }

    private long createSourceFile(String content) {
        SourceFile file = new SourceFile();
        file.setType(DescriptorLanguage.FileType.DOCKSTORE_WDL);
        file.setPath("/Dockstore.wdl");
        file.setAbsolutePath("/Dockstore.wdl");
        file.setContent(SharedString.of(content));
        return fileDAO.create(file);
    }

    private Long getContentId(long sourceFileId) {
        return testingPostgres.runSelectStatement("select contentid from sourcefile where id = " + sourceFileId, Long.class);
    }

    private long count(String content) {
        return testingPostgres.runSelectStatement("select count(*) from sharedstring where content = '" + content + "'", Long.class);
    }

    @Test
    void testFindOrCreate() {
        assertTrue(helper.transaction(() -> sharedStringDAO.findByContent(CONTENT)).isEmpty());
        long id = helper.transaction(() -> {
            SharedString created = sharedStringDAO.findOrCreate(CONTENT);
            // The SharedString has not been flushed, but should be reused anyway.
            assertSame(created, sharedStringDAO.findOrCreate(CONTENT));
            assertEquals(CONTENT, created.getContent());
            assertEquals(SharedString.sha256(CONTENT), created.getSha256());
            return created.getId();
        });
        assertEquals(id, helper.transaction(() -> sharedStringDAO.findOrCreate(CONTENT).getId()));
        assertEquals(id, helper.transaction(() -> sharedStringDAO.findByContent(CONTENT).orElseThrow().getId()));
        assertEquals(CONTENT, helper.transaction(() -> sharedStringDAO.findById(id).getContent()));
        assertNotEquals(id, helper.transaction(() -> sharedStringDAO.findOrCreate(OTHER_CONTENT).getId()));
        assertEquals(1, count(CONTENT));
        assertEquals(1, count(OTHER_CONTENT));
        // The hash calculated by the webservice should match the hash calculated by the database migration.
        assertEquals(1L, testingPostgres.runSelectStatement(
            "select count(*) from sharedstring where sha256 = encode(digest(content, 'sha256'), 'hex') and id = " + id, Long.class));
    }

    @Test
    void testSourceFilesShareContent() {
        // Two new files with the same new content, saved in the same transaction.
        long[] fileIds = helper.transaction(() -> new long[] { createSourceFile(CONTENT), createSourceFile(CONTENT) });
        Long contentId = getContentId(fileIds[0]);
        assertEquals(contentId, getContentId(fileIds[1]));
        // A new file with existing content, saved in a later transaction.
        long laterFileId = helper.transaction(() -> createSourceFile(CONTENT));
        assertEquals(contentId, getContentId(laterFileId));
        assertEquals(1, count(CONTENT));
        assertEquals(CONTENT, helper.transaction(() -> fileDAO.findById(laterFileId).getContent()));
        assertEquals(SharedString.sha256(CONTENT), helper.transaction(() -> fileDAO.findById(laterFileId).getChecksums().get(0).getChecksum()));
        // A file with different content.
        long otherFileId = helper.transaction(() -> createSourceFile(OTHER_CONTENT));
        assertNotEquals(contentId, getContentId(otherFileId));
    }

    @Test
    void testChangeContentOfExistingSourceFile() {
        long fileId = helper.transaction(() -> createSourceFile(CONTENT));
        long otherFileId = helper.transaction(() -> createSourceFile(OTHER_CONTENT));
        Long contentId = getContentId(fileId);
        // Setting the same content should not change anything.
        helper.transaction(() -> fileDAO.findById(fileId).setContent(SharedString.of(CONTENT)));
        assertEquals(contentId, getContentId(fileId));
        // Change to content that already exists.
        helper.transaction(() -> fileDAO.findById(fileId).setContent(SharedString.of(OTHER_CONTENT)));
        assertEquals(getContentId(otherFileId), getContentId(fileId));
        // Change to no content.
        helper.transaction(() -> fileDAO.findById(fileId).setContent(null));
        assertNull(getContentId(fileId));
        assertNull(helper.transaction(() -> fileDAO.findById(fileId).getContent()));
        // The original SharedString is not deleted when it is no longer referenced.
        assertEquals(1, count(CONTENT));
        assertEquals(1, count(OTHER_CONTENT));
    }

    @Test
    void testSourceFileWithoutContent() {
        long fileId = helper.transaction(() -> createSourceFile(null));
        assertNull(getContentId(fileId));
        assertNull(helper.transaction(() -> fileDAO.findById(fileId).getContent()));
    }
}
