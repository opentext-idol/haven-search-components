/*
 * Copyright 2021-2026 Open Text.
 *
 * The only warranties for products and services of Open Text and its
 * affiliates and licensors ("Open Text") are as may be set forth in the
 * express warranty statements accompanying such products and services.
 * Nothing herein should be construed as constituting an additional
 * warranty. Open Text shall not be liable for technical or editorial
 * errors or omissions contained herein. The information contained herein
 * is subject to change without notice.
 *
 * Except as specifically indicated otherwise, this document contains
 * confidential information and a valid license is required for possession,
 * use or copying. If this work is provided to the U.S. Government,
 * consistent with FAR 12.211 and 12.212, Commercial Computer Software,
 * Computer Software Documentation, and Technical Data for Commercial Items
 * are licensed to the U.S. Government under vendor's standard commercial
 * license.
 */
package com.hp.autonomy.searchcomponents.idol.client;

import com.autonomy.aci.client.services.AciService;
import com.autonomy.aci.client.services.AciServiceException;
import com.autonomy.nonaci.indexing.IndexingService;
import com.autonomy.nonaci.indexing.impl.*;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import static org.mockito.ArgumentMatchers.any;

public class IdolContentIndexClientTest extends AbstractIdolContentClientTest {
    private IndexingService indexService;
    private IdolContentIndexClient indexClient;
    protected AciService indexAciService;

    @Override
    protected IdolContentClient buildClient(final SecurityInfoSource secInfoSource) {
        indexAciService = Mockito.mock(AciService.class);
        indexService = Mockito.mock(IndexingService.class);
        indexClient = new IdolContentIndexClient(secInfoSource, aciService, indexAciService, indexService);
        return indexClient;
    }

    @Nested
    public class Initialise {

        @Test
        public void testSuccess() throws Exception {
            Mockito.doReturn(3).when(indexService).executeCommand(any());
            mockResponses(indexAciService, Map.of(
                    "GetStatus", List.of(
                            "getstatus-initialid-0.xml",
                            "getstatus-initialid-1.xml"
                    ),
                    "IndexerGetStatus", List.of("indexergetstatus-finished.xml")
            ));
            indexClient.initialise(123);

            final DreInitialCommand expectedCommand = new DreInitialCommand();
            expectedCommand.setInitialId("1");
            Mockito.verify(indexService).executeCommand(expectedCommand);

            Assertions.assertEquals(List.of(
                    Map.of("Action", "GetStatus"),
                    Map.of("Action", "GetStatus"),
                    Map.of("Action", "GetStatus"),
                    Map.of("Action", "IndexerGetStatus", "index", "3")
            ), verifyAllIndexParams());
        }

        @Test
        public void testIndexError() throws Exception {
            mockResponses(indexAciService, Map.of("GetStatus", List.of("getstatus-initialid-0.xml")));
            Mockito.doThrow(new AciServiceException()).when(indexService).executeCommand(any());
            Assertions.assertThrows(AciServiceException.class, () -> indexClient.initialise(123));
            Mockito.verify(aciService, Mockito.never()).executeAction(any(), any());
        }

        @Test
        public void testNoExistingInitialId() throws Exception {
            Mockito.doReturn(3).when(indexService).executeCommand(any());
            mockResponses(indexAciService, Map.of(
                    "GetStatus", List.of(
                            "getstatus-noindexqueue.xml",
                            "getstatus-initialid-1.xml"
                    ),
                    "IndexerGetStatus", List.of("indexergetstatus-finished.xml")
            ));
            indexClient.initialise(123);

            final DreInitialCommand expectedCommand = new DreInitialCommand();
            expectedCommand.setInitialId("1");
            Mockito.verify(indexService).executeCommand(expectedCommand);
        }

        @Test
        public void testExistingInitialId() throws Exception {
            Mockito.doReturn(3).when(indexService).executeCommand(any());
            mockResponses(indexAciService, Map.of(
                    "GetStatus", List.of(
                            "getstatus-initialid-5.xml",
                            "getstatus-initialid-6.xml"
                    ),
                    "IndexerGetStatus", List.of("indexergetstatus-finished.xml")
            ));
            indexClient.initialise(123);

            final DreInitialCommand expectedCommand = new DreInitialCommand();
            expectedCommand.setInitialId("6");
            Mockito.verify(indexService).executeCommand(expectedCommand);
        }

    }

