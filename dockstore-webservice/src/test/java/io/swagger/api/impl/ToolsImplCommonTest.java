/*
 *    Copyright 2017 OICR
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
package io.swagger.api.impl;

import static io.dockstore.webservice.DockstoreWebserviceApplication.GA4GH_API_PATH_V2_BETA;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.dockstore.common.DescriptorLanguage;
import io.dockstore.common.Registry;
import io.dockstore.common.SourceControl;
import io.dockstore.webservice.DockstoreWebserviceConfiguration;
import io.dockstore.webservice.Utils;
import io.dockstore.webservice.core.Author;
import io.dockstore.webservice.core.BioWorkflow;
import io.dockstore.webservice.core.Checksum;
import io.dockstore.webservice.core.DescriptionSource;
import io.dockstore.webservice.core.Image;
import io.dockstore.webservice.core.Service;
import io.dockstore.webservice.core.SharedString;
import io.dockstore.webservice.core.SourceFile;
import io.dockstore.webservice.core.Tag;
import io.dockstore.webservice.core.ToolMode;
import io.dockstore.webservice.core.Workflow;
import io.dockstore.webservice.core.WorkflowMode;
import io.dockstore.webservice.core.WorkflowVersion;
import io.openapi.api.impl.ToolsApiServiceImpl;
import io.openapi.model.ImageData;
import io.openapi.model.ToolFile;
import io.swagger.model.DescriptorTypeV20beta;
import io.swagger.model.FileWrapperV20beta;
import io.swagger.model.ToolV20beta;
import io.swagger.model.ToolVersionV20beta;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * @author gluu
 * @since 17/01/18
 */
class ToolsImplCommonTest {
    private static final String PLACEHOLDER_CONTENT = "potato";
    private static DockstoreWebserviceConfiguration actualConfig = new DockstoreWebserviceConfiguration();

    @BeforeAll
    public static void setup() {
        actualConfig.getExternalConfig().setHostname("localhost");
        actualConfig.getExternalConfig().setPort("8080");
        actualConfig.getExternalConfig().setScheme("http");
    }

    @Test
    void wdlSourceFileToToolDescriptor() {
        SourceFile sourceFile = new SourceFile();
        sourceFile.setType(DescriptorLanguage.FileType.DOCKSTORE_WDL);
        sourceFile.setPath("/Dockstore.wdl");
        sourceFile.setAbsolutePath("/Dockstore.wdl");
        sourceFile.setContent(SharedString.of(PLACEHOLDER_CONTENT));
        sourceFile.setId(9001);
        FileWrapperV20beta actualToolDescriptor = ApiV2BetaVersionConverter.getOldWrapper(ToolsImplCommon.sourceFileToToolDescriptor("/Dockstore.wdl", "", sourceFile));
        FileWrapperV20beta expectedToolDescriptor = new FileWrapperV20beta();
        expectedToolDescriptor.setUrl("/Dockstore.wdl");
        expectedToolDescriptor.setContent(PLACEHOLDER_CONTENT);
        assertEquals(actualToolDescriptor, expectedToolDescriptor);
    }

    @Test
    void cwlSourceFileToToolDescriptor() {
        SourceFile sourceFile = new SourceFile();
        sourceFile.setType(DescriptorLanguage.FileType.DOCKSTORE_CWL);
        sourceFile.setPath("/Dockstore.cwl");
        sourceFile.setAbsolutePath("/Dockstore.cwl");
        sourceFile.setContent(SharedString.of(PLACEHOLDER_CONTENT));
        sourceFile.setId(9001);
        FileWrapperV20beta actualToolDescriptor = ApiV2BetaVersionConverter.getOldWrapper(ToolsImplCommon.sourceFileToToolDescriptor("/Dockstore.cwl", "", sourceFile));
        FileWrapperV20beta expectedToolDescriptor = new FileWrapperV20beta();
        expectedToolDescriptor.setUrl("/Dockstore.cwl");
        expectedToolDescriptor.setContent(PLACEHOLDER_CONTENT);
        assertEquals(actualToolDescriptor, expectedToolDescriptor);
    }

