package org.gradle.wrapper;

import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Minimal portable launcher for Gradle 8.7 when the official wrapper artifact isn't bundled.
 *  Reads the standard gradle-wrapper.properties and securely downloads/unpacks Gradle.
 *  It is a custom bootstrap JAR, not the official Gradle wrapper binary.
 */
public final class GradleWrapperMain {
    private static final String VERSION = "8.7";
    public static void main(String[] args) throws Exception {
        String cwd = System.getProperty("user.dir");
        Path projectRoot = Path.of(cwd).toAbsolutePath().normalize();
        Path propsFile = projectRoot.resolve("gradle/wrapper/gradle-wrapper.properties");
        if (!Files.exists(propsFile)) throw new FileNotFoundException(propsFile.toString());
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(propsFile)) { props.load(in); }
        String url = props.getProperty("distributionUrl", "");
        URI uri = URI.create(url);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || !"services.gradle.org".equalsIgnoreCase(uri.getHost()) ||
            !uri.getPath().endsWith("/gradle-" + VERSION + "-bin.zip"))
            throw new SecurityException("Expected official Gradle 8.7 distribution URL: " + url);
        Path cache = Path.of(System.getProperty("user.home"), ".gradle", "karhutla-bootstrap");
        Path binDir = cache.resolve("gradle-" + VERSION).resolve("bin");
        boolean win = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
        Path bin = binDir.resolve(win ? "gradle.bat" : "gradle");
        if (!Files.exists(bin)) {
            Files.createDirectories(cache);
            Path zip = cache.resolve("gradle-" + VERSION + "-bin.zip");
            if (!Files.exists(zip)) {
                System.out.println("Downloading official Gradle " + VERSION + " from " + url);
                Path tmp = Files.createTempFile(cache, "gradle-", ".zip.part");
                try {
                    HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.ALWAYS)
                        .connectTimeout(Duration.ofSeconds(30)).build();
                    HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofMinutes(10)).GET().build();
                    HttpResponse<Path> result = client.send(request, HttpResponse.BodyHandlers.ofFile(tmp));
                    if (result.statusCode() != 200) throw new IOException("HTTP " + result.statusCode());
                    Files.move(tmp, zip, StandardCopyOption.REPLACE_EXISTING);
                } finally { Files.deleteIfExists(tmp); }
            }
            try (ZipInputStream z = new ZipInputStream(Files.newInputStream(zip))) {
                ZipEntry entry;
                while ((entry = z.getNextEntry()) != null) {
                    Path out = cache.resolve(entry.getName()).normalize();
                    if (!out.startsWith(cache)) throw new IOException("Unsafe ZIP entry: " + entry.getName());
                    if (entry.isDirectory()) Files.createDirectories(out);
                    else {
                        Files.createDirectories(out.getParent());
                        Files.copy(z, out, StandardCopyOption.REPLACE_EXISTING);
                    }
                    z.closeEntry();
                }
            }
            if (!Files.exists(bin)) throw new IOException("Missing Gradle executable after unpacking: " + bin);
            bin.toFile().setExecutable(true);
        }
        List<String> command = new ArrayList<>();
        if (win) { command.add("cmd.exe");command.add("/c"); }
        command.add(bin.toAbsolutePath().toString());
        command.addAll(Arrays.asList(args));
        Process process = new ProcessBuilder(command).directory(projectRoot.toFile()).inheritIO().start();
        System.exit(process.waitFor());
    }
}
