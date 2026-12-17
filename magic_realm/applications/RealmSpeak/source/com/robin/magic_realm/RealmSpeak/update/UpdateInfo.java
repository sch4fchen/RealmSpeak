package com.robin.magic_realm.RealmSpeak.update;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UpdateInfo {
	public final String tag;
	public final String downloadUrl;
	public final String releasePageUrl;
	public final String releaseNotes;

	public UpdateInfo(String tag, String downloadUrl, String releasePageUrl, String releaseNotes) {
		this.tag = tag;
		this.downloadUrl = downloadUrl;
		this.releasePageUrl = releasePageUrl;
		this.releaseNotes = releaseNotes;
	}

	private static final Pattern TAG_PATTERN = Pattern.compile("(\\d+)(?:-([^.]+)\\.(\\d+))?");

	/** True if latestTag is strictly newer than currentTag (or currentTag is null/empty). */
	static boolean isNewer(String latestTag, String currentTag) {
		if (currentTag == null || currentTag.trim().isEmpty()) return true;
		int[] latest = parseTag(latestTag);
		int[] current = parseTag(currentTag);
		if (latest[0] != current[0]) return latest[0] > current[0];
		return latest[1] > current[1];
	}

	/**
	 * Returns [baseVersion, buildNumber] where buildNumber is -1 for bare base tags
	 * and 0+ for qualified tags (e.g. "RealmSpeak1263-inigone.3" -> [1263, 3]).
	 */
	static int[] parseTag(String tag) {
		String normalized = tag.trim().replaceFirst("^\\D+", "");
		Matcher m = TAG_PATTERN.matcher(normalized);
		if (!m.find()) return new int[]{0, -1};
		int base = Integer.parseInt(m.group(1));
		if (m.group(3) == null) return new int[]{base, -1};
		int build = Integer.parseInt(m.group(3));
		return new int[]{base, build};
	}
}
