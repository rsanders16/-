package org.rsanders16;

import junitparams.JUnitParamsRunner;
import junitparams.Parameters;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;

@RunWith(JUnitParamsRunner.class)
public class MainTest {
    private PrintStream originalOut;
    private PrintStream originalErr;
    private ByteArrayOutputStream outBuffer;
    private ByteArrayOutputStream errBuffer;

    @Before
    public void setUpStreams() {
        this.originalOut = System.out;
        this.originalErr = System.err;
        this.outBuffer = new ByteArrayOutputStream();
        this.errBuffer = new ByteArrayOutputStream();

        System.setOut(new PrintStream(this.outBuffer, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(this.errBuffer, true, StandardCharsets.UTF_8));
    }

    @After
    public void restoreStreams() {
        System.setOut(this.originalOut);
        System.setErr(this.originalErr);
    }

    @Test
    @Parameters(method = "mainParams")
    public void testMain(
            final String[] args,
            final String[] expectedOut,
            final String[] expectedErr) {
        Main.main(args);

        assertTokens(expectedOut, this.outBuffer);
        assertTokens(expectedErr, this.errBuffer);
    }

    private static void assertTokens(final String[] expectedArray, final ByteArrayOutputStream buffer) {
        final String actual = buffer.toString(StandardCharsets.UTF_8);

        final StringBuilder expected = new StringBuilder();
        for (final String expectedString : expectedArray) {
            expected.append(expectedString);
        }

        assertEquals(expected.toString(), actual);
    }

    @SuppressWarnings("unused")
    private static Object[][] mainParams() {
        return new Object[][]{
                {null, new String[]{"\n"}, new String[]{"\n"}},
                {new String[]{}, new String[]{"\n"}, new String[]{"\n"}},
                {new String[]{"echo"}, new String[]{"\n"}, new String[]{"\n"}},
                {new String[]{"echo", "hello"}, new String[]{"hello", "\n"}, new String[]{"\n"}},
                {new String[]{"echo", "hello", "world"}, new String[]{"hello", " ", "world", "\n"}, new String[]{"\n"}}
        };
    }
}