    /**
     * This tests if the Dockstore Tool can be properly converted to a GA4GH Tool
     * The Dockstore Tool has with 3 WorkflowVersions
     * One workflow version is hidden and not verified
     * This tests all properties including the verified and verified sources but not meta-version.
     * Tests a tool with/without a toolname
     */
    @Test
    void convertDockstoreToolToTool() {
        convertDockstoreToolToTool("potato");
        convertDockstoreToolToTool(null);
    }

    private void convertDockstoreToolToTool(String toolname) {
        io.dockstore.webservice.core.Tool tool = new io.dockstore.webservice.core.Tool();
        tool.setMode(ToolMode.AUTO_DETECT_QUAY_TAGS_AUTOMATED_BUILDS);
        tool.setName("test6");
        tool.setDefaultDockerfilePath("/Dockerfile");
        tool.setDefaultCwlPath("/Dockstore.cwl");
        tool.setPrivateAccess(false);
        tool.setToolname(toolname);
        tool.setNamespace("test_org");
        tool.setRegistry(Registry.QUAY_IO.getDockerPath());
        tool.setGitUrl("git@github.com:test_org/test6.git");
        Tag tag = new Tag();
        tag.setImageId("sampleImageId");
        tag.setName("sampleTag");
        tag.setSize(0L);
        tag.setDockerfilePath("/Dockerfile");
        tag.setCwlPath("/Dockstore.cwl");
        tag.setAutomated(true);
        tag.setReference("sampleReference");
        tag.setValid(true);
        tag.setAuthors(Set.of(new Author("sampleAuthor")));
        List<Checksum> checksums = Collections.singletonList(new Checksum("SHA-1", "fakeChecksum"));
        Set<Image> image = Collections.singleton(new Image(checksums, "test_org/test6", "sampleTag", "SampleImageId", Registry.QUAY_IO, null, null));
        tag.setImages(image);
        Tag hiddenTag = new Tag();
        hiddenTag.setImageId("hiddenImageId");
        hiddenTag.setName("hiddenName");
        hiddenTag.setSize(9001L);
        hiddenTag.setDockerfilePath("/Dockerfile");
        hiddenTag.setCwlPath("HiddenDockstore.cwl");
        hiddenTag.setAutomated(true);
        hiddenTag.setReference("hiddenReference");
        hiddenTag.setValid(true);
        hiddenTag.setHidden(true);
        SourceFile sourceFile = new SourceFile();
        sourceFile.setId(0);
        sourceFile.setType(DescriptorLanguage.FileType.DOCKERFILE);
        sourceFile.setContent(SharedString.of("TEST DOCKERFILE"));
        sourceFile.setPath("/Dockerfile");
        sourceFile.setAbsolutePath("/Dockerfile");
        SourceFile sourceFile2 = new SourceFile();
        sourceFile2.setId(1);
        sourceFile2.setType(DescriptorLanguage.FileType.DOCKSTORE_CWL);
        sourceFile2.setContent(SharedString.of("TEST CWL"));
        sourceFile2.setPath("/Dockstore.cwl");
        sourceFile2.setAbsolutePath("/Dockstore.cwl");
        tag.addSourceFile(sourceFile);
        tag.addSourceFile(sourceFile2);
        tag.updateVerified();
        hiddenTag.addSourceFile(sourceFile);
        hiddenTag.addSourceFile(sourceFile2);
        tag.updateVerified();
        tool.addWorkflowVersion(tag);
        tool.setActualDefaultVersion(tag);
        tool.addWorkflowVersion(hiddenTag);
        tool.setCheckerWorkflow(null);
        ToolV20beta expectedTool = new ToolV20beta();
        if (toolname != null) {
            expectedTool.setUrl("http://localhost:8080/api/ga4gh/v2/tools/quay.io%2Ftest_org%2Ftest6%2Fpotato");
            expectedTool.setId("quay.io/test_org/test6/potato");
            expectedTool.setToolname("test6/potato");

        } else {
            expectedTool.setUrl("http://localhost:8080/api/ga4gh/v2/tools/quay.io%2Ftest_org%2Ftest6");
            expectedTool.setId("quay.io/test_org/test6");
            expectedTool.setToolname("test6");
        }
        expectedTool.setCheckerUrl("");
        expectedTool.setHasChecker(false);
        expectedTool.setOrganization("test_org");
        expectedTool.setToolclass(ToolClassesApiServiceImpl.getCommandLineToolClass());
        expectedTool.setDescription("");
        expectedTool.setAuthor("sampleAuthor");
        expectedTool.setMetaVersion(null);
        expectedTool.setAliases(Collections.emptyList());
        expectedTool.setContains(Collections.emptyList());
        expectedTool.setVerified(false);
        expectedTool.setSigned(false);
        expectedTool.setVersions(Collections.emptyList());
        expectedTool.setVerifiedSource("[]");
        ToolVersionV20beta expectedToolVersion = new ToolVersionV20beta();
        expectedToolVersion.setName("sampleTag");
        if (toolname != null) {
            expectedToolVersion.setUrl("http://localhost:8080/api/ga4gh/v2/tools/quay.io%2Ftest_org%2Ftest6%2Fpotato/versions/sampleTag");
            expectedToolVersion.setId("quay.io/test_org/test6/potato:sampleTag");
        } else {
            expectedToolVersion.setUrl("http://localhost:8080/api/ga4gh/v2/tools/quay.io%2Ftest_org%2Ftest6/versions/sampleTag");
            expectedToolVersion.setId("quay.io/test_org/test6:sampleTag");
        }
        // Images are grabbed on refresh, so
        expectedToolVersion.setImage("fakeChecksum");
        List<DescriptorTypeV20beta> descriptorTypeList = new ArrayList<>();
        descriptorTypeList.add(DescriptorTypeV20beta.CWL);
        expectedToolVersion.setDescriptorType(descriptorTypeList);
        expectedToolVersion.setContainerfile(true);
        expectedToolVersion.setMetaVersion(null);
        expectedToolVersion.setVerified(false);
        expectedToolVersion.setVerifiedSource("[]");
        expectedToolVersion.setRegistryUrl("quay.io");
        expectedToolVersion.setImageName("quay.io/test_org/test6:sampleTag");
        List<ToolVersionV20beta> expectedToolVersions = new ArrayList<>();
        expectedToolVersions.add(expectedToolVersion);
        expectedTool.setVersions(expectedToolVersions);
        ToolV20beta actualTool = ApiV2BetaVersionConverter.getTool(ToolsImplCommon.convertEntryToTool(tool, actualConfig, false));
        actualTool.setMetaVersion(null);
        actualTool.getVersions().parallelStream().forEach(version -> version.setMetaVersion(null));
        assertEquals(expectedTool, actualTool);
        ToolV20beta actualToolWithHiddenVersions = ApiV2BetaVersionConverter.getTool(ToolsImplCommon.convertEntryToTool(tool, actualConfig, true));
        assertEquals(actualTool.getVersions().size() + 1, actualToolWithHiddenVersions.getVersions().size());
    }

