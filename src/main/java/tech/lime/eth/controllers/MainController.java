package tech.lime.eth.controllers;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tech.lime.eth.monads.Result;
import tech.lime.eth.security.jwt.JwtUtils;
import tech.lime.eth.security.requests.LoginRequest;
import tech.lime.eth.services.transaction.TransactionService;
import tech.lime.eth.services.user.UserService;
import tech.lime.eth.utils.RlpUtil;

import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/lime")
public class MainController {
    private final TransactionService transactionService;
    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;

    @Autowired
    protected MainController(TransactionService transactionService, UserService userService, AuthenticationManager authenticationManager, JwtUtils jwtUtils) {
        this.transactionService = transactionService;
        this.userService = userService;
        this.authenticationManager = authenticationManager;
        this.jwtUtils = jwtUtils;
    }

    @GetMapping("/eth")
    public ResponseEntity<Map<String, Object>> getTransactionsByHashes(@RequestParam(value = "transactionHashes") String[] transactionHashes) {
        var transactionResults = transactionService.lookupAndFetchIfMissing(transactionHashes);
        
        var okTransactions = 
            transactionResults.values().stream()
                .filter(Result::isOk)
                .map(Result::unwrap)
                .toList();
        
        var errTransactions = 
            transactionResults.entrySet().stream()
                .filter(e -> e.getValue().isErr())
                .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    e -> e.getValue().getError().getMessage()));

        return ResponseEntity.ok(Map.ofEntries(
            Map.entry("transactions", okTransactions),
            Map.entry("errors", errTransactions)
        ));
    }

    @GetMapping("/all")
    public ResponseEntity<Map<String, Object>> getAllFromDatabase() {
        return ResponseEntity.ok(Map.ofEntries(
            Map.entry("transactions", transactionService.getAllFromDatabase())
        ));
    }

    @GetMapping("/eth/{rlpHex}")
    public ResponseEntity<Map<String, Object>> getTransactionsByRLP(@PathVariable("rlpHex") String rlpHex) {
        String[] hashes;
        try {
            hashes = RlpUtil.decodeFlatListOfStrings(rlpHex).toArray(String[]::new);
        } catch (Throwable e) {
            return new ResponseEntity<>(
                Map.of("error", "Wrong RLP hex. Expected a flat list of strings (transaction hashes)."),
                HttpStatus.BAD_REQUEST);
        }

        return this.getTransactionsByHashes(hashes);
    }

    @GetMapping("/my")
    public Map<String, Object> getTransactionsForUser(@AuthenticationPrincipal UserDetails userDetails) {
        return Map.of("transactions", userService.getTransactionsForUser(userDetails.getUsername()).get());
    }

    @PostMapping("/authenticate")
    public ResponseEntity<Map<String, Object>> authenticate(@Valid @RequestBody LoginRequest loginRequest) {
        Authentication auth;

        try {
             auth = authenticationManager.authenticate(
                 new UsernamePasswordAuthenticationToken(
                     loginRequest.getUsername(),
                     loginRequest.getPassword()
                 )
             );
        } catch (AuthenticationException e) {
            return new ResponseEntity<>(Map.ofEntries(
                Map.entry("error", String.format("Authentication exception: %s", e.getMessage()))
            ), HttpStatus.UNAUTHORIZED);
        }

        SecurityContextHolder.getContext().setAuthentication(auth);
        String jwt = jwtUtils.generateJwtToken(auth);

        return ResponseEntity.ok(Map.of("token", jwt));
    }


}
