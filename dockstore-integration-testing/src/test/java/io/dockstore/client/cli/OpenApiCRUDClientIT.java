/*
 *    Copyright 2019 OICR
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

package io.dockstore.client.cli;

import static io.openapi.api.impl.ToolClassesApiServiceImpl.COMMAND_LINE_TOOL;
import static io.openapi.api.impl.ToolClassesApiServiceImpl.WORKFLOW;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.Lists;
import io.dockstore.client.cli.BaseIT.TestStatus;
import io.dockstore.common.CommonTestUtilities;
import io.dockstore.common.Constants;
import io.dockstore.common.DescriptorLanguage;
import io.dockstore.common.MuteForSuccessfulTests;
import io.dockstore.common.Registry;
import io.dockstore.common.Utilities;
import io.dockstore.openapi.client.ApiClient;
import io.dockstore.openapi.client.ApiException;
import io.dockstore.openapi.client.api.ContainersApi;
import io.dockstore.openapi.client.api.ContainertagsApi;
import io.dockstore.openapi.client.api.Ga4Ghv20Api;
import io.dockstore.openapi.client.api.HostedApi;
import io.dockstore.openapi.client.api.MetadataApi;
import io.dockstore.openapi.client.api.WorkflowsApi;
import io.dockstore.openapi.client.model.Checksum;
import io.dockstore.openapi.client.model.DockstoreTool;
import io.dockstore.openapi.client.model.ImageData;
import io.dockstore.openapi.client.model.PublishRequest;
import io.dockstore.openapi.client.model.SourceControlBean;
import io.dockstore.openapi.client.model.SourceFile;
import io.dockstore.openapi.client.model.Tool;
import io.dockstore.openapi.client.model.ToolClass;
import io.dockstore.openapi.client.model.ToolVersion;
import io.dockstore.openapi.client.model.Workflow;
import io.dockstore.webservice.DockstoreWebserviceApplication;
import io.dockstore.webservice.DockstoreWebserviceConfiguration;
import io.dockstore.webservice.DockstoreWebserviceConfiguration.ExternalConfig;
import io.dropwizard.testing.DropwizardTestSupport;
import io.dropwizard.testing.ResourceHelpers;
import io.openapi.model.DescriptorType;
import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.commons.configuration2.INIConfiguration;
import org.apache.commons.io.FileUtils;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import uk.org.webcompere.systemstubs.jupiter.SystemStub;
import uk.org.webcompere.systemstubs.jupiter.SystemStubsExtension;
import uk.org.webcompere.systemstubs.stream.SystemErr;
import uk.org.webcompere.systemstubs.stream.SystemOut;

/**
 * Tests CRUD style operations using OpenApi3
 *
 * @author dyuen
 */
@ExtendWith(SystemStubsExtension.class)
@ExtendWith(MuteForSuccessfulTests.class)
@ExtendWith(TestStatus.class)
class OpenApiCRUDClientIT extends BaseIT {

    public static final DropwizardTestSupport<DockstoreWebserviceConfiguration> SUPPORT = new DropwizardTestSupport<>(
        DockstoreWebserviceApplication.class, CommonTestUtilities.PUBLIC_CONFIG_PATH);

    @SystemStub
    public final SystemOut systemOut = new SystemOut();
    @SystemStub
    public final SystemErr systemErr = new SystemErr();

    @Test
    void testToolCreation() {
        ApiClient webClient = new ApiClient();
        File configFile = FileUtils.getFile("src", "test", "resources", "config");
        INIConfiguration parseConfig = Utilities.parseConfig(configFile.getAbsolutePath());
        webClient.setBasePath(parseConfig.getString(Constants.WEBSERVICE_BASE_PATH));
        MetadataApi metadataApi = new MetadataApi(webClient);
        final List<SourceControlBean> sourceControlList = metadataApi.getSourceControlList();
        assertFalse(sourceControlList.isEmpty());
    }

    @Test
    void testRunnerDependencies() {
        ApiClient webClient = new ApiClient();
        File configFile = FileUtils.getFile("src", "test", "resources", "config");
        INIConfiguration parseConfig = Utilities.parseConfig(configFile.getAbsolutePath());
        webClient.setBasePath(parseConfig.getString(Constants.WEBSERVICE_BASE_PATH));
        MetadataApi metadataApi = new MetadataApi(webClient);
        String runnerDependencies = metadataApi.getRunnerDependencies("1.15.0", "3", "cwltool", "text");
        assertTrue(runnerDependencies.contains("cwltool"));
        ApiException apiException = assertThrows(ApiException.class, () -> metadataApi.getRunnerDependencies("1.15.0", "10", "cwltool", "text"), "should have thrown exception");
        assertEquals(HttpStatus.SC_NOT_FOUND, apiException.getCode());
        // think this must be for future expansion
        runnerDependencies = metadataApi.getRunnerDependencies("1.15.0", "3", "strange", "text");
        assertNull(runnerDependencies);
    }

