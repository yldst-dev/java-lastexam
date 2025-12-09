package app.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * 간단한 로컬 캐시. properties 파일로 직렬화.
 */
public class TitleLocalCache {
    private final Path cacheFile;
    private final Map<String, String> map = new HashMap<>();
    private boolean dirty = false;

    public TitleLocalCache(Path cacheFile) {
        this.cacheFile = cacheFile;
        load();
    }

    public String get(String key) {
        return map.get(key);
    }

    public void put(String key, String value) {
        map.put(key, value);
        dirty = true;
    }

    public void saveQuietly() {
        if (!dirty) return;
        try {
            save();
            dirty = false;
        } catch (IOException ignored) { }
    }

    private void load() {
        if (!Files.exists(cacheFile)) return;
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(cacheFile)) {
            props.load(in);
            for (String name : props.stringPropertyNames()) {
                map.put(name, props.getProperty(name));
            }
        } catch (IOException ignored) { }
    }

    private void save() throws IOException {
        Properties props = new Properties();
        props.putAll(map);
        if (!Files.exists(cacheFile.getParent())) {
            Files.createDirectories(cacheFile.getParent());
        }
        try (OutputStream out = Files.newOutputStream(cacheFile)) {
            props.store(out, "title ko cache");
        }
    }
}
