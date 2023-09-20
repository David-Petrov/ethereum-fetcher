package tech.lime.eth.services.ethereum.client;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.methods.response.TransactionReceipt;
import org.web3j.protocol.http.HttpService;
import tech.lime.eth.models.Transaction;
import tech.lime.eth.monads.Result;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class Web3jEthereumClient implements EthereumClient {
    private final Web3j web3jClient;

    @Autowired
    protected Web3jEthereumClient(@Value("${eth.fetcher.node.url}") String nodeUrl) {
        this.web3jClient = Web3j.build(new HttpService(nodeUrl));
    }

    public Map<String, Result<Transaction, Throwable>> fetchTransactionsFromEthereum(String[] hashes) {
        var futureResults = Arrays.stream(hashes).collect(Collectors.toMap(
            Function.identity(),
            hash ->
                this.fetchWeb3jTransactionAsync(hash)
                    .thenComposeAsync(trResult ->
                        trResult.elim(
                            // if we've successfully received an ethereum transaction...
                            transaction ->
                                // ... we attempt to fetch the receipt for that transaction...
                                this.fetchWeb3jTransactionReceiptAsync(transaction.getHash())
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

        CompletableFuture
            .allOf(futureResults.values().toArray(CompletableFuture[]::new))
            .join();

        return futureResults.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().join()));
    }

    private CompletableFuture<Result<org.web3j.protocol.core.methods.response.Transaction, Throwable>> fetchWeb3jTransactionAsync(String hash) {
        return web3jClient.ethGetTransactionByHash(hash)
            .sendAsync()
            .thenApply(ethTransaction ->
                ethTransaction
                    .getTransaction()
                    // If a transaction was successfully fetched, return an ok result...
                    .map(Result::ok)
                    // ... otherwise we get an err result
                    .orElseGet(() ->
                        Result.err(new RuntimeException(
                            ethTransaction.hasError()
                                // If the Eth API responded with a meaningful error, preserve the message...
                                ? ethTransaction.getError().getMessage()
                                // ... otherwise, the Eth API simply returned a null answer, indicating no such Transaction exists
                                : "No Ethereum transaction was found for the hash provided.")))
            )
            .exceptionally(Result::err);
    }

    private CompletableFuture<Result<TransactionReceipt, Throwable>> fetchWeb3jTransactionReceiptAsync(String hash) {
        return web3jClient.ethGetTransactionReceipt(hash)
            .sendAsync()
            .thenApply(ethTransactionReceipt ->
                ethTransactionReceipt
                    .getTransactionReceipt()
                    .map(Result::ok)
                    .orElseGet(() ->
                        Result.err(new RuntimeException(
                            ethTransactionReceipt.hasError()
                                ? ethTransactionReceipt.getError().getMessage()
                                : "No Ethereum transaction receipt was found for the hash provided.")))
            )
            .exceptionally(Result::err);
    }

    @Deprecated
    private List<Result<org.web3j.protocol.core.methods.response.Transaction, Throwable>> fetchWeb3jTransactions(String[] hashes) {
        var responses =
            Arrays.stream(hashes)
                .map(this::fetchWeb3jTransactionAsync)
                .toList();

        CompletableFuture
            .allOf(responses.toArray(CompletableFuture[]::new))
            .join();

        return responses.stream().map(CompletableFuture::join).toList();
    }

    @Deprecated
    private List<Result<TransactionReceipt, Throwable>> fetchWeb3jTransactionReceipts(String[] hashes) {
        List<CompletableFuture<Result<TransactionReceipt, Throwable>>> responses =
            Arrays.stream(hashes)
                .map(this::fetchWeb3jTransactionReceiptAsync)
                .toList();

        CompletableFuture.allOf(responses.toArray(CompletableFuture[]::new)).join();

        return responses.stream().map(CompletableFuture::join).toList();
    }
}