    @Test
    void testMinimalTRSV2Final() {
        ApiClient webClient = new ApiClient();
        File configFile = FileUtils.getFile("src", "test", "resources", "config");
        INIConfiguration parseConfig = Utilities.parseConfig(configFile.getAbsolutePath());
        webClient.setBasePath(parseConfig.getString(Constants.WEBSERVICE_BASE_PATH));
        Ga4Ghv20Api ga4Ghv20Api = new Ga4Ghv20Api(webClient);
        final List<ToolClass> toolClasses = ga4Ghv20Api.toolClassesGet();
        assertTrue(toolClasses.size() >= 2);
    }

    @Test
    void testGA4GHClassFiltering() {
        ApiClient webClient = new ApiClient();
        File configFile = FileUtils.getFile("src", "test", "resources", "config");
        INIConfiguration parseConfig = Utilities.parseConfig(configFile.getAbsolutePath());
        webClient.setBasePath(parseConfig.getString(Constants.WEBSERVICE_BASE_PATH));
        Ga4Ghv20Api ga4Ghv20Api = new Ga4Ghv20Api(webClient);
        final List<Tool> allStuff = ga4Ghv20Api
                .toolsGet(null, null, null, null, null, null, null, null, null, null, null, null, null, null, Integer.MAX_VALUE);
        final List<Tool> workflows = ga4Ghv20Api
                .toolsGet(null, null, WORKFLOW, null, null, null, null, null, null, null, null, null, null, null, Integer.MAX_VALUE);
        final List<Tool> tools = ga4Ghv20Api
                .toolsGet(null, null, COMMAND_LINE_TOOL, null, null, null, null, null, null, null, null, null, null, null, Integer.MAX_VALUE);
        assertFalse(workflows.isEmpty());
        assertFalse(tools.isEmpty());
        assertEquals(workflows.size() + tools.size(), allStuff.size());
    }

    @Test
    void testGA4GHWeirdFiltering() {
        ApiClient webClient = new ApiClient();
        File configFile = FileUtils.getFile("src", "test", "resources", "config");
        INIConfiguration parseConfig = Utilities.parseConfig(configFile.getAbsolutePath());
        webClient.setBasePath(parseConfig.getString(Constants.WEBSERVICE_BASE_PATH));
        Ga4Ghv20Api ga4Ghv20Api = new Ga4Ghv20Api(webClient);
        List<Tool> weirdStuff = ga4Ghv20Api
            .toolsGet(null, null, null, null, null, "fuzzString", null, null, null, null, null, null, null, null, Integer.MAX_VALUE);
        assertTrue(weirdStuff.isEmpty());
        ApiException returnException = assertThrows(ApiException.class, () -> ga4Ghv20Api
            .toolsGet(null, null, null, null, null, null, null, null, null, null, null, null, null, "fuzzString", Integer.MAX_VALUE));
        assertEquals(HttpStatus.SC_BAD_REQUEST, returnException.getCode());
        assertTrue(weirdStuff.isEmpty());
        returnException = assertThrows(ApiException.class, () -> ga4Ghv20Api
            .toolsGet(null, null, null, "fuzzString", null, null, null, null, null, null, null, null, null, null, Integer.MAX_VALUE));
        assertEquals(HttpStatus.SC_BAD_REQUEST, returnException.getCode());
        assertTrue(weirdStuff.isEmpty());
        weirdStuff = ga4Ghv20Api
            .toolsGet(null, null, "fuzzString", null, null, null, null, null, null, null, null, null, null, null, Integer.MAX_VALUE);
        assertTrue(weirdStuff.isEmpty());
    }


