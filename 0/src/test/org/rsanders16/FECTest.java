package org.rsanders16;

import org.junit.Assert;
import org.junit.Test;

public class FECTest {
    @Test
    public void test() {
        final String plainText = "Hello World!";
        final FEC.TestResponse response = FEC.test(plainText);

        Assert.assertArrayEquals(new int[]{0, 1, 2, 3}, response.receivedIndex());
        Assert.assertEquals(plainText, response.decryptedString());
    }
}