    /**
     * Gets a fake source file to use for testing.  Only a few parameters
     *
     * @param verifiedSource If verified, what the verified source is
     * @param isService      Whether the entry that's going to add this file is a service or not
     * @param path           The path of the sourcefile, must be unique if added to the same version
     * @return
     */
    private SourceFile getFakeSourceFile(String verifiedSource, boolean isService, String path) {
        SourceFile sourceFile = new SourceFile();
        sourceFile.setId(461402);
        sourceFile.setContent(SharedString.of(PLACEHOLDER_CONTENT));
        sourceFile.setPath(path);
        sourceFile.setAbsolutePath(path);
        if (verifiedSource != null) {
            SourceFile.VerificationInformation verificationInformation1 = new SourceFile.VerificationInformation();
            verificationInformation1.verified = true;
            verificationInformation1.metadata = verifiedSource;
            verificationInformation1.platformVersion = "1.7.0";
            Map<String, SourceFile.VerificationInformation> verificationInformationMap = new HashMap<>();
            verificationInformationMap.put("platform", verificationInformation1);
            sourceFile.setVerifiedBySource(verificationInformationMap);
        }
        if (isService) {
            sourceFile.setType(DescriptorLanguage.FileType.DOCKSTORE_SERVICE_YML);
        } else {
            sourceFile.setType(DescriptorLanguage.FileType.DOCKSTORE_WDL);
        }
        return sourceFile;
    }

