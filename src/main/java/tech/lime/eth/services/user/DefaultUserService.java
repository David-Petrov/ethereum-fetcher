package tech.lime.eth.services.user;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.lime.eth.models.Transaction;
import tech.lime.eth.models.User;
import tech.lime.eth.repositories.UserRepository;

import java.util.Optional;
import java.util.Set;

@Service
public class DefaultUserService implements UserService {

    private final UserRepository userRepository;

    @Autowired
    protected DefaultUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }


    @Transactional
    public Optional<User> getByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    @Transactional
    public Optional<Set<Transaction>> getTransactionsForUser(String username) {
        return getByUsername(username).map(User::getQueriedTransactions);
    }
}