    @Test
    void testGA4GHBigPaging() throws IOException {
        ApiClient webClient = new ApiClient();
        File configFile = FileUtils.getFile("src", "test", "resources", "config");
        INIConfiguration parseConfig = Utilities.parseConfig(configFile.getAbsolutePath());
        webClient.setBasePath(parseConfig.getString(Constants.WEBSERVICE_BASE_PATH));
        ContainersApi containersApi = new ContainersApi(getOpenAPIWebClient(ADMIN_USERNAME, testingPostgres));

        // cleanup to make math easier
        final List<DockstoreTool> dockstoreTools = containersApi.allPublishedContainers(0, 100, null, null, null);
        for (DockstoreTool tool : dockstoreTools) {
            // Publish tool
            PublishRequest pub = CommonTestUtilities.createOpenAPIPublishRequest(false);
            containersApi.publish(tool.getId(), pub);
        }

        // create  a pile of workflows to test with
        for (int i = 0; i < 100; i++) {
            HostedApi api = new HostedApi(getOpenAPIWebClient(ADMIN_USERNAME, testingPostgres));
            DockstoreTool hostedTool = api
                .createHostedTool(Registry.QUAY_IO.getDockerPath().toLowerCase(), "awesomeTool" + i, DescriptorType.CWL.toString(), "coolNamespace", null);
            SourceFile descriptorFile = new SourceFile();
            descriptorFile
                .setContent(FileUtils.readFileToString(new File(ResourceHelpers.resourceFilePath("tar-param.cwl")), StandardCharsets.UTF_8));
            descriptorFile.setType(SourceFile.TypeEnum.DOCKSTORE_CWL);
            descriptorFile.setPath("/Dockstore.cwl");
            descriptorFile.setAbsolutePath("/Dockstore.cwl");
            SourceFile dockerfile = new SourceFile();
            dockerfile.setContent("FROM ubuntu:latest");
            dockerfile.setType(SourceFile.TypeEnum.DOCKERFILE);
            dockerfile.setPath("/Dockerfile");
            dockerfile.setAbsolutePath("/Dockerfile");
            DockstoreTool dockstoreTool = api.editHostedTool(Lists.newArrayList(descriptorFile, dockerfile), hostedTool.getId());
            assertTrue(dockstoreTool.getLastModifiedDate() != null && dockstoreTool.getLastModified() != 0, "a tool lacks a date");

            SourceFile file2 = new SourceFile();
            file2.setContent("{\"message\": \"Hello world!\"}");
            file2.setType(SourceFile.TypeEnum.CWL_TEST_JSON);
            file2.setPath("/test.json");
            file2.setAbsolutePath("/test.json");
            // add one file and include the old one implicitly
            api.editHostedTool(Lists.newArrayList(file2), hostedTool.getId());
            api.editHostedTool(Lists.newArrayList(descriptorFile, file2, dockerfile), hostedTool.getId());
            // Publish tool
            PublishRequest pub = CommonTestUtilities.createOpenAPIPublishRequest(true);
            containersApi.publish(hostedTool.getId(), pub);
        }


        Ga4Ghv20Api ga4Ghv20Api = new Ga4Ghv20Api(webClient);
        final List<Tool> allStuff = ga4Ghv20Api
            .toolsGet(null, null, null, null, null, null, null, null, null, null, null, null, null, null, Integer.MAX_VALUE);
        final List<Tool> workflows = ga4Ghv20Api
            .toolsGet(null, null, WORKFLOW, null, null, null, null, null, null, null, null, null, null, null, Integer.MAX_VALUE);
        final List<Tool> tools = ga4Ghv20Api
            .toolsGet(null, null, COMMAND_LINE_TOOL, null, null, null, null, null, null, null, null, null, null, null, Integer.MAX_VALUE);

        System.out.println(allStuff.size());
        System.out.println(workflows.size());
        System.out.println(tools.size());

        assertFalse(workflows.isEmpty());
        assertFalse(tools.isEmpty());
        // capped due to page size
        assertEquals(100, allStuff.size());
        assertEquals(1, workflows.size());
        assertEquals(100, tools.size());

        // check on paging structure when not mixing tools and workflows
        final List<Tool> firstToolPage = ga4Ghv20Api.toolsGet(null, null, COMMAND_LINE_TOOL, null, null, null, null, null, null, null, null, null, null, "0", 10);
        assertEquals("awesomeTool0", firstToolPage.get(0).getName());
        assertEquals("awesomeTool9", firstToolPage.get(firstToolPage.size() - 1).getName());
        final List<Tool> secondToolPage = ga4Ghv20Api.toolsGet(null, null, COMMAND_LINE_TOOL, null, null, null, null, null, null, null, null, null, null, "1", 10);
        assertEquals("awesomeTool10", secondToolPage.get(0).getName());
        assertEquals("awesomeTool19", secondToolPage.get(firstToolPage.size() - 1).getName());
        final List<Tool> lastToolPage = ga4Ghv20Api.toolsGet(null, null, COMMAND_LINE_TOOL, null, null, null, null, null, null, null, null, null, null, "9", 10);
        assertEquals("awesomeTool90", lastToolPage.get(0).getName());
        assertEquals("awesomeTool99", lastToolPage.get(firstToolPage.size() - 1).getName());

        // check on paging structure when mixing tools and workflows
        final List<Tool> mixedPage = ga4Ghv20Api.toolsGet(null, null, null, null, null, null, null, null, null, null, null, null, null, "3", 30);
        assertEquals(2, mixedPage.stream().map(Tool::getToolclass).distinct().count());
    }

