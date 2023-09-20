package tech.lime.eth.security.jwt;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Component
public class JwtUtils {
    private static final SignatureAlgorithm SIGNATURE_ALGORITHM = SignatureAlgorithm.HS256;

    private final String jwtSecret;
    private final int jwtExpirationMs;

    @Autowired
    private JwtUtils(
        @Value("${eth.fetcher.auth.jwt.lifetime.seconds}") int jwtExpirationSeconds,
        @Value("${eth.fetcher.auth.jwt.secret}") String jwtSecret
    ) {
        this.jwtExpirationMs = jwtExpirationSeconds * 1000;
        this.jwtSecret = jwtSecret;
    }

    public String generateJwtToken(Authentication auth) {
        JwtUserDetails userPrincipal = (JwtUserDetails) auth.getPrincipal();

        return Jwts.builder()
            .setSubject(userPrincipal.getUsername())
            .setIssuedAt(new Date())
            .setExpiration(new Date(new Date().getTime() + jwtExpirationMs))
            .signWith(this.key(), SIGNATURE_ALGORITHM)
            .compact();
    }

    private Key key() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
    }

    public String getUsernameFromJwt(String token) {
        return Jwts.parserBuilder().setSigningKey(key()).build()
            .parseClaimsJws(token).getBody().getSubject();
    }

    public boolean validateJwtToken(String authToken) {
        try {
            Jwts.parserBuilder().setSigningKey(key()).build().parse(authToken);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }
}
