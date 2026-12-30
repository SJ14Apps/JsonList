package com.sj14apps.jsonlist.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.util.ArrayList;
import java.util.regex.PatternSyntaxException;

public class SearchTest {

    private JsonData createSampleData() {
        String json = "{"
                + "\"UserName\": \"Alice\","
                + "\"user_id\": 101,"
                + "\"status\": \"status\","
                + "\"email\": \"alice@example.com\","
                + "\"notes\": \"Testing 123\","
                + "\"matrix\": [[\"inner_val\"], [\"other\"]],"
                + "\"items\": ["
                + "  {\"name\": \"Bob\", \"age\": 25},"
                + "  {\"name\": \"alice\", \"age\": 30}"
                + "]"
                + "}";
        JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
        JsonData data = new JsonData();
        data.setRootNode(JsonFunctions.getJsonObject(obj));
        return data;
    }

    @Test
    public void testCaseInsensitiveDefaultSearch() {
        JsonData data = createSampleData();
        ArrayList<SearchItem> results = JsonFunctions.searchItem(data, "alice");
        assertEquals(3, results.size());
    }

    @Test
    public void testCaseSensitiveSearch() {
        JsonData data = createSampleData();
        data.searchCaseSensitive = true;

        ArrayList<SearchItem> upperResults = JsonFunctions.searchItem(data, "Alice");
        assertEquals(1, upperResults.size());
        assertEquals("UserName: Alice", upperResults.get(0).value);

        ArrayList<SearchItem> lowerResults = JsonFunctions.searchItem(data, "alice");
        assertEquals(2, lowerResults.size());
    }

    @Test
    public void testExactMatchSearch() {
        JsonData data = createSampleData();
        data.searchExactMatch = true;
        data.searchMode = SearchOptions.MODE_VALUE;

        // "Alice" matches both "Alice" and "alice" when case-insensitive
        ArrayList<SearchItem> results = JsonFunctions.searchItem(data, "Alice");
        assertEquals(2, results.size());

        // Partial value must not match in exact mode
        ArrayList<SearchItem> partial = JsonFunctions.searchItem(data, "Ali");
        assertTrue(partial.isEmpty());

        // Exact + case sensitive
        data.searchCaseSensitive = true;
        ArrayList<SearchItem> exactCase = JsonFunctions.searchItem(data, "Alice");
        assertEquals(1, exactCase.size());
        assertEquals("UserName: Alice", exactCase.get(0).value);
    }

    @Test
    public void testKeyAndValueModes() {
        JsonData data = createSampleData();

        data.searchMode = SearchOptions.MODE_KEY;
        ArrayList<SearchItem> keyResults = JsonFunctions.searchItem(data, "name");
        // UserName, items[0].name, items[1].name
        assertEquals(3, keyResults.size());

        data.searchMode = SearchOptions.MODE_VALUE;
        ArrayList<SearchItem> valResults = JsonFunctions.searchItem(data, "name");
        assertTrue(valResults.isEmpty());
    }

    @Test
    public void testNoDuplicateWhenKeyAndValueBothMatch() {
        JsonData data = createSampleData();
        data.searchMode = SearchOptions.MODE_ALL;

        ArrayList<SearchItem> results = JsonFunctions.searchItem(data, "status");
        assertEquals(1, results.size());
        assertEquals("status: status", results.get(0).value);
    }

    @Test
    public void testRegexSearch() {
        JsonData data = createSampleData();
        data.searchRegex = true;
        data.searchMode = SearchOptions.MODE_VALUE;

        // Match digits only
        ArrayList<SearchItem> digitMatches = JsonFunctions.searchItem(data, "^\\d+$");
        assertEquals(3, digitMatches.size()); // 101, 25, 30

        // Match email pattern
        ArrayList<SearchItem> emailMatches = JsonFunctions.searchItem(data, "[a-z]+@example\\.com");
        assertEquals(1, emailMatches.size());
        assertEquals("email: alice@example.com", emailMatches.get(0).value);
    }

    @Test
    public void testRegexWithCaseSensitiveAndExactMatch() {
        JsonData data = createSampleData();
        data.searchRegex = true;
        data.searchExactMatch = true;
        data.searchCaseSensitive = true;
        data.searchMode = SearchOptions.MODE_VALUE;

        ArrayList<SearchItem> exact = JsonFunctions.searchItem(data, "A[a-z]+");
        assertEquals(1, exact.size());
        assertEquals("UserName: Alice", exact.get(0).value);

        // Should not match partial "Alice" inside "alice@example.com"
        ArrayList<SearchItem> noPartial = JsonFunctions.searchItem(data, "example");
        assertTrue(noPartial.isEmpty());
    }

    @Test
    public void testInvalidRegexThrowsPatternSyntaxException() {
        JsonData data = createSampleData();
        data.searchRegex = true;

        try {
            JsonFunctions.searchItem(data, "[unclosed");
            fail("Expected PatternSyntaxException for invalid regex");
        } catch (PatternSyntaxException expected) {
            // expected
        }
    }

    @Test
    public void testSyntheticArrayKeysAreNotMatched() {
        JsonData data = createSampleData();
        data.searchRegex = true;
        data.searchMode = SearchOptions.MODE_KEY;

        ArrayList<SearchItem> bracketMatches = JsonFunctions.searchItem(data, "\\[\\.\\.\\.\\]");
        assertTrue(bracketMatches.isEmpty());
    }

    @Test
    public void testNullSafety() {
        JsonData emptyData = new JsonData();
        assertTrue(JsonFunctions.searchItem(emptyData, "test").isEmpty());
        assertTrue(JsonFunctions.searchItem(null, "test").isEmpty());
        assertTrue(JsonFunctions.searchItem(emptyData, "").isEmpty());
        assertTrue(JsonFunctions.searchItem(emptyData, null).isEmpty());

        JsonNode root = new JsonNode().root().object();
        JsonNode nullValLeaf = new JsonNode();
        nullValLeaf.setKey("empty");
        nullValLeaf.setValue(null);
        nullValLeaf.setParent(root);
        root.children.add(nullValLeaf);
        emptyData.setRootNode(root);

        ArrayList<SearchItem> results = JsonFunctions.searchItem(emptyData, "empty");
        assertEquals(1, results.size());
        assertEquals("empty", results.get(0).value);
    }

    @Test
    public void testArrayRootSearch() {
        JsonArray arr = JsonParser.parseString("[{\"id\": 1, \"tag\": \"alpha\"}, {\"id\": 2, \"tag\": \"beta\"}]").getAsJsonArray();
        JsonData data = new JsonData();
        data.setRootNode(JsonFunctions.getJsonArrayRoot(arr));
        data.searchRegex = true;
        data.searchExactMatch = true;
        data.searchMode = SearchOptions.MODE_VALUE;

        ArrayList<SearchItem> results = JsonFunctions.searchItem(data, "alpha|beta");
        assertEquals(2, results.size());
    }
}
