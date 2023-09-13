package tech.lime.eth.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.web3j.rlp.RlpDecoder;
import org.web3j.rlp.RlpList;
import org.web3j.rlp.RlpString;
import org.web3j.utils.Numeric;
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

    @GetMapping("/eth/{rlpHex}")
    public Map<String, Object> getTransactionsByRLP(@PathVariable("rlpHex") String rlpHex) {
        // TODO: add a more comprehensive HTTP response code for the case an invalid rlpHex is given
        // for now, the exceptions thrown here get handled by the global exception handler as an internal server error
        byte[] transactionHashes = Numeric.hexStringToByteArray(rlpHex);
        RlpList decodedHashes = (RlpList) RlpDecoder.decode(transactionHashes).getValues().get(0);
        String[] hashes = decodedHashes.getValues().stream().map(rlpHash -> ((RlpString) rlpHash).getBytes()).map(String::new).toArray(String[]::new);

        return this.getTransactionsByHashes(hashes);
    }

    @GetMapping("/my")
    public String hello() {
        return "Hello"; // TODO: we've left here, testing our policies and security. Don't forget to seed the DB
    }

    @PostMapping("/authenticate")


}
