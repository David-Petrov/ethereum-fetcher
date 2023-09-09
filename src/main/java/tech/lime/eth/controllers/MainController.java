package tech.lime.eth.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tech.lime.eth.monads.Result;
import tech.lime.eth.services.TransactionService;

import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/lime")
public class MainController {

    private final TransactionService transactionService;

    @Autowired
    protected MainController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping("/eth")
    public Map<String, Object> getTransactionsByHashes(@RequestParam(value = "transactionHashes") String[] transactionHashes) {
        var transactionResults = transactionService.lookupAndFetchIfMissing(transactionHashes);
        var transactions = transactionResults.values().stream().filter(Result::isOk).map(Result::unwrap).toList();
        var errors = transactionResults.entrySet().stream().filter(e -> e.getValue().isErr()).collect(
            Collectors.toMap(Map.Entry::getKey, e -> e.getValue().getError().getMessage()));

        Map<String, Object> response = Map.ofEntries(
            Map.entry("transactions", transactions),
            Map.entry("errors", errors)
        );

        return response;
    }

    @GetMapping("/all")
    public Map<String, Object> getAllFromDatabase() {
        return Map.ofEntries(
            Map.entry("transactions", transactionService.getAllFromDatabase())
        );
    }
}