    @Nested
    public class CreateDatabase {

        @Test
        public void testSuccess() throws Exception {
            Mockito.doReturn(3).when(indexService).executeCommand(any());
            mockIndexResponse("indexergetstatus-finished.xml");
            indexClient.createDatabase("testdb", 123);

            final DreCreateDBaseCommand cmd = new DreCreateDBaseCommand();
            cmd.setDreDbName("testdb");
            Mockito.verify(indexService).executeCommand(cmd);
            Assertions.assertEquals(Map.of("Action", "IndexerGetStatus", "index", "3"), verifyIndexParams());
        }

        @Test
        public void testIndexError() throws Exception {
            Mockito.doThrow(new AciServiceException()).when(indexService).executeCommand(any());
            Assertions.assertThrows(AciServiceException.class, () -> indexClient.createDatabase("testdb", 123));

            Mockito.verify(aciService, Mockito.never()).executeAction(any(), any());
        }

    }

    @Nested
    public class DeleteDatabase {

        @Test
        public void testSuccess() throws Exception {
            Mockito.doReturn(3).when(indexService).executeCommand(any());
            mockIndexResponse("indexergetstatus-finished.xml");
            indexClient.deleteDatabase("testdb", 123);

            final DreRemoveDBase cmd = new DreRemoveDBase();
            cmd.setDreDbName("testdb");
            Mockito.verify(indexService).executeCommand(cmd);
            Assertions.assertEquals(Map.of("Action", "IndexerGetStatus", "index", "3"), verifyIndexParams());
        }

        @Test
        public void testIndexError() throws Exception {
            Mockito.doThrow(new AciServiceException()).when(indexService).executeCommand(any());
            Assertions.assertThrows(AciServiceException.class, () -> indexClient.deleteDatabase("testdb", 123));

            Mockito.verify(aciService, Mockito.never()).executeAction(any(), any());
        }

    }

    @Nested
    public class Sync {

        @Test
        public void testSuccess() throws Exception {
            Mockito.doReturn(3).when(indexService).executeCommand(any());
            mockIndexResponse("indexergetstatus-finished.xml");
            indexClient.sync(123);

            Mockito.verify(indexService).executeCommand(new DreSyncCommand());
            Assertions.assertEquals(Map.of("Action", "IndexerGetStatus", "index", "3"), verifyIndexParams());
        }

        @Test
        public void testIndexError() throws Exception {
            Mockito.doThrow(new AciServiceException()).when(indexService).executeCommand(any());
            Assertions.assertThrows(AciServiceException.class, () -> indexClient.sync(123));

            Mockito.verify(indexAciService, Mockito.never()).executeAction(any(), any());
        }

    }

    @Nested
    public class AddXmlDocs {

        @Test
        public void testSuccess() throws Exception {
            Mockito.doReturn(3).when(indexService).executeCommand(any());
            final ByteArrayInputStream xmlStream = new ByteArrayInputStream("data".getBytes(StandardCharsets.UTF_8));
            indexClient.addXmlDocs(xmlStream);

            final ArgumentCaptor<DreAddDataCommand> cmdCaptor = ArgumentCaptor.forClass(DreAddDataCommand.class);
            Mockito.verify(indexService).executeCommand(cmdCaptor.capture());
            final DreAddDataCommand cmd = cmdCaptor.getValue();
            Assertions.assertEquals(DreAddDataCommand.DocumentFormat.XML, cmd.getDocumentFormat());
            Assertions.assertEquals(xmlStream, cmd.getPostData().getContent());
        }

        @Test
        public void testIndexError() throws Exception {
            Mockito.doThrow(new AciServiceException()).when(indexService).executeCommand(any());
            final ByteArrayInputStream xmlStream = new ByteArrayInputStream("data".getBytes(StandardCharsets.UTF_8));
            Assertions.assertThrows(AciServiceException.class, () -> indexClient.addXmlDocs(xmlStream));
        }

    }

    @Nested
    public class WaitForIndexJobs {
        private static final Map<String, String> GET_STATUS_PARAMS = Map.of("Action", "GetStatus");

        private Map<String, String> igsParams(final String index) {
            return Map.of("Action", "IndexerGetStatus", "index", index);
        }

