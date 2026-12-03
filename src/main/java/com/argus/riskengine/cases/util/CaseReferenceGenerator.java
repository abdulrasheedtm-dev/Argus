package com.argus.riskengine.cases.util;


import java.util.UUID;

public final class CaseReferenceGenerator {
    private static final String PREFIX = "ARG-";

    private CaseReferenceGenerator() {
    }

    public static String generate() {
        String id = UUID.randomUUID()
                        .toString();
        return PREFIX + id;
    }
}
