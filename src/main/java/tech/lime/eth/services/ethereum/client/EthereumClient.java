package tech.lime.eth.services.ethereum.client;

import tech.lime.eth.models.Transaction;
import tech.lime.eth.monads.Result;

import java.util.Map;

public interface EthereumClient {
    Map<String, Result<Transaction, Throwable>> fetchTransactionsFromEthereum(String[] hashes);
}
