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

import com.autonomy.aci.client.transport.AciParameter;
import com.autonomy.aci.client.util.ActionParameters;
import com.opentext.idol.types.responses.community.SecurityInfo;
import com.opentext.idol.types.responses.community.SecurityInfoSection;
import com.opentext.idol.types.responses.community.SecurityInfoSectionEntry;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class IdolCommunityClientTest extends AbstractIdolClientTest {
    protected IdolCommunityClient client;

    @BeforeEach
    public void setUp() {
        client = new IdolCommunityClient(aciService);
    }

    @Test
    public void testCreateUser() {
        client.createUser("test-name", "test-pw");
        Assertions.assertEquals(Map.of(
                "Action", "UserAdd",
                "UserName", "test-name",
                "Password", "test-pw"
        ), verifyParams());
    }

    @Test
    public void testDeleteUser() {
        client.deleteUser("test-name");
        Assertions.assertEquals(Map.of(
                "Action", "UserDelete",
                "UserName", "test-name"
        ), verifyParams());
    }

    @Test
    public void testGetSecurityInfo() {
        mockResponse("UserRead", "userread.xml");
        final String secInfo = client.getSecurityInfo("test-name", "test-pass");

        Assertions.assertEquals(Map.of(
                "Action", "UserRead",
                "UserName", "test-name",
                "Password", "test-pass",
                "SecurityInfo", "true",
                "DeferLogin", "true"
        ), verifyParams());
        Assertions.assertEquals("test-security-info", secInfo);
    }

    @Test
    public void testGetSecurityInfo_missingThenPresent() {
        mockResponses(aciService, Map.of("UserRead", List.of("userread-nosecinfo.xml", "userread.xml")));
        final String secInfo = client.getSecurityInfo("test-name", "test-pass");

        Assertions.assertEquals(List.of(
                Map.of(
                        "Action", "UserRead",
                        "UserName", "test-name",
                        "Password", "test-pass",
                        "SecurityInfo", "true",
                        "DeferLogin", "true"
                ),
                Map.of(
                        "Action", "UserRead",
                        "UserName", "test-name",
                        "Password", "test-pass",
                        "SecurityInfo", "true",
                        "DeferLogin", "false"
                )
        ), verifyAllParams());
        Assertions.assertEquals("test-security-info", secInfo);
    }

    @Test
    public void testGetSecurityInfo_missing() {
        mockResponse("UserRead", "userread-nosecinfo.xml");
        Assertions.assertNull(client.getSecurityInfo("test-name", "test-pass"));
    }

    @Test
    public void testDecryptSecurityInfo() {
        mockResponse("UserDecryptSecurityInfo", "userdecryptsecurityinfo.xml");
        final SecurityInfo secInfo = client.decryptSecurityInfo("sec-info");

        Assertions.assertEquals(Map.of(
                "Action", "UserDecryptSecurityInfo",
                "SecurityInfo", "sec-info"
        ), verifyParams());

        Assertions.assertEquals(new SecurityInfo(List.of(
                new SecurityInfoSection("DBs", List.of(
                        new SecurityInfoSectionEntry("names", "Archive+News+cfs+facts")
                )),
                new SecurityInfoSection("NT_V4", List.of(
                        new SecurityInfoSectionEntry("u", "test"),
                        new SecurityInfoSectionEntry("test", "val")
                )),
                new SecurityInfoSection("SECURITY", List.of(
                        new SecurityInfoSectionEntry("0", "NT_V4"),
                        new SecurityInfoSectionEntry("Number", "1"),
                        new SecurityInfoSectionEntry("ExpireTime", "1719409574"),
                        new SecurityInfoSectionEntry("Version", "2")
                ))
        )), secInfo);
    }

    @Test
    public void testEncryptSecurityInfo() throws Exception {
        mockResponse("UserEncryptSecurityInfo", "userencryptsecurityinfo.xml");
        final String secInfo = client.encryptSecurityInfo("security config");
        Assertions.assertEquals("test security info", secInfo);

        final ArgumentCaptor<Set<AciParameter>> paramsCaptor = ArgumentCaptor.forClass(Set.class);
        Mockito.verify(aciService).executeAction(paramsCaptor.capture(), Mockito.any());
        final ActionParameters params = new ActionParameters(paramsCaptor.getValue());
        Assertions.assertEquals(2, params. size());
        Assertions.assertEquals("UserEncryptSecurityInfo", params.get("action"));

        final Object secCfg = params.get("securityconfig");
        final List<InputStream> secCfgStreams = Assertions.assertInstanceOf(List.class, secCfg);
        Assertions.assertEquals(1, secCfgStreams.size());
        final InputStream secCfgStream = Assertions.assertInstanceOf(InputStream.class, secCfgStreams.get(0));
        Assertions.assertEquals("security config", new String(secCfgStream.readAllBytes()));
    }

}
