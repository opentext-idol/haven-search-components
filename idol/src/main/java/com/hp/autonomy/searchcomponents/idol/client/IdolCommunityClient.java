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
import com.autonomy.aci.client.transport.InputStreamActionParameter;
import com.autonomy.aci.client.util.ActionParameters;
import com.hp.autonomy.types.requests.idol.actions.user.UserActions;
import com.hp.autonomy.types.requests.idol.actions.user.params.UserAddParams;
import com.hp.autonomy.types.requests.idol.actions.user.params.UserDeleteParams;
import com.hp.autonomy.types.requests.idol.actions.user.params.UserReadParams;
import com.opentext.idol.types.responses.User;
import com.opentext.idol.types.responses.community.DecryptSecurityInfoResponseData;
import com.opentext.idol.types.responses.community.EncryptSecurityInfoResponseData;
import com.opentext.idol.types.responses.community.SecurityInfo;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Interact with IDOL Community.
 */
public class IdolCommunityClient extends AbstractIdolClient {
    private static final Processor<User> userProcessor = processorFactory.getResponseDataProcessor(User.class);
    private static final Processor<DecryptSecurityInfoResponseData> decryptSecurityInfoProcessor =
            processorFactory.getResponseDataProcessor(DecryptSecurityInfoResponseData.class);
    private static final Processor<EncryptSecurityInfoResponseData> encryptSecurityInfoProcessor =
            processorFactory.getResponseDataProcessor(EncryptSecurityInfoResponseData.class);
    private static final Processor<Void> voidProcessor = processorFactory.getVoidProcessor();

    /**
     * @param protocol Backend protocol
     * @param host Backend hostname
     * @param port Backend ACI port
     * @param path Backend request path
     * @param encryptionCodec Send encrypted requests
     */
    public IdolCommunityClient(
            final AciServerDetails.TransportProtocol protocol,
            final String host,
            final int port,
            final String path,
            final EncryptionCodec encryptionCodec
    ) {
        this(buildAciService(protocol, host, port, path, encryptionCodec));
    }

    // for tests
    public IdolCommunityClient(final AciService aciService) {
        super(aciService);
    }

    /**
     * Create a user.
     *
     * @param username
     * @param password
     * @throws AciServiceException
     */
    public void createUser(final String username, final String password) throws AciServiceException {
        final ActionParameters params = new ActionParameters(UserActions.UserAdd.name());
        params.add(UserAddParams.UserName.name(), username);
        params.add(UserAddParams.Password.name(), password);
        aciService.executeAction(params, voidProcessor);
    }

    /**
     * Delete a user.
     *
     * @param username
     * @throws AciServiceException
     */
    public void deleteUser(final String username) throws AciServiceException {
        final ActionParameters params = new ActionParameters(UserActions.UserDelete.name());
        params.add(UserDeleteParams.UserName.name(), username);
        aciService.executeAction(params, voidProcessor);
    }

    /**
     * @param username
     * @param password
     * @return SecurityInfo for the user; null if Community is not configured with document security, or disallows
     *         reading SecurityInfo without password and password is null
     * @throws AciServiceException
     */
    public String getSecurityInfo(final String username, final String password) throws AciServiceException {
        // Production environments typically configure Community to back onto another user store, so we use
        // deferlogin=true.  Some less common configurations, particularly test setups, may only yield security info
        // with deferlogin=false, so try that afterwards.
        final String securityInfo = getSecurityInfo(username, password, true);
        return securityInfo != null ? securityInfo : getSecurityInfo(username, password, false);
    }

    private String getSecurityInfo(final String username, final String password, final boolean deferLogin) throws AciServiceException {
        final ActionParameters params = new ActionParameters(UserActions.UserRead.name());
        params.add(UserReadParams.UserName.name(), username);
        params.add(UserReadParams.SecurityInfo.name(), true);
        params.add(UserReadParams.DeferLogin.name(), deferLogin);
        params.add(UserReadParams.Password.name(), password);
        return aciService.executeAction(params, userProcessor).getSecurityinfo();
    }

    /**
     * @param securityInfo Security info string
     * @return Decrypted security info
     * @throws AciServiceException
     */
    public SecurityInfo decryptSecurityInfo(final String securityInfo) throws AciServiceException {
        final ActionParameters params = new ActionParameters("UserDecryptSecurityInfo");
        params.add("SecurityInfo", securityInfo);
        return aciService.executeAction(params, decryptSecurityInfoProcessor).getSecurityInfo();
    }

    /**
     * @param securityConfig Security config string
     * @return Encrypted security info string
     * @throws AciServiceException
     */
    public String encryptSecurityInfo(final String securityConfig) throws AciServiceException {
        final ActionParameters params = new ActionParameters("UserEncryptSecurityInfo");
        final InputStream securityConfigStream = new ByteArrayInputStream(
                securityConfig.getBytes(StandardCharsets.UTF_8));
        params.add(new InputStreamActionParameter("SecurityConfig", securityConfigStream));
        return aciService.executeAction(params, encryptSecurityInfoProcessor).getSecurityInfo();
    }

}