        @Test
        public void testFinished() throws Exception {
            mockIndexResponse("indexergetstatus-finished.xml");
            indexClient.waitForIndexJob(3, 5);
            Assertions.assertEquals(igsParams("3"), verifyIndexParams());
        }

        @Test
        public void testQueued() throws Exception {
            mockIndexResponse("indexergetstatus-queued.xml");
            Assertions.assertThrows(TimeoutException.class, () -> indexClient.waitForIndexJob(3, 5));
            Assertions.assertEquals(List.of(igsParams("3"), igsParams("3")), verifyAllIndexParams());
        }

        @Test
        public void testQueued_longerTimeout() throws Exception {
            mockIndexResponse("indexergetstatus-queued.xml");
            Assertions.assertThrows(TimeoutException.class, () -> indexClient.waitForIndexJob(3, 65));
            Assertions.assertEquals(List.of(igsParams("3"), igsParams("3"), igsParams("3"), igsParams("3")), verifyAllIndexParams());
        }

        @Test
        public void testPendingCommit() throws Exception {
            mockIndexResponse("indexergetstatus-pending.xml");
            indexClient.waitForIndexJob(3, 5);
            Assertions.assertEquals(igsParams("3"), verifyIndexParams());
        }

        @Test
        public void testInProgress() throws Exception {
            mockIndexResponse("indexergetstatus-progress.xml");
            Assertions.assertThrows(TimeoutException.class, () -> indexClient.waitForIndexJob(3, 5));
            Assertions.assertEquals(List.of(igsParams("3"), igsParams("3")), verifyAllIndexParams());
        }

        @Test
        public void testFailed() throws Exception {
            mockIndexResponse("indexergetstatus-failed.xml");
            Assertions.assertThrows(AciServiceException.class, () -> indexClient.waitForIndexJob(3, 5));
            Assertions.assertEquals(igsParams("3"), verifyIndexParams());
        }

        @Test
        public void testNoResponseItems() throws Exception {
            mockIndexResponse("indexergetstatus-noitems.xml");
            Assertions.assertThrows(TimeoutException.class, () -> indexClient.waitForIndexJob(3, 5));
            Assertions.assertEquals(List.of(igsParams("3"), igsParams("3")), verifyAllIndexParams());
        }

        @Test
        public void testQueuedThenFinished() throws Exception {
            mockResponses(indexAciService, Map.of(
                    "IndexerGetStatus", List.of("indexergetstatus-queued.xml", "indexergetstatus-finished.xml")
            ));
            indexClient.waitForIndexJob(3, 5);
            Assertions.assertEquals(List.of(igsParams("3"), igsParams("3")), verifyAllIndexParams());
        }

        @Test
        public void testQueuedThenInProgressThenFailed() throws Exception {
            mockResponses(indexAciService, Map.of("IndexerGetStatus", List.of(
                    "indexergetstatus-queued.xml",
                    "indexergetstatus-progress.xml",
                    "indexergetstatus-failed.xml"
            )));
            Assertions.assertThrows(AciServiceException.class, () -> indexClient.waitForIndexJob(3, 15));
            Assertions.assertEquals(List.of(igsParams("3"), igsParams("3"), igsParams("3")), verifyAllIndexParams());
        }

        @Test
        public void testMultipleIds() throws Exception {
            mockIndexResponse("indexergetstatus-multiple-finished.xml");
            indexClient.waitForIndexJobs(List.of(3, 5, 8), 5);
            Assertions.assertEquals(igsParams("3+5+8"), verifyIndexParams());
        }

        @Test
        public void testMultipleIds_queuedAndFinishedThenAllFinished() throws Exception {
            mockResponses(indexAciService, Map.of("IndexerGetStatus", List.of(
                    "indexergetstatus-multiple-queued-finished.xml",
                    "indexergetstatus-multiple-finished.xml"
            )));
            indexClient.waitForIndexJobs(List.of(3, 5, 8), 5);
            Assertions.assertEquals(List.of(igsParams("3+5+8"), igsParams("3+5+8")), verifyAllIndexParams());
        }

        @Test
        public void testMultipleIds_queuedAndFailed() throws Exception {
            mockIndexResponse("indexergetstatus-multiple-queued-failed.xml");
            Assertions.assertThrows(AciServiceException.class, () -> indexClient.waitForIndexJobs(List.of(3, 5, 8), 5));
            Assertions.assertEquals(igsParams("3+5+8"), verifyIndexParams());
        }

