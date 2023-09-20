package tech.lime.eth.utils;

import org.web3j.rlp.RlpDecoder;
import org.web3j.rlp.RlpList;
import org.web3j.rlp.RlpString;
import org.web3j.utils.Numeric;

import java.util.List;

public final class RlpUtil {
    public static List<String> decodeFlatListOfStrings(String rlpHex) {
        byte[] transactionHashes = Numeric.hexStringToByteArray(rlpHex);
        RlpList decodedHashes = (RlpList) RlpDecoder.decode(transactionHashes).getValues().get(0);
        return decodedHashes.getValues().stream()
            .map(rlpHash -> (RlpString) rlpHash)
            .map(rlpHashString -> new String(rlpHashString.getBytes()))
            .toList();
    }
}