    /**
     * Tests paging of GET /tools/{id}/versions via offset and limit. As with GET /tools, the offset is a page number, not an index.
     * The test data has no published entries with multiple versions, so this creates a hosted tool and a hosted workflow with
     * several versions each. The tool covers tool versions (tags), which are paged in memory, and the workflow covers workflow
     * versions, which are paged in the database.
     */
    @Test
    void testToolsIdVersionsPaging() throws IOException {
        ApiClient webClient = getOpenAPIWebClient(ADMIN_USERNAME, testingPostgres);
        HostedApi hostedApi = new HostedApi(webClient);
        DockstoreTool hostedTool = hostedApi.createHostedTool(Registry.QUAY_IO.getDockerPath().toLowerCase(), "pagedTool", DescriptorType.CWL.toString(), "coolNamespace", null);
        Workflow hostedWorkflow = hostedApi.createHostedWorkflow(null, "pagedWorkflow", DescriptorLanguage.CWL.getShortName(), null, null);
        final String toolContent = FileUtils.readFileToString(new File(ResourceHelpers.resourceFilePath("tar-param.cwl")), StandardCharsets.UTF_8);
        SourceFile dockerfile = new SourceFile();
        dockerfile.setContent("FROM ubuntu:latest");
        dockerfile.setType(SourceFile.TypeEnum.DOCKERFILE);
        dockerfile.setPath("/Dockerfile");
        dockerfile.setAbsolutePath("/Dockerfile");
        final int numVersions = 3;
        // each edit creates a new version, so vary the descriptor each time (hosted tools also need a Dockerfile to be valid)
        for (int i = 0; i < numVersions; i++) {
            SourceFile toolDescriptor = new SourceFile();
            toolDescriptor.setContent(toolContent + "\n# version " + i);
            toolDescriptor.setType(SourceFile.TypeEnum.DOCKSTORE_CWL);
            toolDescriptor.setPath("/Dockstore.cwl");
            toolDescriptor.setAbsolutePath("/Dockstore.cwl");
            hostedApi.editHostedTool(List.of(toolDescriptor, dockerfile), hostedTool.getId());
            SourceFile workflowDescriptor = new SourceFile();
            workflowDescriptor.setContent("class: Workflow\ncwlVersion: v1.0\n# version " + i);
            workflowDescriptor.setType(SourceFile.TypeEnum.DOCKSTORE_CWL);
            workflowDescriptor.setPath("/Dockstore.cwl");
            workflowDescriptor.setAbsolutePath("/Dockstore.cwl");
            hostedApi.editHostedWorkflow(List.of(workflowDescriptor), hostedWorkflow.getId());
        }
        new ContainersApi(webClient).publish(hostedTool.getId(), CommonTestUtilities.createOpenAPIPublishRequest(true));
        new WorkflowsApi(webClient).publish1(hostedWorkflow.getId(), CommonTestUtilities.createOpenAPIPublishRequest(true));

        // TRS is public, so use an anonymous client
        Ga4Ghv20Api ga4Ghv20Api = new Ga4Ghv20Api(getAnonymousOpenAPIWebClient());
        for (String id : List.of(hostedTool.getToolPath(), "#workflow/" + hostedWorkflow.getFullWorkflowPath())) {
            // without offset or limit, the default limit (1000) covers every version
            List<String> allVersionNames = ga4Ghv20Api.toolsIdVersionsGet(id, null, null).stream().map(ToolVersion::getName).toList();
            assertEquals(numVersions, allVersionNames.size());

            // follow next_page one version at a time, should get the same versions in the same order as the unpaged request
            List<String> pagedVersionNames = new ArrayList<>();
            String offset = null;
            do {
                List<ToolVersion> page = ga4Ghv20Api.toolsIdVersionsGet(id, offset, 1);
                assertEquals(1, page.size());
                pagedVersionNames.add(page.get(0).getName());
                Map<String, List<String>> headers = ga4Ghv20Api.getApiClient().getResponseHeaders();
                assertEquals("1", headers.get("current_limit").get(0));
                assertTrue(headers.get("last_page").get(0).contains("limit=1"));
                // next_page uses the externally configured hostname, so only take the offset from it
                List<String> nextPage = headers.get("next_page");
                offset = nextPage == null ? null : nextPage.get(0).replaceAll(".*offset=(\\d+).*", "$1");
            } while (offset != null);
            assertEquals(allVersionNames, pagedVersionNames);

            // pages past the end are empty, including offsets that overflow an int when multiplied by the limit
            assertTrue(ga4Ghv20Api.toolsIdVersionsGet(id, String.valueOf(numVersions), 1).isEmpty());
            assertTrue(ga4Ghv20Api.toolsIdVersionsGet(id, String.valueOf(Integer.MAX_VALUE), 2).isEmpty());
            assertNull(ga4Ghv20Api.getApiClient().getResponseHeaders().get("next_page"));
            // offsets are page numbers, so a non-numeric offset is a bad request
            ApiException exception = assertThrows(ApiException.class, () -> ga4Ghv20Api.toolsIdVersionsGet(id, "potato", 1));
            assertEquals(HttpStatus.SC_BAD_REQUEST, exception.getCode());
        }
        // GET /tools shares the same start index calculation, so check the overflow case there too
        assertTrue(ga4Ghv20Api.toolsGet(null, null, null, null, null, null, null, null, null, null, null, null, null, String.valueOf(Integer.MAX_VALUE), 2).isEmpty());
    }

