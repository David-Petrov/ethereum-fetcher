package tech.lime.eth.security;


import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.junit4.SpringRunner;
import tech.lime.eth.security.jwt.JwtUtils;
import tech.lime.eth.security.requests.LoginRequest;

import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class JwtAuthTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JwtUtils jwtUtils;

    @Value("${eth.fetcher.auth.jwt.header}")
    private String JWT_HEADER_NAME;

    @Test
    public void testCorrectJWTisGenerated() {
        String username = "alice";
        String password = "alice";

        var authResponse = restTemplate.postForObject("/lime/authenticate", new LoginRequest(username, password), Map.class);
        String jwt = (String) authResponse.get("token");

        assertTrue(jwtUtils.validateJwtToken(jwt), "Valid JWT expected after authentication.");
        assertEquals(username, jwtUtils.getUsernameFromJwt(jwt), "Incorrect username received from JWT.");
    }

    @Test
    public void testValidJWTRecognized() {
        String username = "bob";
        String password = "bob";

        var authResponse = restTemplate.postForObject("/lime/authenticate", new LoginRequest(username, password), Map.class);
        String jwt = (String) authResponse.get("token");

        HttpHeaders authHeaders = new HttpHeaders();
        authHeaders.set(JWT_HEADER_NAME, jwt);

        var myTransactionsResponse = restTemplate.exchange("/lime/my", HttpMethod.GET, new HttpEntity<>("", authHeaders), Map.class);

        assertEquals(HttpStatus.OK, myTransactionsResponse.getStatusCode(), "Get request to /lime/my with valid JWT should be accepted.");
    }

    @Test
    public void testInvalidJWTRejected() {
        String jwt = "randomGibberish";

        HttpHeaders authHeaders = new HttpHeaders();
        authHeaders.set(JWT_HEADER_NAME, jwt);

        var myTransactionsResponse = restTemplate.exchange("/lime/my", HttpMethod.GET, new HttpEntity<>("", authHeaders), Map.class);

        assertEquals(HttpStatus.UNAUTHORIZED, myTransactionsResponse.getStatusCode(), "Get request to /lime/my with invalid JWT should be rejected.");
    }


    @Test
    public void getRequestLimeMyWithoutJWT_shouldFailWith401Unauthorized() {
        ResponseEntity<String> response = restTemplate.getForEntity("/lime/my", String.class);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }
}
