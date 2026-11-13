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
import com.autonomy.aci.client.services.Processor;
import com.autonomy.aci.client.transport.AciServerDetails;
import com.autonomy.aci.client.transport.EncryptionCodec;
import com.autonomy.aci.client.util.ActionParameters;
import com.autonomy.nonaci.ServerDetails;
import com.autonomy.nonaci.indexing.IndexCommand;
import com.autonomy.nonaci.indexing.IndexingService;
import com.autonomy.nonaci.indexing.impl.*;
import com.hp.autonomy.types.requests.idol.actions.status.StatusActions;
import com.opentext.idol.types.responses.GetStatusResponseData;
import com.opentext.idol.types.responses.IndexQueue;
import com.opentext.idol.types.responses.content.IndexerGetStatusResponseData;
import com.opentext.idol.types.responses.content.IndexerGetStatusResponseDataItem;

import java.io.InputStream;
import java.util.*;
import java.util.concurrent.TimeoutException;

/**
 * Perform ACI and index actions against IDOL Content.
 */
public class IdolContentIndexClient extends IdolContentClient {
    private final IndexingService indexService;
    protected final AciService indexAciService;
    private static final Processor<GetStatusResponseData> getStatusResponseProcessor =
            processorFactory.getResponseDataProcessor(GetStatusResponseData.class);
    private static final Processor<IndexerGetStatusResponseData> indexerGetStatusResponseProcessor =
            processorFactory.getResponseDataProcessor(IndexerGetStatusResponseData.class);

    /**
     * @param secInfoSource Send SecurityInfo from this source to all requests
     * @param protocol Backend protocol
     * @param aciHost Backend hostname
     * @param aciPort Backend ACI port
     * @param aciPath Backend request path for ACI requests
     * @param indexHost The hostname of the backend index service (DIH)
     * @param indexPort The index port of the backend index service (DIH)
     * @param indexPath Backend request path for index requests (DIH)
     * @param indexAciPort The aci port of the backend index service (DIH)
     * @param indexAciPath Backend request path for ACI requests to index service (DIH)
     * @param encryptionCodec Send encrypted requests
     */
    public IdolContentIndexClient(
            final SecurityInfoSource secInfoSource,
            final AciServerDetails.TransportProtocol protocol,
            final String aciHost,
            final int aciPort,
            final String aciPath,
            final String indexHost,
            final int indexPort,
            final String indexPath,
            final int indexAciPort,
            final String indexAciPath,
            final EncryptionCodec encryptionCodec
    ) {
        super(secInfoSource, protocol, aciHost, aciPort, aciPath, encryptionCodec);
        indexAciService = buildAciService(protocol, indexHost, indexAciPort, indexAciPath, encryptionCodec);
        indexService = new IndexingServiceImpl(
                new ServerDetails(ServerDetails.TransportProtocol.valueOf(protocol.name()),
                        indexHost, indexPort, indexPath == null ? "/" : indexPath),
                httpClient);
    }

    /**
     * @param secInfoSource Send SecurityInfo from this source to all requests
     * @param aciService Backend for ACI requests
     * @param indexAciService Backend for index ACI requests (i.e. IndexerGetStatus)
     * @param indexService Backend for index requests
     */
    public IdolContentIndexClient(
            final SecurityInfoSource secInfoSource,
            final AciService aciService,
            final AciService indexAciService,
            final IndexingService indexService
    ) {
        super(secInfoSource, aciService);
        this.indexAciService = indexAciService;
        this.indexService = indexService;
    }

    @Override
    public IdolContentIndexClient withSecurityInfoSource(final SecurityInfoSource secInfoSource) {
        return new IdolContentIndexClient(secInfoSource, rawAciService, indexAciService, indexService);
    }

    /**
     * Delete all documents and index data.  Note: this doesn't work properly against DIH, only Content.
     *
     * @param timeoutMs Fail if the index job takes longer than this to reach a final state
     * @throws AciServiceException If the command fails
     * @throws TimeoutException On reaching timeoutMs
     */
    public void initialise(final int timeoutMs) throws AciServiceException, TimeoutException {
        final long initialId = Objects.requireNonNullElse(getInitialId(), 0L) + 1;
        final DreInitialCommand cmd = new DreInitialCommand();
        cmd.setInitialId(String.valueOf(initialId));
        final int indexId = indexService.executeCommand(cmd);
        waitForIndexJobs(List.of(indexId), timeoutMs, List.of(), initialId);
    }