    /**
     * Tests that GET /tools returns the correct value in every field of the tools and their versions, for a workflow (with a checker)
     * and a tool, and that the result is consistent with GET /tools/{id}, which converts each entry via a different code path.
     * The workflow's versions are set up so that each field is populated on at least one version: one is hidden (and should be absent),
     * one has authors and is verified, one is frozen and has an image, and one has none of these.
     */
    @Test
    void testToolsGetFields() throws IOException {
        final ApiClient webClient = getOpenAPIWebClient(ADMIN_USERNAME, testingPostgres);
        final HostedApi hostedApi = new HostedApi(webClient);
        final WorkflowsApi workflowsApi = new WorkflowsApi(webClient);

        // create a workflow with four versions, a workflow to use as its checker, and a tool with one version
        final Workflow workflow = hostedApi.createHostedWorkflow(null, "fieldsWorkflow", DescriptorLanguage.CWL.getShortName(), null, null);
        final Workflow checker = hostedApi.createHostedWorkflow(null, "fieldsChecker", DescriptorLanguage.CWL.getShortName(), null, null);
        for (int i = 0; i < 4; i++) {
            hostedApi.editHostedWorkflow(List.of(createSourceFile(SourceFile.TypeEnum.DOCKSTORE_CWL, "/Dockstore.cwl", "class: Workflow\ncwlVersion: v1.0\n# version " + i)), workflow.getId());
        }
        hostedApi.editHostedWorkflow(List.of(createSourceFile(SourceFile.TypeEnum.DOCKSTORE_CWL, "/Dockstore.cwl", "class: Workflow\ncwlVersion: v1.0")), checker.getId());
        final DockstoreTool tool = hostedApi.createHostedTool(Registry.QUAY_IO.getDockerPath().toLowerCase(), "fieldsTool", DescriptorType.CWL.toString(), "coolNamespace", null);
        final String toolContent = FileUtils.readFileToString(new File(ResourceHelpers.resourceFilePath("tar-param.cwl")), StandardCharsets.UTF_8);
        hostedApi.editHostedTool(List.of(createSourceFile(SourceFile.TypeEnum.DOCKSTORE_CWL, "/Dockstore.cwl", toolContent),
            createSourceFile(SourceFile.TypeEnum.DOCKERFILE, "/Dockerfile", "FROM ubuntu:latest")), tool.getId());
        workflowsApi.publish1(workflow.getId(), CommonTestUtilities.createOpenAPIPublishRequest(true));
        workflowsApi.publish1(checker.getId(), CommonTestUtilities.createOpenAPIPublishRequest(true));
        new ContainersApi(webClient).publish(tool.getId(), CommonTestUtilities.createOpenAPIPublishRequest(true));

        // adjust the database, to populate the fields that the hosted endpoints do not set, and to make the dates predictable
        final String versionId = "(select id from workflowversion where parentid = " + workflow.getId() + " and name = '%s')";
        for (int i = 1; i <= 4; i++) {
            testingPostgres.runUpdateStatement("update workflowversion set lastmodified = '2020-01-0" + i + " 01:02:03' where id = " + versionId.formatted(i));
        }
        testingPostgres.runUpdateStatement("update version_metadata set hidden = true where id = " + versionId.formatted(1));
        testingPostgres.runUpdateStatement("insert into author (name, versionid) values ('Author One', " + versionId.formatted(2) + "), ('Author Two', " + versionId.formatted(2) + ")");
        testingPostgres.runUpdateStatement("update version_metadata set verified = true, verifiedsource = '[\"tester one\",\"tester two\"]' where id = " + versionId.formatted(2));
        testingPostgres.runUpdateStatement("insert into image (checksums, repository, tag, imageregistry, specifier, size, imageupdatedate) values ('sha256:abc123', 'fieldsorg/fieldsimage', 'v1', 'QUAY_IO', 'TAG', 123, '2021-02-03T04:05:06Z')");
        testingPostgres.runUpdateStatement("insert into entry_version_image (versionid, imageid) values (" + versionId.formatted(3) + ", (select max(id) from image))");
        testingPostgres.runUpdateStatement("update workflowversion set frozen = true where id = " + versionId.formatted(3));
        testingPostgres.runUpdateStatement("update workflow set description = 'A workflow description', lastupdated = '2020-02-03 04:05:06', actualdefaultversion = " + versionId.formatted(2) + " where id = " + workflow.getId());
        testingPostgres.runUpdateStatement("insert into entry_alias (id, alias) values (" + workflow.getId() + ", 'fields-alias')");
        testingPostgres.runUpdateStatement("update workflow set ischecker = true where id = " + checker.getId());
        testingPostgres.runUpdateStatement("update workflow set checkerid = " + checker.getId() + " where id = " + workflow.getId());
        testingPostgres.runUpdateStatement("update tool set description = 'A tool description', lastupdated = '2020-03-04 05:06:07' where id = " + tool.getId());

        // calculate the base URL of the TRS tools, which uses the externally configured host
        final ExternalConfig externalConfig = BaseIT.SUPPORT.getConfiguration().getExternalConfig();
        final String baseUrl = externalConfig.getScheme() + "://" + externalConfig.getHostname() + ":" + externalConfig.getPort() + externalConfig.getBasePath() + "ga4gh/trs/v2/tools/";

        // TRS is public, so use an anonymous client
        final Ga4Ghv20Api ga4Ghv20Api = new Ga4Ghv20Api(getAnonymousOpenAPIWebClient());
        final List<Tool> listedTools = ga4Ghv20Api.toolsGet(null, null, null, null, null, null, null, null, null, null, null, null, true, null, 100);

        // check every field of the workflow and its versions, which should be ordered by descending modification date, less the hidden version
        final String workflowId = "#workflow/" + workflow.getFullWorkflowPath();
        final String workflowUrl = baseUrl + URLEncoder.encode(workflowId, StandardCharsets.UTF_8);
        final ImageData expectedImage = new ImageData().registryHost("quay.io").imageName("quay.io/fieldsorg/fieldsimage:v1").size(123L).updated("2021-02-03T04:05:06Z")
            .imageType(ImageData.ImageTypeEnum.DOCKER).checksum(List.of(new Checksum().type("sha-256").checksum("abc123")));
        final List<String> expectedAuthors = List.of("Author One", "Author Two");
        final Tool expectedWorkflow = new Tool()
            .id(workflowId)
            .url(workflowUrl)
            .organization(workflow.getOrganization())
            .name(workflow.getRepository())
            .toolclass(new ToolClass().id("1").name(WORKFLOW).description(WORKFLOW))
            .description("A workflow description")
            .aliases(List.of("fields-alias"))
            .checkerUrl(baseUrl + URLEncoder.encode("#workflow/" + checker.getFullWorkflowPath(), StandardCharsets.UTF_8))
            .hasChecker(true)
            .metaVersion("2020-02-03 04:05:06.0")
            .versions(List.of(
                // neither the version nor the default version has authors, is not frozen, and is not verified
                createExpectedWorkflowVersion(workflowId, workflowUrl, "4").author(expectedAuthors).metaVersion("2020-01-04 01:02:03.0"),
                // the version has no authors, so it has the authors of the default version, and is frozen, so it has images
                createExpectedWorkflowVersion(workflowId, workflowUrl, "3").author(expectedAuthors).metaVersion("2020-01-03 01:02:03.0").isProduction(true).images(List.of(expectedImage)),
                // the version has authors and is verified
                createExpectedWorkflowVersion(workflowId, workflowUrl, "2").author(expectedAuthors).metaVersion("2020-01-02 01:02:03.0").verified(true).verifiedSource(List.of("tester one", "tester two"))));
        assertEquals(expectedWorkflow, normalizeTool(findTool(listedTools, workflowId)));

        // check every field of the tool and its version
        final String toolId = tool.getToolPath();
        final String toolUrl = baseUrl + URLEncoder.encode(toolId, StandardCharsets.UTF_8);
        final Tool listedTool = findTool(listedTools, toolId);
        // a hosted tool has a placeholder image that is stamped with the current time
        assertEquals(1, listedTool.getVersions().get(0).getImages().size());
        assertNotNull(listedTool.getVersions().get(0).getImages().get(0).getUpdated());
        final Tool expectedTool = new Tool()
            .id(toolId)
            .url(toolUrl)
            .organization("coolNamespace")
            .name("fieldsTool")
            .toolclass(new ToolClass().id("0").name(COMMAND_LINE_TOOL).description(COMMAND_LINE_TOOL))
            .description("A tool description")
            .aliases(List.of())
            .checkerUrl("")
            .hasChecker(false)
            .metaVersion("2020-03-04 05:06:07.0")
            .versions(List.of(
                createExpectedWorkflowVersion(toolId, toolUrl, "1").containerfile(true).metaVersion(String.valueOf(new Date(0)))
                    .images(List.of(new ImageData().registryHost("quay.io").imageName("quay.io/coolNamespace/fieldsTool").size(0L).imageType(ImageData.ImageTypeEnum.DOCKER).checksum(List.of())))));
        assertEquals(expectedTool, clearImageUpdates(normalizeTool(listedTool)));

        // the checker should also be listed
        assertEquals(1, findTool(listedTools, "#workflow/" + checker.getFullWorkflowPath()).getVersions().size());

        // every listed tool should be the same as the tool retrieved individually, and the same less its versions when versions are excluded
        final List<Tool> listedToolsWithoutVersions = ga4Ghv20Api.toolsGet(null, null, null, null, null, null, null, null, null, null, null, null, false, null, 100);
        assertEquals(listedTools.size(), listedToolsWithoutVersions.size());
        for (int i = 0; i < listedTools.size(); i++) {
            final Tool listed = clearImageUpdates(normalizeTool(listedTools.get(i)));
            assertEquals(clearImageUpdates(normalizeTool(ga4Ghv20Api.toolsIdGet(listed.getId(), true))), listed);
            assertEquals(listed.versions(List.of()), normalizeTool(listedToolsWithoutVersions.get(i)));
        }
    }

