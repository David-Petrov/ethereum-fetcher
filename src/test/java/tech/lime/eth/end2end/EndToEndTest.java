package tech.lime.eth.end2end;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.transaction.annotation.Transactional;
import tech.lime.eth.models.Transaction;
import tech.lime.eth.monads.Result;
import tech.lime.eth.repositories.UserRepository;
import tech.lime.eth.security.requests.LoginRequest;
import tech.lime.eth.services.ethereum.client.EthereumClient;

import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class EndToEndTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @SpyBean
    private EthereumClient ethClient;

    @Autowired
    private ObjectMapper objectMapper;

    public long countTransactionsSavedToAnyUser() {
        return StreamSupport.stream(userRepository.findAll().spliterator(), false)
            .mapToLong(user -> user.getQueriedTransactions().size())
            .sum();
    }

    @Test
    @Transactional
    @SuppressWarnings("unchecked")
    public void unauthenticatedDoesntRememberButAfterAuthenticationRemembers() throws JsonProcessingException {
        // The hash for the single transaction we will be working with
        final String hash = "0xc5f96bf1b54d3314425d2379bd77d7ed4e644f7c6e849a74832028b328d4d798";

        // The endpoint url for requesting that transaction
        final String limeEthTransactionHashesURL = "/lime/eth?transactionHashes=" + hash;

        // Mock the ethereum client: make it return this object when asked for the hash above
        var expectedHashes = new String[]{ hash };

        Transaction expectedTransaction = objectMapper.readValue(
     "    {\n" +
            "      \"hash\": \"" + hash + "\",\n" +
            "      \"status\": 0,\n" +
            "      \"blockHash\": \"0x3ac55cb392661e0d2239267022dc30f32dc4767cdacfd3e342443122b87101d3\",\n" +
            "      \"blockNumber\": 7976382,\n" +
            "      \"from\": \"0x58fa6ab2931b73a22d85617125b936bd3f74e765\",\n" +
            "      \"to\": \"0x302fd86163cb9ad5533b3952dafa3b633a82bc51\",\n" +
            "      \"contractAddress\": null,\n" +
            "      \"logsCount\": 0,\n" +
            "      \"input\": \"0x97da873c0000000000000000000000000000000000000000000000056bc75e2d63100000000000000000000000000000000000000000000000000000000000000000000400000000000000000000000058fa6ab2931b73a22d85617125b936bd3f74e76512d1a55b318c0be714e7ce8bc54a96ac48813cfcb73cbaa0a6e933fa9a35b7bb212c8f9a45c4430a6fa3cb8b67a28403c51e494615df4f826280256a8ddabde630818902818100e4dcd34866228be9255cbd322590b92ded49868321f0535734587348c4cb450d2d68367f686faa4688410662e9f38dc62a742f71d8e81b40a3c444381ee1245024467c8f29f04f0f83059dee234f1d4ab13e536eb5958adf91782ed3495b36fd5db6e76626771d998d6e4c75eceb58e1c783b33920dcd7723fbfbc33ba6d5ff902030100010000000000000000000000000000000000000000\",\n" +
            "      \"value\": 1265249737905771\n" +
            "    }",
            Transaction.class);

        Mockito.when(ethClient.fetchTransactionsFromEthereum(expectedHashes))
            .thenReturn(Map.of(hash, Result.ok(expectedTransaction)));

        // Send the actual request (firstly unauthenticated)
        var transactionResponse = restTemplate.getForEntity(limeEthTransactionHashesURL, Map.class);


        // Verify that our mocked ethereum client has indeed been called with that hash
        Mockito.verify(ethClient).fetchTransactionsFromEthereum(Mockito.eq(expectedHashes));

        // Assert that we've got an OK response with a single transaction with the same hash
        assertEquals(HttpStatus.OK, transactionResponse.getStatusCode());
        String trHash = (String) ((List<Map>) transactionResponse.getBody().get("transactions")).stream().findFirst().get().get("hash");
        assertEquals(hash, trHash, "Expected transaction data mismatched in hash.");

        // Assert the unauthenticated request didn't cause any user's queried transactions to be modified, i.e. we've got no memory yet
        assertEquals(0, countTransactionsSavedToAnyUser(), "Anonymous transaction request must not result in any database entries for user's history.");

        // Authenticate as Alice
        var authResponse = restTemplate.postForObject("/lime/authenticate", new LoginRequest("alice", "alice"), Map.class);
        String jwt = (String) authResponse.get("token");

        // Send the transaction request again, this time authenticated
        HttpHeaders authHeaders = new HttpHeaders();
        authHeaders.set("AUTH_TOKEN", jwt);

        var emptyBodyResponse = restTemplate.exchange(limeEthTransactionHashesURL, HttpMethod.GET, new HttpEntity<>("", authHeaders), Void.class);
        assertEquals(HttpStatus.OK, emptyBodyResponse.getStatusCode());

        // Assert the ethereum client hasn't been used again (i.e. this time the transaction is fetched from database)
        Mockito.verifyNoMoreInteractions(ethClient);

        // Clear ORM cache, force the userRepository to fetch from database again before the next query
        entityManager.clear();

        // Assert we've now remembered a single transaction for some user...
        var count2 = countTransactionsSavedToAnyUser();
        assertEquals(1, count2);

        // ... assert this user is exactly us (Alice)
        var myTransactionsResponse = restTemplate.exchange("/lime/my", HttpMethod.GET, new HttpEntity<>("", authHeaders), Map.class);
        String responseHash = (String) ((List<Map>) myTransactionsResponse.getBody().get("transactions")).stream().findFirst().get().get("hash");
        assertEquals(hash, responseHash, "Expected transaction has from user's history didn't match.");
    }
}
