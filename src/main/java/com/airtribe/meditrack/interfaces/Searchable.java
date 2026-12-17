package com.airtribe.meditrack.interfaces;

public interface Searchable {

    String getSearchableText();

    default boolean matchesSearch(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String haystack = getSearchableText();
        if (haystack == null || haystack.isBlank()) {
            return false;
        }
        return haystack.toLowerCase().contains(keyword.trim().toLowerCase());
    }
}