    private static SourceFile createSourceFile(SourceFile.TypeEnum type, String path, String content) {
        final SourceFile sourceFile = new SourceFile();
        sourceFile.setType(type);
        sourceFile.setPath(path);
        sourceFile.setAbsolutePath(path);
        sourceFile.setContent(content);
        return sourceFile;
    }

    /**
     * Creates the TRS version that is expected for a CWL version that has no authors or images, and is not frozen or verified.
     */
    private static ToolVersion createExpectedWorkflowVersion(String toolId, String toolUrl, String name) {
        return new ToolVersion()
            .id(toolId + ":" + name)
            .url(toolUrl + "/versions/" + name)
            .name(name)
            .author(List.of())
            .description("")
            .descriptorType(List.of(ToolVersion.DescriptorTypeEnum.CWL))
            .descriptorTypeVersion(Map.of("CWL", List.of("v1.0")))
            .containerfile(false)
            .images(List.of())
            .includedApps(List.of())
            .isProduction(false)
            .signed(false)
            .verified(false)
            .verifiedSource(List.of());
    }

    private static Tool findTool(List<Tool> tools, String id) {
        return tools.stream().filter(tool -> id.equals(tool.getId())).findFirst().orElseThrow(() -> new AssertionError("could not find tool " + id));
    }

