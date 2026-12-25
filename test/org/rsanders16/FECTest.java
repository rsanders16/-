package org.rsanders16;

import com.onionnetworks.fec.FECCode;
import com.onionnetworks.fec.PureCode;
import com.onionnetworks.util.Buffer;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.Test;

import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Arrays;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class FECTest {
    @Test
    public void test() {
        Security.addProvider(new BouncyCastleProvider());
        final KeyGenerator keyGen;
        try {
            keyGen = KeyGenerator.getInstance("AES", "BC");
        } catch (final NoSuchAlgorithmException | NoSuchProviderException e) {
            throw new IllegalStateException(e);
        }
        keyGen.init(256);
        final SecretKey secretKey = keyGen.generateKey();

        final byte[] iv = new byte[12];
        new SecureRandom().nextBytes(iv);
        final GCMParameterSpec gcmSpec = new GCMParameterSpec(128, iv); // 128-bit auth tag

        final Cipher cipher;
        try {
            cipher = Cipher.getInstance("AES/GCM/NoPadding", "BC");
        } catch (final NoSuchAlgorithmException | NoSuchProviderException | NoSuchPaddingException e) {
            throw new IllegalStateException(e);
        }

        try {
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec);
        } catch (final InvalidKeyException | InvalidAlgorithmParameterException e) {
            throw new IllegalStateException(e);
        }

        final String plaintext = "Hello World!"; // 12 bytes

        final byte[] ciphertext;
        try {
            ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
        } catch (final IllegalBlockSizeException | BadPaddingException e) {
            throw new IllegalStateException(e);
        }

        final int k = 4; // 4 source packets
        final int n = 6; // 6 total packets (4 source + 2 parity)
        final int packetSize = ciphertext.length / k; // 3 bytes per packet

        // --- ENCODE ---
        final Buffer[] src = new Buffer[k];
        for (int i = 0; i < k; i++) {
            final byte[] slice = Arrays.copyOfRange(ciphertext, i * packetSize, (i + 1) * packetSize);
            src[i] = new Buffer(slice);
        }

        final Buffer[] encoded = new Buffer[n];
        final int[] encodeIndex = new int[n];
        for (int i = 0; i < n; i++) {
            encoded[i] = new Buffer(new byte[packetSize]);
            encodeIndex[i] = i;
        }

        final FECCode fecCode = new PureCode(k, n);
        // Onion Networks uses a systematic Vandermonde erasure code
        fecCode.encode(src, encoded, encodeIndex);

        // --- SIMULATE PACKET LOSS & DECODE ---
        // We need ANY k (4) packets out of the n (6) encoded packets.
        // Drop source packets 0 ("Hel") and 2 ("Wor"), keeping packets 1, 3, 4 (parity), and 5 (parity).
        final Buffer[] receivedPkts = new Buffer[]{
                encoded[1], // "lo "
                encoded[3], // "ld!"
                encoded[4], // parity 0
                encoded[5]  // parity 1
        };
        final int[] receivedIndex = new int[]{1, 3, 4, 5};

        // Reconstructs missing packets in-place inside receivedPkts
        fecCode.decode(receivedPkts, receivedIndex);

        // --- REASSEMBLE MESSAGE ---
        final ByteBuffer output = ByteBuffer.allocate(k * packetSize);
        for (int i = 0; i < k; i++) {
            output.put(receivedPkts[i].getBytes());
        }

        try {
            cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec);
        } catch (final InvalidKeyException | InvalidAlgorithmParameterException e) {
            throw new IllegalStateException(e);
        }

        try {
            final byte[] decryptedBytes = cipher.doFinal(output.array());

            assertArrayEquals(new int[]{0, 1, 2, 3}, receivedIndex);
            assertEquals("Hello World!", new String(decryptedBytes, StandardCharsets.UTF_8));
        } catch (final IllegalBlockSizeException | BadPaddingException e) {
            throw new IllegalStateException(e);
        }
    }
}