    /**
     * Synchronise pending index changes to disk and make changes available for querying.
     *
     * @param timeoutMs Fail if the index job takes longer than this to reach a final state
     * @throws AciServiceException If the command fails
     * @throws TimeoutException On reaching timeoutMs
     */
    public void sync(final int timeoutMs) throws AciServiceException, TimeoutException {
        final int indexId = indexService.executeCommand(new DreSyncCommand());
        waitForIndexJob(indexId, timeoutMs);
    }

    /**
     * Create a database.
     *
     * @param name Database name
     * @param timeoutMs Fail if the index job takes longer than this to reach a final state
     * @throws AciServiceException If the command fails
     * @throws TimeoutException On reaching timeoutMs
     */
    public void createDatabase(final String name, final int timeoutMs)
            throws AciServiceException, TimeoutException
    {
        final DreCreateDBaseCommand cmd = new DreCreateDBaseCommand();
        cmd.setDreDbName(name);
        final int indexId = indexService.executeCommand(cmd);
        waitForIndexJob(indexId, timeoutMs, List.of(IndexCommand.STATUS_DB_EXISTS));
    }

    /**
     * Delete a database.  Succeed if the database doesn't exist.
     *
     * @param name Database name
     * @param timeoutMs Fail if the index job takes longer than this to reach a final state
     * @throws AciServiceException If the command fails
     * @throws TimeoutException On reaching timeoutMs
     */
    public void deleteDatabase(final String name, final int timeoutMs)
            throws AciServiceException, TimeoutException
    {
        final DreRemoveDBase cmd = new DreRemoveDBase();
        cmd.setDreDbName(name);
        final int indexId = indexService.executeCommand(cmd);
        waitForIndexJob(indexId, timeoutMs);
    }

    /**
     * Add documents.
     *
     * @param xmlStream XML document data, including trailing #DREENDDATA
     * @return Index job ID
     * @throws AciServiceException If submitting the command fails
     */
    public int addXmlDocs(final InputStream xmlStream) throws AciServiceException {
        final DreAddDataCommand cmd = new DreAddDataCommand();
        cmd.setPostData(xmlStream);
        cmd.setDocumentFormat(DreAddDataCommand.DocumentFormat.XML);
        return indexService.executeCommand(cmd);
    }

    /**
     * Add documents.
     *
     * @param xmlStream XML document data, including trailing #DREENDDATA
     * @return Index job ID
     * @throws AciServiceException If submitting the command fails
     */
    public int addIdxDocs(final InputStream idxStream, final String dbName) throws AciServiceException {
        final DreAddDataCommand cmd = new DreAddDataCommand();
        cmd.setPostData(idxStream);
        cmd.setDocumentFormat(DreAddDataCommand.DocumentFormat.IDX);
        cmd.setDreDbName(dbName);
        return indexService.executeCommand(cmd);
    }

    /**
     * Wait until an index job has finished.
     *
     * @param id Index ID
     * @param timeoutMs Fail if the index job takes longer than this to reach a final state
     * @throws TimeoutException On reaching timeoutMs
     * @throws AciServiceException If the index job fails
     */
    public void waitForIndexJob(final int id, final int timeoutMs) throws TimeoutException, AciServiceException {
        waitForIndexJob(id, timeoutMs, List.of());
    }

    /**
     * Wait until all of the given index jobs have finished.
     *
     * @param ids Index IDs
     * @param timeoutMs Fail if the index job takes longer than this to reach a final state
     * @throws TimeoutException On reaching timeoutMs
     * @throws AciServiceException If any of the index jobs fail
     */
    public void waitForIndexJobs(final List<Integer> ids, final int timeoutMs)
            throws TimeoutException, AciServiceException
    {
        waitForIndexJobs(ids, timeoutMs, List.of());
    }

