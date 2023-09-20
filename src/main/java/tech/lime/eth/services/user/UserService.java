package tech.lime.eth.services.user;

import tech.lime.eth.models.Transaction;

import java.util.Optional;
import java.util.Set;

public interface UserService {
    Optional<Set<Transaction>> getTransactionsForUser(String username);
}
