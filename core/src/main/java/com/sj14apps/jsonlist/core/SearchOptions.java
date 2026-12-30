package com.sj14apps.jsonlist.core;

import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class SearchOptions {
    public static final int MODE_ALL = 0;
    public static final int MODE_KEY = 1;
    public static final int MODE_VALUE = 2;

    public final int searchMode;
    public final boolean caseSensitive;
    public final boolean exactMatch;
    public final boolean regex;

    public SearchOptions(int searchMode, boolean caseSensitive, boolean exactMatch, boolean regex) {
        this.searchMode = searchMode;
        this.caseSensitive = caseSensitive;
        this.exactMatch = exactMatch;
        this.regex = regex;
    }

    public static SearchOptions fromJsonData(JsonData data) {
        if (data == null) {
            return new SearchOptions(MODE_ALL, false, false, false);
        }
        return new SearchOptions(
                data.searchMode,
                data.searchCaseSensitive,
                data.searchExactMatch,
                data.searchRegex
        );
    }

    public boolean searchKeys() {
        return searchMode != MODE_VALUE;
    }

    public boolean searchValues() {
        return searchMode != MODE_KEY;
    }

    public Matcher createMatcher(String query) throws PatternSyntaxException {
        if (regex) {
            int flags = caseSensitive ? 0 : (Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
            Pattern pattern = Pattern.compile(query, flags);
            return target -> target != null && (exactMatch
                    ? pattern.matcher(target).matches()
                    : pattern.matcher(target).find());
        }

        if (exactMatch) {
            return target -> target != null && (caseSensitive
                    ? target.equals(query)
                    : target.equalsIgnoreCase(query));
        }

        if (caseSensitive) {
            return target -> target != null && target.contains(query);
        }

        String lowerQuery = query.toLowerCase(Locale.ROOT);
        return target -> target != null && target.toLowerCase(Locale.ROOT).contains(lowerQuery);
    }

    public interface Matcher {
        boolean matches(String target);
    }
}
