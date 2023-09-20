package tech.lime.eth.seed;

import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.lang.NonNullApi;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tech.lime.eth.models.User;
import tech.lime.eth.repositories.UserRepository;

import java.util.List;
import java.util.stream.Stream;

@Component
public class DatabaseSeeder implements ApplicationListener<ContextRefreshedEvent> {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Environment env;

    @Override
    @Transactional
    public void onApplicationEvent(@NotNull ContextRefreshedEvent event) {
        String ddlAuto = env.getProperty("spring.jpa.hibernate.ddl-auto");

        if (!List.of("create", "create-drop").contains(ddlAuto)) {
            return;
        }

        List<String> userNames = List.of("alice", "bob", "carol", "dave");
        Stream<User> users =
            userNames.stream().map(username -> new User(username, passwordEncoder.encode(username)));
        userRepository.saveAll(users.toList());
    }
}
