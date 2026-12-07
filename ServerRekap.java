
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.*;

/**
 * Jembatan HTML <-> Java.
 * RekapNilai.java TIDAK diubah: server ini menjalankannya sebagai proses,
 * mengisi input lewat stdin (seolah diketik di terminal), lalu membaca outputnya.
 * Hanya memakai library bawaan JDK (tanpa Maven / library tambahan).
 */
public class ServerRekap {
    static final int PORT = System.getenv("PORT") != null ? Integer.parseInt(System.getenv("PORT")) : 8080;

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        server.createContext("/", ex -> {
            byte[] html = Files.readAllBytes(Paths.get("index.html"));
            kirim(ex, 200, "text/html; charset=UTF-8", html);
        });

        server.createContext("/rekap", ex -> {
            try {
                String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                kirim(ex, 200, "application/json; charset=UTF-8", rekap(parseForm(body)).getBytes(StandardCharsets.UTF_8));
            } catch (Exception e) {
                String msg = String.valueOf(e.getMessage()).replace("\"", "'");
                kirim(ex, 400, "application/json; charset=UTF-8", ("{\"error\":\"" + msg + "\"}").getBytes(StandardCharsets.UTF_8));
            }
        });

        server.start();
        System.out.println("Rekapin jalan di http://localhost:" + PORT + "  (Ctrl+C untuk berhenti)");
    }

    /** Menjalankan RekapNilai, mengirim input lewat stdin, mem-parsing output terminalnya. */
    static String rekap(Map<String, String> f) throws Exception {
        String nama = f.getOrDefault("nama", "").replaceAll("[\\r\\n]", " ").trim();
        if (nama.isEmpty()) throw new Exception("Nama kosong");

        StringBuilder stdin = new StringBuilder(nama).append("\n");
        for (String k : new String[]{"tugas", "kuis", "uts", "uas"}) {
            double v = Double.parseDouble(f.getOrDefault(k, ""));
            if (v < 0 || v > 100) throw new Exception("Nilai " + k + " harus 0-100");
            stdin.append(v).append("\n");
        }

        String java = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
        // user.language=en supaya Scanner.nextDouble membaca titik (80.5), bukan koma (80,5)
        Process p = new ProcessBuilder(java, "-Duser.language=en", "-Duser.country=US", "-cp", ".", "RekapNilai")
                .redirectErrorStream(true).start();
        p.getOutputStream().write(stdin.toString().getBytes(StandardCharsets.UTF_8));
        p.getOutputStream().close();

        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (!p.waitFor(5, TimeUnit.SECONDS)) p.destroyForcibly();

        // --- parsing output terminal ---
        List<String> nilai = new ArrayList<>(), ket = new ArrayList<>();
        String rata = null, predikat = null, status = null, namaOut = nama;
        Matcher m;
        for (String line : out.split("\n")) {
            line = line.trim();
            if ((m = Pattern.compile("^=== Rekap Nilai (.*) ===$").matcher(line)).find()) namaOut = m.group(1);
            else if ((m = Pattern.compile("^(Tugas|Kuis|UTS|UAS)\\s*: ([\\d.]+) \\((\\w+)\\)$").matcher(line)).find()) {
                nilai.add(m.group(2)); ket.add(m.group(3));
            } else if ((m = Pattern.compile("^Rata-rata\\s*: (\\S+)$").matcher(line)).find()) rata = m.group(1);
            else if ((m = Pattern.compile("^Predikat\\s*: (\\w+)$").matcher(line)).find()) predikat = m.group(1);
            else if ((m = Pattern.compile("^Status\\s*: (.+)$").matcher(line)).find()) status = m.group(1);
        }
        if (rata == null || predikat == null || nilai.size() != 4)
            throw new Exception("Output RekapNilai tidak terbaca. Sudah di-compile? (javac RekapNilai.java)");

        return "{\"nama\":\"" + namaOut.replace("\\", "\\\\").replace("\"", "\\\"") + "\","
                + "\"nilai\":[" + String.join(",", nilai) + "],"
                + "\"ket\":[\"" + String.join("\",\"", ket) + "\"],"
                + "\"rata\":" + rata + ",\"predikat\":\"" + predikat + "\",\"status\":\"" + status + "\"}";
    }

    static Map<String, String> parseForm(String body) throws Exception {
        Map<String, String> map = new HashMap<>();
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2)
                map.put(URLDecoder.decode(kv[0], "UTF-8"), URLDecoder.decode(kv[1], "UTF-8"));
        }
        return map;
    }

    static void kirim(HttpExchange ex, int code, String type, byte[] data) throws java.io.IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*"); // agar halaman di Vercel boleh memanggil API ini
        ex.sendResponseHeaders(code, data.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(data); }
    }
}