    /**
     * Sorts the authors of each version of the specified tool, because they are stored as an unordered set.
     */
    private static Tool normalizeTool(Tool tool) {
        tool.getVersions().forEach(version -> version.setAuthor(version.getAuthor().stream().sorted().toList()));
        return tool;
    }

    /**
     * Clears the update time of each image of the specified tool, because it is the current time for the placeholder image of a hosted tool.
     */
    private static Tool clearImageUpdates(Tool tool) {
        tool.getVersions().forEach(version -> version.getImages().forEach(image -> image.setUpdated(null)));
        return tool;
    }

    @Test
    void testHostedToolPublishing() throws IOException {
        ApiClient webClient = BaseIT.getOpenAPIWebClient(BaseIT.ADMIN_USERNAME, testingPostgres);
        ContainersApi containersApi = new ContainersApi(getOpenAPIWebClient(ADMIN_USERNAME, testingPostgres));
        HostedApi api = new HostedApi(webClient);
        DockstoreTool hostedTool = api
                .createHostedTool(Registry.QUAY_IO.getDockerPath().toLowerCase(), "awesomeTool", null, "coolNamespace", null);
        // Verify that a hosted tool with no versions has a default descriptor type
        assertEquals(1, hostedTool.getDescriptorType().size());
        assertEquals(DescriptorLanguage.CWL.toString(), hostedTool.getDescriptorType().get(0));
        // Should not be able to publish a hosted tool without valid versions
        ApiException exception = assertThrows(ApiException.class, () -> containersApi.publish(hostedTool.getId(), CommonTestUtilities.createOpenAPIPublishRequest(true)));
        assertEquals(HttpStatus.SC_BAD_REQUEST, exception.getCode());

        // Add a version to the hosted tool and publish
        SourceFile descriptorFile = new SourceFile();
        descriptorFile
                .setContent(FileUtils.readFileToString(new File(ResourceHelpers.resourceFilePath("tar-param.cwl")), StandardCharsets.UTF_8));
        descriptorFile.setType(SourceFile.TypeEnum.DOCKSTORE_CWL);
        descriptorFile.setPath("/Dockstore.cwl");
        descriptorFile.setAbsolutePath("/Dockstore.cwl");
        SourceFile dockerfile = new SourceFile();
        dockerfile.setContent("FROM ubuntu:latest");
        dockerfile.setType(SourceFile.TypeEnum.DOCKERFILE);
        dockerfile.setPath("/Dockerfile");
        dockerfile.setAbsolutePath("/Dockerfile");
        DockstoreTool dockstoreTool = api.editHostedTool(Lists.newArrayList(descriptorFile, dockerfile), hostedTool.getId());
        containersApi.publish(dockstoreTool.getId(), CommonTestUtilities.createOpenAPIPublishRequest(true));
    }

