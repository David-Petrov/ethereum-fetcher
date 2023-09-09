package tech.lime.eth.services;

import tech.lime.eth.monads.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.web3j.protocol.Web3j;
import tech.lime.eth.models.Transaction;
import org.web3j.protocol.core.methods.response.TransactionReceipt;
import org.web3j.protocol.http.HttpService;
import tech.lime.eth.repositories.TransactionRepository;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
public class DefaultTransactionService implements TransactionService {

    private final TransactionRepository repository;
    private final Web3j web3jClient;

    @Autowired
    protected DefaultTransactionService(@Value("${eth.fetcher.node.url}") String nodeUrl, TransactionRepository repository) {
        this.repository = repository;
        this.web3jClient = Web3j.build(new HttpService(nodeUrl));
    }

    public List<Transaction> getAllFromDatabase() {
        return StreamSupport.stream(repository.findAll().spliterator(), false).toList();
    }

    public Map<String, Result<Transaction, Throwable>> lookupAndFetchIfMissing(String[] hashes) {
        var cachedTransactions = StreamSupport
            .stream(repository.findAllById(List.of(hashes)).spliterator(), false)
            .collect(Collectors.toCollection(HashSet::new));

        var cachedTransactionsHashes = cachedTransactions.stream().map(Transaction::getHash).collect(Collectors.toSet());

        var uncachedTransactionsHashes = Arrays.stream(hashes).filter(tr -> !cachedTransactionsHashes.contains(tr));
        var fetchedTransactions = fetchFromEthereum(uncachedTransactionsHashes.toArray(String[]::new));

        // persist to database
        repository.saveAll(
            fetchedTransactions.values().stream()
                .filter(Result::isOk)
                .map(Result::unwrap)
                .collect(Collectors.toSet())
        );

        var cachedTransactionsMap = cachedTransactions.stream().collect(Collectors.toMap(
            Transaction::getHash,
            Result::ok
        ));

        cachedTransactionsMap.putAll(fetchedTransactions);

        return cachedTransactionsMap;
    }

    public Map<String, Result<Transaction, Throwable>> fetchFromEthereum(String[] hashes) {
        var futureResults = Arrays.stream(hashes).collect(Collectors.toMap(
            Function.identity(),
            hash ->
                this.fetchTransactionAsync(hash)
                    .thenComposeAsync(trResult ->
                        trResult.elim(
                            // if we've successfully received an ethereum transaction...
                            transaction ->
                                // ... we attempt to fetch the receipt for that transaction...
                                this.fetchTransactionReceiptAsync(transaction.getHash())
                                    // ... and then map the result ...
                                    .thenApply(receiptResult ->
                                        // ... to potentially parse our combined transaction.
                                        receiptResult.map(receipt -> Transaction.fromWeb3jTransactionAndReceipt(transaction, receipt))
                                    ),
                            // otherwise, if we've failed to fetch the transaction, don't even bother with receipts - return early
                            err -> CompletableFuture.completedFuture(Result.<Transaction, Throwable>err(err))
                        )
                    )
        ));
//            .toList();

        CompletableFuture
            .allOf(futureResults.values().toArray(CompletableFuture[]::new))
            .join();

        return futureResults.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().join()));

//        return futureResults.stream().map(CompletableFuture::join).toList();
    }

    @SuppressWarnings("unchecked") //Safety: type inference was too weak to deduce what's going on inside this method chain, so I had to manually instruct it
    private CompletableFuture<Result<org.web3j.protocol.core.methods.response.Transaction, Throwable>> fetchTransactionAsync(String hash) {
        return web3jClient.ethGetTransactionByHash(hash)
            .sendAsync()
            .thenApply(ethTransaction ->
                (Result<org.web3j.protocol.core.methods.response.Transaction, Throwable>) (ethTransaction.hasError()
                    ? Result.err(new RuntimeException(ethTransaction.getError().getMessage()))
                    : Result.ok(ethTransaction.getResult())))
            .exceptionally(Result::err);
    }

    @SuppressWarnings("unchecked")
    private CompletableFuture<Result<TransactionReceipt, Throwable>> fetchTransactionReceiptAsync(String hash) {
        return web3jClient.ethGetTransactionReceipt(hash)
            .sendAsync()
            .thenApply(ethTransactionReceipt ->
                (Result<TransactionReceipt, Throwable>) (ethTransactionReceipt.hasError()
                    ? Result.err(new RuntimeException(ethTransactionReceipt.getError().getMessage()))
                    : Result.ok(ethTransactionReceipt.getResult())))
            .exceptionally(Result::err);
    }

    @Deprecated
    private List<Result<org.web3j.protocol.core.methods.response.Transaction, Throwable>> fetchTransactions(String[] hashes) {
        var responses =
            Arrays.stream(hashes)
                .map(this::fetchTransactionAsync)
                .toList();

        CompletableFuture
            .allOf(responses.toArray(CompletableFuture[]::new))
            .join();

        return responses.stream().map(CompletableFuture::join).toList();
    }

    @Deprecated
    private List<Result<TransactionReceipt, Throwable>> fetchTransactionReceipts(String[] hashes) {
        List<CompletableFuture<Result<TransactionReceipt, Throwable>>> responses =
            Arrays.stream(hashes)
                .map(this::fetchTransactionReceiptAsync)
                .toList();

        CompletableFuture.allOf(responses.toArray(CompletableFuture[]::new)).join();

        return responses.stream().map(CompletableFuture::join).toList();
    }
}

