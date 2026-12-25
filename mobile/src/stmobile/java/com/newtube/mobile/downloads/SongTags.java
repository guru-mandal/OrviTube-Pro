package com.newtube.mobile.downloads;

import android.content.Context;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ORVITUNE(issue #711): what a song's file says about itself: artist, album, label, year. YouTube
 * writes all of it in the description of the songs it makes itself ("Provided to YouTube by ...").
 */
public final class SongTags {
    private static final String PROVIDED = "Provided to YouTube by ";
    private static final Pattern YEAR = Pattern.compile("\\b(?:19|20)\\d{2}\\b");

    @Nullable public String title;
    /** The song's artists as credited, one entry each. */
    public final List<String> artists = new ArrayList<>();
    @Nullable public String albumArtist;
    @Nullable public String album;
    @Nullable public String label;
    @Nullable public String copyright;
    @Nullable public String year;
    public int track;

    /** A download's tags parsed from its saved description (best effort). */
    public static SongTags of(Context context, DownloadItem item) {
        String description = item.isAudioOnly() ? DownloadDescription.read(context, item.videoId) : null;
        return of(item, description);
    }

    static SongTags of(DownloadItem item, @Nullable String description) {
        SongTags tags = parse(description);
        tags.title = item.title;
        if (tags.artists.isEmpty() && item.author != null && !item.author.isEmpty()) {
            // a song's whole subtitle was once saved as its artist: "Artist • 6.3M plays"
            String author = item.song ? item.author.split(" \u2022 ", 2)[0] : item.author;
            tags.artists.add(author.replaceFirst(" - Topic$", ""));
        }
        if (tags.album != null && tags.albumArtist == null && !tags.artists.isEmpty()) {
            tags.albumArtist = tags.artists.get(0);
        }
        return tags;
    }

    /** "Queen, David Bowie", or null. */
    @Nullable
    public String artist() {
        return artists.isEmpty() ? null : String.join(", ", artists);
    }

    /**
     * Reads "Provided to YouTube by Label", "Song · Artist · Artist", "Album", "℗ 2020 Label",
     * "Released on: 2020-01-31", a blank line between each. Empty for any other description.
     */
    static SongTags parse(@Nullable String description) {
        SongTags tags = new SongTags();
        if (description == null || !description.trim().startsWith(PROVIDED)) return tags;
        List<String> lines = new ArrayList<>();
        for (String line : description.split("\\r?\\n")) if (!line.trim().isEmpty()) lines.add(line.trim());
        tags.label = lines.get(0).substring(PROVIDED.length()).trim();
        if (lines.size() > 1) {
            String[] parts = lines.get(1).split(" \u00b7 ");
            for (int i = 1; i < parts.length; i++) if (!parts[i].trim().isEmpty()) tags.artists.add(parts[i].trim());
        }
        if (lines.size() > 2 && !lines.get(2).startsWith("\u2117") && !lines.get(2).startsWith("Released on:")
                && !lines.get(2).startsWith("Auto-generated")) {
            tags.album = lines.get(2);
        }
        for (String line : lines) {
            boolean rights = line.startsWith("\u2117");
            if (rights && tags.copyright == null) tags.copyright = line;
            if (!rights && !line.startsWith("Released on:")) continue;
            Matcher year = YEAR.matcher(line);
            if (year.find()) tags.year = year.group(); // the release date comes after the rights line and wins
        }
        return tags;
    }
}
