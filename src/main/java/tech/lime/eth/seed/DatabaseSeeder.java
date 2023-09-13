package tech.lime.eth.seed;

import jakarta.annotation.PostConstruct;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tech.lime.eth.models.User;
import tech.lime.eth.repositories.UserRepository;

import java.util.List;
import java.util.stream.Stream;

@Component
public class DatabaseSeeder {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PostConstruct
    @Transactional
    public void seedData() {
        List<String> userNames = List.of("alice", "bob", "carol", "dave");
        Stream<User> users = userNames.stream().map(username -> new User(username, passwordEncoder.encode(username)));
        userRepository.saveAll(users.toList());
//        User alice = new User("alice", passwordEncoder.encode("alice"));
//        userRepository.save(alice);
    }
}
