package tech.lime.eth;

import com.github.javafaker.Faker;
import tech.lime.eth.models.Transaction;

import java.math.BigInteger;

public class FakerUtils {
    private static final Faker faker = new Faker();

    // A lazy fake for an empty (but valid!) transaction with the only meaningful data field being its hash
    public static Transaction fakeTransaction(String hash) {
        return new Transaction(
            hash,
            faker.bool().bool(),
            faker.lorem().characters(66),
            BigInteger.ZERO,
            "",
            null,
            null,
            0,
            "",
            BigInteger.ZERO
        );
    }
}
