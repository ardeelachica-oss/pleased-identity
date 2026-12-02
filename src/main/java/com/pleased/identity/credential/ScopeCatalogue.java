package com.pleased.identity.credential;

import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.Collectors;

public final class ScopeCatalogue {

    public static final Set<String> SUPPORTED = Set.of("ticket.read", "ticket.create", "webhook.manage");

    private ScopeCatalogue() {
    }

    public static SortedSet<String> unsupported(Set<String> requested) {
        if (requested == null) {
            return new TreeSet<>();
        }
        return requested.stream()
                .filter(scope -> !SUPPORTED.contains(scope))
                .collect(Collectors.toCollection(TreeSet::new));
    }
}
