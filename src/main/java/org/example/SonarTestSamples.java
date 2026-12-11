package org.example;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Intentional SonarQube test samples covering bugs, code smells, and security hotspots.
 * Not wired into the application runtime so build and tests remain green.
 */
public class SonarTestSamples {

    // TODO: Remove sample class after SonarQube testing (java:S1135).
    // FIXME: Intentional marker for SonarQube (java:S1134).

    // Hardcoded credential smell / hotspot (java:S2068).
    private static final String DEMO_PASSWORD = "demo-sonar-test-password";

    // Unused private field (java:S1068).
    private int unusedCounter = 0;

    // Duplicate string literals (java:S1192).
    public String repeatedLiterals(int mode) {
        String a = "sonar-duplicated-literal-sample";
        String b = "sonar-duplicated-literal-sample";
        String c = "sonar-duplicated-literal-sample";
        if (mode == 1) {
            return a;
        }
        if (mode == 2) {
            return b;
        }
        return c;
    }

    // Bug: comparing strings with == instead of equals (java:S4973),
    // always-true branch (java:S2589), and return value ignored (java:S2201).
    public boolean stringAndValueBugs(String left, String right) {
        String text = "sample";
        text.trim();

        boolean alwaysTrue = true;
        if (alwaysTrue) {
            System.out.println("Testing SonarQube console output rule"); // java:S106
        }

        return left == right;
    }

    // Bug: possible NullPointerException dereference (java:S2259)
    // and BigDecimal created from double (java:S2111).
    public BigDecimal nullAndPrecisionBugs(String input) {
        if (input == null) {
            System.out.println("Input was null");
        }
        int len = input.length();
        if (len < 0) {
            return null;
        }
        return new BigDecimal(0.1);
    }

    // Code smells: unused parameter (java:S1172), unused local (java:S1481),
    // dead store (java:S1854), and generic RuntimeException (java:S112).
    public int smellCollection(String unusedParam, int value) {
        int unusedLocal = 42;
        int result = 10;
        result = value * 2;
        if (result < 0) {
            throw new RuntimeException("Negative value is not allowed");
        }
        return result;
    }

    // Code smell: return null instead of empty collection (java:S1168).
    public List<String> nullableList(boolean empty) {
        if (empty) {
            return null;
        }
        return Collections.singletonList(DEMO_PASSWORD);
    }

    // Security hotspots: weak PRNG java.util.Random (java:S2245) and weak MD5 hash (java:S4790).
    public String weakSecurityHelpers(String input) {
        int tokenSuffix = new Random().nextInt(1000);
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest((input + tokenSuffix).getBytes());
            return Integer.toHexString(digest.length);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    // Code smell: high cognitive complexity (java:S3776) and collapsible if (java:S1066).
    public int complexMethod(int a, int b, boolean flag1, boolean flag2, boolean flag3) {
        int total = 0;
        if (a > 0) {
            if (b > 0) {
                for (int i = 0; i < a; i++) {
                    if (flag1) {
                        if (flag2) {
                            total += (flag3 ? 2 : 1);
                        } else if (i % 2 == 0) {
                            total += 3;
                        }
                    } else {
                        if (b > i) {
                            total -= 1;
                        }
                    }
                }
            }
        }
        return total;
    }

    // Code smell: empty method body (java:S1186).
    public void emptyMethod() {
    }

    // Code smell: unused private method (java:S1144).
    private String neverCalledHelper() {
        return "unused";
    }
}