        @Test
        public void testInitialIdAlreadyUpdated() throws Exception {
            mockResponses(indexAciService, Map.of(
                    "GetStatus", List.of("getstatus-initialid-1.xml"),
                    "IndexerGetStatus", List.of("indexergetstatus-finished.xml")
            ));
            indexClient.waitForIndexJobs(List.of(3), 5, List.of(), 1L);

            Assertions.assertEquals(
                    List.of(GET_STATUS_PARAMS, GET_STATUS_PARAMS, igsParams("3")),
                    verifyAllIndexParams());
        }

        @Test
        public void testInitialIdDelay() throws Exception {
            mockResponses(indexAciService, Map.of(
                    "GetStatus", List.of(
                            "getstatus-initialid-0.xml",
                            "getstatus-initialid-0.xml",
                            "getstatus-initialid-1.xml"
                    ),
                    "IndexerGetStatus", List.of("indexergetstatus-finished.xml")
            ));
            indexClient.waitForIndexJobs(List.of(3), 5, List.of(), 1L);

            Assertions.assertEquals(
                    List.of(GET_STATUS_PARAMS, GET_STATUS_PARAMS, igsParams("3"), GET_STATUS_PARAMS, igsParams("3")),
                    verifyAllIndexParams());
        }

        @Test
        public void testInitialIdAlreadyUpdated_jobQueuedThenFinished() throws Exception {
            mockResponses(indexAciService, Map.of(
                    "GetStatus", List.of("getstatus-initialid-0.xml", "getstatus-initialid-1.xml"),
                    "IndexerGetStatus", List.of("indexergetstatus-queued.xml", "indexergetstatus-finished.xml")
            ));
            indexClient.waitForIndexJobs(List.of(3), 5, List.of(), 1L);

            Assertions.assertEquals(
                    List.of(GET_STATUS_PARAMS, GET_STATUS_PARAMS, igsParams("3"), GET_STATUS_PARAMS, igsParams("3")),
                    verifyAllIndexParams());
        }

        @Test
        public void testInitialIdTimeout() throws Exception {
            mockResponses(indexAciService, Map.of(
                    "GetStatus", List.of("getstatus-initialid-0.xml"),
                    "IndexerGetStatus", List.of("indexergetstatus-finished.xml")
            ));
            Assertions.assertThrows(
                    TimeoutException.class,
                    () -> indexClient.waitForIndexJobs(List.of(3), 5, List.of(), 1L));
        }

        @Test
        public void testInitialIdUnexpected() throws Exception {
            mockResponses(indexAciService, Map.of(
                    "GetStatus", List.of("getstatus-initialid-0.xml", "getstatus-initialid-99.xml"),
                    "IndexerGetStatus", List.of("indexergetstatus-finished.xml")
            ));
            Assertions.assertThrows(
                    AciServiceException.class,
                    () -> indexClient.waitForIndexJobs(List.of(3), 5, List.of(), 1L));
        }

        @Test
        public void testInitialIdMissing() throws Exception {
            mockResponses(indexAciService, Map.of(
                    "GetStatus", List.of("getstatus-noindexqueue.xml"),
                    "IndexerGetStatus", List.of("indexergetstatus-finished.xml")
            ));
            Assertions.assertThrows(
                    TimeoutException.class,
                    () -> indexClient.waitForIndexJobs(List.of(3), 5, List.of(), 1L));
        }

        @Test
        public void testInitialIdAlreadyUpdated_jobFailed() throws Exception {
            mockResponses(indexAciService, Map.of(
                    "GetStatus", List.of("getstatus-initialid-1.xml"),
                    "IndexerGetStatus", List.of("indexergetstatus-failed.xml")
            ));
            Assertions.assertThrows(
                    AciServiceException.class,
                    () -> indexClient.waitForIndexJobs(List.of(3), 5, List.of(), 1L));
        }

    }

    protected Map<String, Object> verifyIndexParams() {
        final List<Map<String, Object>> allParams = verifyAllIndexParams();
        Assertions.assertEquals(1, allParams.size());
        return allParams.get(0);
    }

    protected List<Map<String, Object>> verifyAllIndexParams() {
        return verifyAllParams(indexAciService);
    }

    protected void mockIndexResponse(final String resourceName) {
        mockResponses(indexAciService, Map.of("IndexerGetStatus", List.of(resourceName)));
    }
}
