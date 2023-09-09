package tech.lime.eth.services;

import tech.lime.eth.models.Transaction;
import tech.lime.eth.monads.Result;

import java.util.List;
import java.util.Map;

public interface TransactionService {
    Map<String, Result<Transaction, Throwable>> fetchFromEthereum(String[] hashes);

    Map<String, Result<Transaction, Throwable>> lookupAndFetchIfMissing(String[] hashes);

    List<Transaction> getAllFromDatabase();
}