    /**
     * Wait until an index job has finished.
     *
     * @param id Index ID
     * @param timeoutMs Fail if the index job takes longer than this to reach a final state
     * @param allowedStatuses Index job status codes to treat as success/complete
     * @throws TimeoutException On reaching timeoutMs
     * @throws AciServiceException If the index job fails
     */
    public void waitForIndexJob(final int id, final int timeoutMs, final Collection<Integer> allowedStatuses)
            throws TimeoutException, AciServiceException
    {
        waitForIndexJobs(List.of(id), timeoutMs, allowedStatuses);
    }

    /**
     * Wait until all of the given index jobs have finished.
     *
     * @param ids Index IDs
     * @param timeoutMs Fail if the index job takes longer than this to reach a final state
     * @param allowedStatuses Index job status codes to treat as success/complete
     * @throws TimeoutException On reaching timeoutMs
     * @throws AciServiceException If any of the index jobs fail
     */
    public void waitForIndexJobs(
            final List<Integer> ids,
            final int timeoutMs,
            final Collection<Integer> allowedStatuses
    ) throws TimeoutException, AciServiceException {
        waitForIndexJobs(ids, timeoutMs, allowedStatuses, null);
    }

    /**
     * Wait until all of the given index jobs have finished.
     *
     * @param ids Index IDs
     * @param timeoutMs Fail if the index job takes longer than this to reach a final state
     * @param allowedStatuses Index job status codes to treat as success/complete
     * @param initialId If not null, also wait until Content reports this as the InitialID of the last processed
     *                  DREINITIAL
     * @throws TimeoutException On reaching timeoutMs
     * @throws AciServiceException If any of the index jobs fail, or Content reports a different InitialID
     */
    public void waitForIndexJobs(
            final List<Integer> ids,
            final int timeoutMs,
            final Collection<Integer> allowedStatuses,
            final Long initialId
    ) throws TimeoutException, AciServiceException {
        final ActionParameters params = new ActionParameters(StatusActions.IndexerGetStatus.name());
        params.put("index", encodeMultiValue(ids.stream().map(id -> String.valueOf(id)).toList()));

        final Set<Integer> finalStatuses = new HashSet<>();
        finalStatuses.add(IndexCommand.STATUS_FINISHED);
        finalStatuses.add(IndexCommand.STATUS_PENDING_COMMIT);
        finalStatuses.addAll(allowedStatuses);

        final Long startInitialId = initialId == null ? null : getInitialId();

        int waitedMs = 0;
        int nextWaitMs = 10;
        while (true) {
            boolean initialised = true;
            if (initialId != null) {
                final Long currentInitialId = getInitialId();
                if (!initialId.equals(currentInitialId)) {
                    if (!Objects.equals(currentInitialId, startInitialId)) {
                        throw new AciServiceException(
                                "Expected initial ID " + initialId + ", but found " + currentInitialId);
                    }
                    initialised = false;
                }
            }

            final List<IndexerGetStatusResponseDataItem> items =
                    indexAciService.executeAction(params, indexerGetStatusResponseProcessor).getItem();
            // items can legitimately be null if called quickly after a DREINITIAL
            if (items != null) {
                final Set<Integer> finishedIds = new HashSet<>();
                for (var item : items) {
                    final int status = item.getStatus();
                    if (finalStatuses.contains(status)) {
                        finishedIds.add(item.getId().intValue());
                    } else if (status < 0 && !IndexCommand.QUEUED_STATUSES.contains(status)) {
                        throw new AciServiceException("Index job " + item.getId() + " has status " + status);
                    }
                }

                if (initialised && finishedIds.containsAll(ids)) {
                    break;
                }
            }

            final int remainingTimeMs = timeoutMs - waitedMs;
            if (remainingTimeMs <= 0) {
                throw new TimeoutException();
            }
            try {
                Thread.sleep(Math.min(nextWaitMs, remainingTimeMs));
            } catch (final InterruptedException e) {
                throw new AciServiceException(e);
            }
            waitedMs += nextWaitMs;
            nextWaitMs *= 2;
        }
    }

    /**
     * @return Current initialId from Content; null if no DREINITIAL has been processed yet
     */
    private Long getInitialId() throws AciServiceException {
        final IndexQueue indexQueue = indexAciService.executeAction(
                new ActionParameters(StatusActions.GetStatus.name()),
                getStatusResponseProcessor
        ).getIndexqueue();
        return indexQueue == null ? null : indexQueue.getInitialid();
    }

}
