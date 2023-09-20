package tech.lime.eth.services.transaction;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import tech.lime.eth.models.User;
import tech.lime.eth.monads.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tech.lime.eth.models.Transaction;
import tech.lime.eth.repositories.TransactionRepository;
import tech.lime.eth.repositories.UserRepository;
import tech.lime.eth.services.ethereum.client.EthereumClient;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
public class DefaultTransactionService implements TransactionService {
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final EthereumClient web3jClient;

    @Autowired
    protected DefaultTransactionService(EthereumClient web3jClient, TransactionRepository transactionRepository, UserRepository userRepository) {
        this.web3jClient = web3jClient;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    public List<Transaction> getAllFromDatabase() {
        return StreamSupport.stream(transactionRepository.findAll().spliterator(), false).toList();
    }

    @Transactional
    public Map<String, Result<Transaction, Throwable>> lookupAndFetchIfMissing(String[] hashes) {
        var cachedTransactions = StreamSupport
            .stream(transactionRepository.findAllById(List.of(hashes)).spliterator(), false)
            .collect(Collectors.toCollection(HashSet::new));

        var cachedTransactionsHashes = cachedTransactions.stream().map(Transaction::getHash).collect(Collectors.toSet());

        var allTransactionsMap = cachedTransactions.stream().collect(Collectors.toMap(
            Transaction::getHash,
            Result::ok
        ));

        // If we've got anything left to fetch, which wasn't cached
        var hashesToFetch = Arrays.stream(hashes).filter(hash -> !cachedTransactionsHashes.contains(hash)).toArray(String[]::new);
        if (hashesToFetch.length > 0) {
            var fetchedTransactions = web3jClient.fetchTransactionsFromEthereum(hashesToFetch);

            // persist newly fetched transactions to database
            transactionRepository.saveAll(
                fetchedTransactions.values().stream()
                    .filter(Result::isOk)
                    .map(Result::unwrap)
                    .collect(Collectors.toSet())
            );

            allTransactionsMap.putAll(fetchedTransactions);
        }

        // If we've got an authenticated user, persist his interest in those transactions
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof AnonymousAuthenticationToken)) {
            var principal = auth.getPrincipal();
            User user = userRepository.findByUsername(((UserDetails) principal).getUsername()).get();
            user.getQueriedTransactions().addAll(
                allTransactionsMap.values().stream()
                    .filter(Result::isOk)
                    .map(Result::unwrap)
                    .collect(Collectors.toSet()));
            userRepository.save(user);
        }

        return allTransactionsMap;
    }
}

