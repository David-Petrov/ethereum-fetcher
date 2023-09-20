package tech.lime.eth.controllers;

import org.junit.jupiter.api.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;
import tech.lime.eth.monads.Result;
import tech.lime.eth.services.ethereum.client.EthereumClient;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

import tech.lime.eth.FakerUtils;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class MainControllerTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @SpyBean
    private EthereumClient ethClient;

    @Test
    @Transactional
    @SuppressWarnings("unchecked")
    void testGetAllFromDatabase_shouldNotFetchFromEthereum() {
        String[] hashes = {
            "0x9b2f6a3c2e1aed2cccf92ba666c22d053ad0d8a5da7aa1fd5477dcd6577b4524",
            "0x5a57e3051cb92e2d482515b07e7b3d1851722a74654657bd64a14c39ca3f9cf2",
            "0x71b9e2b44d40498c08a62988fac776d0eac0b5b9613c37f9f6f9a4b888a8b057",
            "0xc5f96bf1b54d3314425d2379bd77d7ed4e644f7c6e849a74832028b328d4d798",
        };

        String url = "/lime/eth?" + Arrays.stream(hashes).map("transactionHashes="::concat).collect(Collectors.joining("&"));

        Mockito
            .when(ethClient.fetchTransactionsFromEthereum(hashes))
            .thenReturn(
                Arrays.stream(hashes)
                    .collect(
                        Collectors.toMap(
                            hash -> hash,
                            hash -> Result.ok(FakerUtils.fakeTransaction(hash)))));

        restTemplate.getForObject(url, Void.class);

        var allResponse = restTemplate.getForObject("/lime/all", Map.class);
        var cachedTransactionsFromDatabase = (List<Map>) allResponse.get("transactions");
        var cachedHashes = cachedTransactionsFromDatabase.stream().map(tr -> (String) tr.get("hash"));

        assertArrayEquals(
            Arrays.stream(hashes).sorted().toArray(),
            cachedHashes.sorted().toArray(),
            "Expected hashes weren't returned from database at endpoint /lime/all.");

    }
}