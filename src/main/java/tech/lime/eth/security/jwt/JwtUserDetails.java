package tech.lime.eth.security.jwt;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

public class JwtUserDetails extends User {
    public JwtUserDetails(String username, String password,
                          Collection<? extends GrantedAuthority> authorities) {
        super(username, password, authorities);
    }

    public static JwtUserDetails build(tech.lime.eth.models.User user) {
        return new JwtUserDetails(user.getUsername(), user.getPassword(), Collections.emptyList());
    }
}