    @Test
    void testGalaxyConversion() {
        Workflow workflow = new BioWorkflow();
        workflow.setSourceControl(SourceControl.GITHUB);
        workflow.setRepository("fakeRepository");
        workflow.setOrganization("fakeOrganization");
        WorkflowVersion workflowVersion = new WorkflowVersion();
        SourceFile galaxyDescriptor = getFakeSourceFile(null, false, "/Galaxy.ga");
        galaxyDescriptor.setType(DescriptorLanguage.FileType.DOCKSTORE_GXFORMAT2);
        SourceFile dockstoreYML = getFakeSourceFile(null, false, "/.dockstore.yml");
        dockstoreYML.setType(DescriptorLanguage.FileType.DOCKSTORE_YML);
        Set<SourceFile> sourceFiles = new HashSet<>();
        sourceFiles.add(galaxyDescriptor);
        sourceFiles.add(dockstoreYML);
        workflowVersion.addSourceFile(dockstoreYML);
        workflowVersion.addSourceFile(galaxyDescriptor);
        workflowVersion.setWorkflowPath("/Galaxy.ga");
        List<String> workflowPaths = new ArrayList<>();
        workflowPaths.add("/Galaxy.ga");
        workflowVersion.setName("fakeName");
        workflow.addWorkflowVersion(workflowVersion);
        List<ToolFile> toolFiles = ToolsApiServiceImpl.getToolFiles(sourceFiles, workflowPaths, DescriptorTypeV20beta.GXFORMAT2.toString(), "");
        assertEquals(2, toolFiles.size());
    }

    /**
     * This tests if the Dockstore Workflow can be properly converted to a GA4GH Tool
     * The workflow has 3 WorkflowVersions
     * One workflow version is hidden and not verified
     * The other two versions are verified and not hidden
     * Those two versions are verified by separate groups
     * This tests all properties including the verified and verified sources but not meta-version.
     * Tests a workflow with/without a workflowname
     */
    @Test
    void convertDockstoreWorkflowToTool() throws IOException {
        convertDockstoreWorkflowToTool("potato", false);
        convertDockstoreWorkflowToTool(null, false);

        convertDockstoreWorkflowToTool("potato", true);
        convertDockstoreWorkflowToTool(null, true);
    }

