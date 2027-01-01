package com.newtube.mobile.ui.playback;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class LocalPlaylistToolsTest {
    @Test
    public void mergeUniqueRemovesDuplicatesAndPreservesOrder() {
        List<String> first = Arrays.asList("v1", "v2", "v3", "v2");
        List<String> second = Arrays.asList("v3", "v4", " ", "", null, "v1", "v5");
        List<String> merged = LocalPlaylistTools.mergeUnique(Arrays.asList(first, second, Collections.emptyList()));
        assertEquals(Arrays.asList("v1", "v2", "v3", "v4", "v5"), merged);
    }
}
