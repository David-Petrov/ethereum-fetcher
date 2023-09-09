package tech.lime.eth.models;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.annotation.Nullable;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.web3j.protocol.core.methods.response.TransactionReceipt;

import java.math.BigInteger;
import java.util.Objects;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "transactions")
public class Transaction {
    @Id
    private String hash;
    @NonNull
    @JsonFormat(shape = JsonFormat.Shape.NUMBER)
    private Boolean status;
    @NonNull
    private String blockHash;
    @NonNull
    private BigInteger blockNumber;
    @NonNull
    private String from;
    @Nullable
    private String to;
    @Nullable
    private String contractAddress;
    @NonNull
    private Integer logsCount;
    @Lob
    @NonNull
    private String input;
    @NonNull
    private BigInteger value;

    //dirty boilerplate
    public Transaction(@NonNull String hash, @NonNull Boolean status, @NonNull String blockHash,
                       @NonNull BigInteger blockNumber, @NonNull String from, @Nullable String to,
                       @Nullable String contractAddress, @NonNull Integer logsCount, @NonNull String input,
                       @NonNull BigInteger value) {
        this.hash = hash;
        this.status = status;
        this.blockHash = blockHash;
        this.blockNumber = blockNumber;
        this.from = from;
        this.to = to;
        this.contractAddress = contractAddress;
        this.logsCount = logsCount;
        this.input = input;
        this.value = value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Transaction that = (Transaction) o;
        return Objects.equals(hash, that.hash);
    }

    @Override
    public int hashCode() {
        return Objects.hash(hash);
    }

    public static Transaction fromWeb3jTransactionAndReceipt(org.web3j.protocol.core.methods.response.Transaction transaction, TransactionReceipt receipt) {
        return new Transaction(
            transaction.getHash(),
            receipt.getStatus().substring(2).equals("1"),
            transaction.getBlockHash(),
            transaction.getBlockNumber(),
            transaction.getFrom(),
            transaction.getTo(), //method returns null if contract creation, so np
            receipt.getContractAddress(), //same here
            receipt.getLogs().size(),
            transaction.getInput(),
            transaction.getValue()
        );
    }
}