    @SuppressWarnings("checkstyle:MethodLength")
    private void convertDockstoreWorkflowToTool(String toolname, boolean isService) throws IOException {
        ObjectMapper mapper = Utils.getObjectMapper();
        final String reference1 = "aaa";
        final String reference2 = "bbb";
        final String reference3 = "ccc";
        String json;
        SourceFile actualSourceFile1 = getFakeSourceFile(null, isService, "/pcawg-cgp-somatic-workflow.wdl");
        WorkflowVersion actualWorkflowVersion1 = new WorkflowVersion();
        actualWorkflowVersion1.setWorkflowPath("/pcawg-cgp-somatic-workflow.wdl");
        actualWorkflowVersion1.setLastModified(null);
        actualWorkflowVersion1.setReference(reference1);
        actualWorkflowVersion1.addSourceFile(actualSourceFile1);
        actualWorkflowVersion1.setHidden(true);
        actualWorkflowVersion1.setValid(true);
        actualWorkflowVersion1.setName(reference1);
        actualWorkflowVersion1.setDirtyBit(false);
        actualWorkflowVersion1.setValid(false);
        Workflow workflow = isService ? new Service() : new BioWorkflow();
        json = mapper.writeValueAsString(actualWorkflowVersion1);
        WorkflowVersion actualWorkflowVersion2 = mapper.readValue(json, WorkflowVersion.class);
        actualWorkflowVersion2.setName(reference2);
        actualWorkflowVersion2.setReference(reference2);
        actualWorkflowVersion2.setHidden(false);
        actualWorkflowVersion2.addSourceFile(actualSourceFile1);
        SourceFile sourceFile2 = getFakeSourceFile("chickenTesterSource", isService, "/pcawg-cgp-somatic-workflow2.wdl");
        actualWorkflowVersion2.addSourceFile(sourceFile2);
        json = mapper.writeValueAsString(actualWorkflowVersion2);
        WorkflowVersion actualWorkflowVersion3 = mapper.readValue(json, WorkflowVersion.class);
        actualWorkflowVersion3.setName(reference3);
        actualWorkflowVersion3.setReference(reference3);
        actualWorkflowVersion3.addSourceFile(actualSourceFile1);
        actualWorkflowVersion3.addSourceFile(sourceFile2);
        SourceFile sourceFile3 = getFakeSourceFile("potatoTesterSource", isService, "/pcawg-cgp-somatic-workflow.wdl3");
        actualWorkflowVersion3.addSourceFile(sourceFile3);
        actualWorkflowVersion1.updateVerified();
        actualWorkflowVersion2.updateVerified();
        actualWorkflowVersion3.updateVerified();
        // Check that Dockstore version is actually has the right verified source
        String[] expectedVerifiedSource = {"chickenTesterSource", "potatoTesterSource"};
        String[] actualVerifiedSource = actualWorkflowVersion3.getVerifiedSources();
        assertArrayEquals(expectedVerifiedSource, actualVerifiedSource);
        workflow.addWorkflowVersion(actualWorkflowVersion1);
        workflow.addWorkflowVersion(actualWorkflowVersion2);
        workflow.addWorkflowVersion(actualWorkflowVersion3);
        workflow.setMode(WorkflowMode.FULL);
        workflow.setWorkflowName(toolname);
        workflow.setOrganization("ICGC-TCGA-PanCancer");
        workflow.setRepository("wdl-pcawg-sanger-cgp-workflow");
        workflow.setSourceControl(SourceControl.GITHUB);
        workflow.setDescriptorType(isService ? DescriptorLanguage.SERVICE : DescriptorLanguage.WDL);
        workflow.setDefaultWorkflowPath("/pcawg-cgp-somatic-workflow.wdl");
        workflow.setDefaultTestParameterFilePath(null);
        workflow.setId(950);
        workflow.setAuthors(Collections.emptySet());
        workflow.setDescription(null);
        workflow.setLabels(Collections.emptySortedSet());
        workflow.setUsers(Collections.emptySortedSet());
        workflow.setIsPublished(true);
        workflow.setLastModified(null);
        workflow.setLastUpdated(null);
        workflow.setGitUrl("git@github.com:ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow.git");
        if (workflow instanceof BioWorkflow bioWorkflow) {
            bioWorkflow.setCheckerWorkflow(bioWorkflow);
        }
        ToolV20beta actualTool = ApiV2BetaVersionConverter.getTool(ToolsImplCommon.convertEntryToTool(workflow, actualConfig));
        ToolVersionV20beta expectedToolVersion1 = new ToolVersionV20beta();
        expectedToolVersion1.setName(reference2);
        if (toolname != null) {

            if (isService) {
                expectedToolVersion1
                    .setId("#service/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow/" + toolname + ":" + reference2);
                expectedToolVersion1.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23service%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow%2F"
                        + toolname + "/versions/" + reference2);
            } else {
                expectedToolVersion1
                    .setId("#workflow/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow/" + toolname + ":" + reference2);
                expectedToolVersion1.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23workflow%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow%2F"
                        + toolname + "/versions/" + reference2);
            }
        } else {

            if (isService) {
                expectedToolVersion1.setId("#service/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow:" + reference2);
                expectedToolVersion1.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23service%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow/versions/"
                        + reference2);
            } else {
                expectedToolVersion1.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23workflow%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow/versions/"
                        + reference2);
                expectedToolVersion1.setId("#workflow/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow:" + reference2);
            }
        }

        List<DescriptorTypeV20beta> descriptorTypeList = new ArrayList<>();
        if (isService) {
            descriptorTypeList.add(DescriptorTypeV20beta.SERVICE);
        } else {
            descriptorTypeList.add(DescriptorTypeV20beta.WDL);
        }
        expectedToolVersion1.setImage("");
        expectedToolVersion1.setDescriptorType(descriptorTypeList);
        expectedToolVersion1.setContainerfile(false);
        // Meta-version dates are currently dependant on the environment, disabling for now
        expectedToolVersion1.setMetaVersion(null);
        expectedToolVersion1.setVerified(true);
        expectedToolVersion1.setVerifiedSource("[\"chickenTesterSource\"]");
        expectedToolVersion1.setImageName("");
        expectedToolVersion1.setRegistryUrl("");
        json = mapper.writeValueAsString(expectedToolVersion1);
        ToolVersionV20beta expectedToolVersion2 = mapper.readValue(json, ToolVersionV20beta.class);
        expectedToolVersion2.setName(reference3);
        expectedToolVersion2.setVerifiedSource("[\"chickenTesterSource\",\"potatoTesterSource\"]");
        expectedToolVersion2.setImageName("");
        expectedToolVersion2.setRegistryUrl("");

        if (toolname != null) {
            if (isService) {
                expectedToolVersion2
                    .setId("#service/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow/" + toolname + ":" + reference3);
                expectedToolVersion2.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23service%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow%2F"
                        + toolname + "/versions/" + reference3);
            } else {
                expectedToolVersion2
                    .setId("#workflow/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow/" + toolname + ":" + reference3);
                expectedToolVersion2.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23workflow%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow%2F"
                        + toolname + "/versions/" + reference3);
            }
        } else {

            if (isService) {
                expectedToolVersion2.setId("#service/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow:" + reference3);
                expectedToolVersion2.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23service%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow/versions/"
                        + reference3);
            } else {
                expectedToolVersion2.setId("#workflow/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow:" + reference3);
                expectedToolVersion2.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23workflow%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow/versions/"
                        + reference3);
            }
        }
        List<ToolVersionV20beta> expectedToolVersions = new ArrayList<>();
        expectedToolVersions.add(expectedToolVersion1);
        expectedToolVersions.add(expectedToolVersion2);
        ToolV20beta expectedTool = new ToolV20beta();

        expectedTool.setOrganization("ICGC-TCGA-PanCancer");
        if (toolname != null) {

            if (isService) {
                expectedTool.setId("#service/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow/" + toolname);
                expectedTool.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23service%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow%2F"
                        + toolname);
            } else {
                expectedTool.setId("#workflow/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow/" + toolname);
                expectedTool.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23workflow%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow%2F"
                        + toolname);
            }
            expectedTool.setToolname("wdl-pcawg-sanger-cgp-workflow/" + toolname);
            expectedTool.setCheckerUrl(isService ? "" :
                "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23workflow%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow%2F" + toolname);
        } else {

            if (isService) {
                expectedTool.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23service%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow");
                expectedTool.setId("#service/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow");
            } else {
                expectedTool.setUrl(
                    "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23workflow%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow");
                expectedTool.setId("#workflow/github.com/ICGC-TCGA-PanCancer/wdl-pcawg-sanger-cgp-workflow");
            }
            expectedTool.setToolname("wdl-pcawg-sanger-cgp-workflow");
            expectedTool.setCheckerUrl(isService ? "" :
                "http://localhost:8080" + GA4GH_API_PATH_V2_BETA + "/tools/%23workflow%2Fgithub.com%2FICGC-TCGA-PanCancer%2Fwdl-pcawg-sanger-cgp-workflow");
        }
        expectedTool.setHasChecker(!isService);
        expectedTool.setToolclass(isService ? ToolClassesApiServiceImpl.getServiceClass() : ToolClassesApiServiceImpl.getWorkflowClass());
        expectedTool.setDescription("");
        expectedTool.setAuthor("Unknown author");
        // Meta-version dates are currently dependant on the environment, disabling for now
        expectedTool.setMetaVersion(null);
        expectedTool.setContains(Collections.emptyList());
        expectedTool.setAliases(Collections.emptyList());
        expectedTool.setVerified(true);
        expectedTool.setVerifiedSource("[\"chickenTesterSource\",\"potatoTesterSource\"]");
        expectedTool.setSigned(false);
        expectedTool.setVersions(expectedToolVersions);
        actualTool.setMetaVersion(null);

        // Meta-version dates are currently dependant on the environment, disabling for now
        List<ToolVersionV20beta> versions = actualTool.getVersions();
        versions.forEach(version -> version.setMetaVersion(null));
        actualTool.setVersions(versions);
        assertEquals(expectedTool, actualTool);
    }

    @Test
    void sourceFileToToolTests() {
        SourceFile sourceFile = new SourceFile();
        sourceFile.setType(DescriptorLanguage.FileType.CWL_TEST_JSON);
        sourceFile.setPath("/test.cwl.json");
        sourceFile.setAbsolutePath("/test.cwl.json");
        sourceFile.setContent(SharedString.of(PLACEHOLDER_CONTENT));
        sourceFile.setId(9001);
        FileWrapperV20beta actualToolTests = ApiV2BetaVersionConverter.getOldWrapper(ToolsImplCommon.sourceFileToToolTests("", sourceFile, null));
        FileWrapperV20beta expectedToolTests = new FileWrapperV20beta();
        expectedToolTests.setContent(PLACEHOLDER_CONTENT);
        expectedToolTests.setUrl("/test.cwl.json");
        assertEquals(expectedToolTests, actualToolTests);
    }

    @Test
    void processImageDataForToolVersionTest() {
        io.dockstore.webservice.core.Tool tool = new io.dockstore.webservice.core.Tool();
        Tag tag = new Tag();
        Image image = new Image(new ArrayList<>(), "dummy", "dummy", "a", Registry.QUAY_IO, 1L, "now");
        Image image2 = new Image(new ArrayList<>(), "dummy", "dummy", "b", Registry.QUAY_IO, 2L, "now");
        Set<Image> images = new HashSet<>();
        images.add(image);
        images.add(image2);
        tag.setImages(images);
        tool.addWorkflowVersion(tag);
        io.openapi.model.ToolVersion toolVersion = new io.openapi.model.ToolVersion();
        toolVersion.setImages(new ArrayList<>());
        ToolsImplCommon.processImageDataForToolVersion(tool, tag, toolVersion);
        assertEquals(2, toolVersion.getImages().size(), "There should be the same amount of images as the Tag");
        List<Long> sortedSizes = toolVersion.getImages().stream().map(ImageData::getSize).sorted().toList();
        assertEquals(Long.valueOf(1L), sortedSizes.get(0));
        assertEquals(Long.valueOf(2L), sortedSizes.get(1));
        toolVersion = new io.openapi.model.ToolVersion();
        tag.setImages(new HashSet<>());
        tool = new io.dockstore.webservice.core.Tool();
        tool.addWorkflowVersion(tag);
        toolVersion.setImages(new ArrayList<>());
        ToolsImplCommon.processImageDataForToolVersion(tool, tag, toolVersion);
        assertEquals(1, toolVersion.getImages().size(), "There should be one default image when the Tag has none");
        assertEquals(Long.valueOf(0L), toolVersion.getImages().get(0).getSize());
    }

    /**
     * Tests convertEntryToTool with an explicit collection of versions to convert. TRS uses this to convert one page of versions
     * for GET /tools/{id}/versions, and an empty list for includeVersions=false, so that versions that are not returned are never
     * loaded or converted.
     */
    @Test
    void convertOnlyGivenVersions() {
        Workflow workflow = new BioWorkflow();
        workflow.setOrganization("ICGC-TCGA-PanCancer");
        workflow.setRepository("wdl-pcawg-sanger-cgp-workflow");
        workflow.setSourceControl(SourceControl.GITHUB);
        workflow.setDescriptorType(DescriptorLanguage.WDL);
        workflow.setIsPublished(true);
        // two versions with descriptions and a descriptor file, since versions without a descriptor are not shown in TRS
        List<WorkflowVersion> versions = new ArrayList<>();
        for (String name : List.of("aaa", "bbb")) {
            WorkflowVersion version = new WorkflowVersion();
            version.setName(name);
            version.setReference(name);
            version.setDescriptionAndDescriptionSource("a description that could be long", DescriptionSource.DESCRIPTOR);
            version.addSourceFile(getFakeSourceFile(null, false, "/pcawg-cgp-somatic-workflow.wdl"));
            workflow.addWorkflowVersion(version);
            versions.add(version);
        }
        // without a collection of versions, all of the workflow's versions are converted
        assertEquals(2, ToolsImplCommon.convertEntryToTool(workflow, actualConfig).getVersions().size());
        // an empty list (as used for includeVersions=false) converts none of them
        assertTrue(ToolsImplCommon.convertEntryToTool(workflow, actualConfig, false, List.of()).getVersions().isEmpty());
        // a subset (as used for a page of versions) converts only that subset
        List<io.openapi.model.ToolVersion> toolVersions = ToolsImplCommon.convertEntryToTool(workflow, actualConfig, false, List.of(versions.get(1))).getVersions();
        assertEquals(1, toolVersions.size());
        io.openapi.model.ToolVersion toolVersion = toolVersions.get(0);
        assertEquals("bbb", toolVersion.getName());

        // version descriptions can be large, so conversion leaves them empty (only the single-version endpoint fills them in)
        assertEquals("", toolVersion.getDescription());
    }
}
