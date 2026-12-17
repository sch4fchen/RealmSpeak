package com.robin.magic_realm.RealmSpeak.update;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Checks for updates via a simple key=value manifest file hosted at a stable URL.
 *
 * The manifest URL never changes; the maintainer updates its content on each release.
 * This allows recipients to configure the updater once and receive all future updates
 * automatically, without changing any local configuration.
 *
 * Manifest format (plain text):
 * <pre>
 *   # comments start with #
 *   version=1267
 *   url=https://example.com/RealmSpeak1267.zip
 *   notes=Optional release notes
 *   page_url=https://example.com/release-page  (optional)
 * </pre>
 *
 * Required keys: version, url. Optional: notes, page_url.
 */
public class ManifestUpdateSource implements UpdateSource {

	private final String manifestUrl;

	public ManifestUpdateSource(String manifestUrl) {
		this.manifestUrl = manifestUrl;
	}

	@Override
	public String getSourceName() {
		try {
			return new URL(manifestUrl).getHost();
		} catch (Exception e) {
			return "manifest";
		}
	}

	@Override
	public Optional<UpdateInfo> checkForUpdate(String currentTag) throws IOException {
		String content = fetchManifest();
		String version = parseKey(content, "version");
		String url = parseKey(content, "url");
		if (version == null || url == null) {
			throw new IOException("Manifest is missing required 'version' or 'url' field");
		}
		if (!UpdateInfo.isNewer(version, currentTag)) {
			return Optional.empty();
		}
		String notes = parseKey(content, "notes");
		String pageUrl = parseKey(content, "page_url");
		return Optional.of(new UpdateInfo(version, url, pageUrl, notes == null ? "" : notes));
	}

	private String fetchManifest() throws IOException {
		String location = manifestUrl;
		HttpURLConnection conn = null;
		for (int redirects = 0; redirects < 5; redirects++) {
			conn = (HttpURLConnection) new URL(location).openConnection();
			conn.setConnectTimeout(10_000);
			conn.setReadTimeout(15_000);
			conn.setRequestProperty("User-Agent", "RealmSpeak-Updater");
			conn.setInstanceFollowRedirects(false);
			int status = conn.getResponseCode();
			if (status == HttpURLConnection.HTTP_MOVED_TEMP
					|| status == HttpURLConnection.HTTP_MOVED_PERM
					|| status == 307 || status == 308) {
				location = conn.getHeaderField("Location");
				conn.disconnect();
				continue;
			}
			if (status != 200) throw new IOException("Manifest fetch failed: HTTP " + status);
			break;
		}
		try (InputStream in = conn.getInputStream();
			 ByteArrayOutputStream buf = new ByteArrayOutputStream()) {
			byte[] chunk = new byte[4096];
			int n;
			while ((n = in.read(chunk)) != -1) buf.write(chunk, 0, n);
			return buf.toString(StandardCharsets.UTF_8);
		} finally {
			conn.disconnect();
		}
	}

	/** Returns the value for the given key, or null if the key is absent. */
	private static String parseKey(String content, String key) {
		for (String line : content.split("\\r?\\n")) {
			line = line.trim();
			if (line.startsWith("#") || line.isEmpty()) continue;
			int eq = line.indexOf('=');
			if (eq < 0) continue;
			if (line.substring(0, eq).trim().equals(key)) {
				return line.substring(eq + 1).trim();
			}
		}
		return null;
	}
}