    @Test
    void testGetPublishedTagById() {
        final long toolId = 6;
        final long tagId = 1;
        final long otherToolTagId = 2;
        final ContainertagsApi containertagsApi = new ContainertagsApi(getAnonymousOpenAPIWebClient());

        // a non-hidden tag of a published tool should be retrieved
        io.dockstore.openapi.client.model.Tag tag = containertagsApi.getPublishedTagById(toolId, tagId, "validations");
        assertEquals(tagId, tag.getId());
        assertEquals("fakeName", tag.getName());

        // nonexistent tags, and tags that belong to a different tool, should not be found
        assertNotFound(() -> containertagsApi.getPublishedTagById(toolId, Long.MAX_VALUE, null));
        assertNotFound(() -> containertagsApi.getPublishedTagById(toolId, otherToolTagId, null));
        assertNotFound(() -> containertagsApi.getPublishedTagById(Long.MAX_VALUE, tagId, null));

        // hidden tags should not be found
        testingPostgres.runUpdateStatement("update version_metadata set hidden = true where id = " + tagId);
        assertNotFound(() -> containertagsApi.getPublishedTagById(toolId, tagId, null));

        // tags of unpublished tools should not be found
        testingPostgres.runUpdateStatement("update version_metadata set hidden = false where id = " + tagId);
        testingPostgres.runUpdateStatement("update tool set ispublished = false where id = " + toolId);
        assertNotFound(() -> containertagsApi.getPublishedTagById(toolId, tagId, null));
    }

    private static void assertNotFound(Executable executable) {
        ApiException exception = assertThrows(ApiException.class, executable);
        assertEquals(HttpStatus.SC_NOT_FOUND, exception.getCode());
    }
}
