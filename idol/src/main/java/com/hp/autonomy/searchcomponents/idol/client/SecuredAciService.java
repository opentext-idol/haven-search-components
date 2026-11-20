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
import com.autonomy.aci.client.transport.ActionParameter;
import com.autonomy.aci.client.util.ActionParameters;
import lombok.AllArgsConstructor;

import java.util.Set;

/**
 * AciService that adds security info to requests.
 */
@AllArgsConstructor
public class SecuredAciService implements AciService {
    /**
     * Used to perform ACI actions.
     */
    private final AciService delegate;
    /**
     * Used to retrieve security info.
     */
    private final SecurityInfoSource securityInfoSource;

    @Override
    public <T> T executeAction(final Set<? extends ActionParameter<?>> parameters, final Processor<T> processor) {
        return delegate.executeAction(securedParams(parameters), processor);
    }

    @Override
    public <T> T executeAction(
            final AciServerDetails serverDetails,
            final Set<? extends ActionParameter<?>> parameters,
            final Processor<T> processor
    ) {
        return delegate.executeAction(serverDetails, securedParams(parameters), processor);
    }

    /**
     * @param parameters ACI request parameters
     * @return Parameters with added security info
     */
    private Set<? extends ActionParameter<?>> securedParams(
            final Set<? extends ActionParameter<?>> parameters
    ) {
        final String securityInfo;
        try {
            securityInfo = securityInfoSource.get();
        } catch (final SecurityInfoRetrievalException e) {
            throw new AciServiceException(e);
        }
        if (securityInfo == null) {
            return parameters;
        }

        final ActionParameters securedParams = new ActionParameters(parameters);
        securedParams.add("SecurityInfo", securityInfo);
        return securedParams;
    }

}
