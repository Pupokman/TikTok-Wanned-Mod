package app.revanced.extension.tiktok.playback;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URL;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import javax.net.ssl.HttpsURLConnection;

public final class MediaDns {
    private MediaDns() {}

    public static final String[] IDS = {"system", "yandex", "quad9", "quad9ecs", "nextdns",
            "adguard", "adguardplain", "mullvad", "cloudflare", "google"};

    static String endpoint(String id, String profile) {
        switch (id) {
            case "yandex": return "https://common.dot.dns.yandex.net/dns-query";
            case "quad9": return "https://dns.quad9.net/dns-query";
            case "quad9ecs": return "https://dns11.quad9.net/dns-query";
            case "nextdns": return profile.matches("[0-9a-f]{6}") ? "https://dns.nextdns.io/" + profile : null;
            case "adguard": return "https://dns.adguard-dns.com/dns-query";
            case "adguardplain": return "https://unfiltered.adguard-dns.com/dns-query";
            case "mullvad": return "https://dns.mullvad.net/dns-query";
            case "cloudflare": return "https://cloudflare-dns.com/dns-query";
            case "google": return "https://dns.google/dns-query";
            default: return null;
        }
    }

    // A records only. Leave IPv6-only networks and explicit Network lookups to Android.
    static byte[] question(String host) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(0x100);
        out.writeShort(1);
        out.write(new byte[6]);
        for (String label : host.split("[.]")) {
            if (label.isEmpty() || label.length() > 63) throw new IOException();
            out.writeByte(label.length());
            out.writeBytes(label);
        }
        out.writeByte(0);
        out.writeShort(1);
        out.writeShort(1);
        return bytes.toByteArray();
    }

    private static int u16(byte[] b, int pos) throws IOException {
        if (pos + 2 > b.length) throw new IOException();
        return ((b[pos] & 255) << 8) | (b[pos + 1] & 255);
    }

    private static String name(byte[] b, int[] offset) throws IOException {
        int p = offset[0], next = -1;
        StringBuilder result = new StringBuilder();
        for (int steps = 0; steps < 128 && p < b.length; steps++) {
            int len = b[p++] & 255;
            if (len == 0) {
                offset[0] = next < 0 ? p : next;
                return result.toString();
            }
            if ((len & 192) == 192) {
                int dest = u16(b, p - 1) & 16383;
                if (dest < 12 || dest >= p - 1) throw new IOException();
                if (next < 0) next = p + 1;
                p = dest;
                continue;
            }
            if (len > 63 || p + len > b.length || result.length() + len > 253) throw new IOException();
            if (result.length() > 0) result.append('.');
            for (int i = 0; i < len; i++) {
                int c = b[p++] & 255;
                if (c <= 32 || c >= 127 || c == '.') throw new IOException();
                result.append((char) (c >= 'A' && c <= 'Z' ? c + 32 : c));
            }
        }
        throw new IOException();
    }

    static InetAddress[] answer(String host, byte[] b) throws IOException {
        if (b.length < 12 || b.length > 8192 || u16(b, 0) != 0
                || (u16(b, 2) & 0xfa0f) != 0x8000 || u16(b, 4) != 1 || u16(b, 6) > 64) throw new IOException();
        int[] offset = {12};
        if (!host.equals(name(b, offset)) || u16(b, offset[0]) != 1 || u16(b, offset[0]+2) != 1)
            throw new IOException();
        offset[0] += 4;
        Map<String, String> aliases = new LinkedHashMap<>();
        Map<String, Set<InetAddress>> records = new LinkedHashMap<>();
        for (int i = 0; i < u16(b, 6); i++) {
            String owner = name(b, offset);
            int p = offset[0], type = u16(b, p), len = u16(b, p + 8);
            int start = p + 10;
            offset[0] = start + len;
            if (offset[0] > b.length || u16(b, p+2) != 1) throw new IOException();
            if (type == 5) {
                int[] target = {start};
                aliases.put(owner, name(b, target));
                if (target[0] != offset[0]) throw new IOException();
            } else if (type == 1 && len == 4) {
                InetAddress ip = InetAddress.getByAddress(host, Arrays.copyOfRange(b, start, start+4));
                int a = b[start] & 255, second = b[start+1] & 255;
                if (a == 0 || a >= 224 || ip.isLoopbackAddress() || ip.isLinkLocalAddress()
                        || ip.isSiteLocalAddress() || (a == 100 && second >= 64 && second < 128)) continue;
                if (!records.containsKey(owner)) records.put(owner, new LinkedHashSet<>());
                records.get(owner).add(ip);
            }
        }
        for (int depth = 0; depth < 10; depth++) {
            if (aliases.containsKey(host)) host = aliases.get(host);
            else {
                Set<InetAddress> ips = records.get(host);
                return ips == null ? null : ips.toArray(new InetAddress[0]);
            }
        }
        return null;
    }

    static InetAddress[] query(String host, String endpoint) throws IOException {
        HttpsURLConnection http = (HttpsURLConnection) new URL(endpoint).openConnection();
        try {
            http.setInstanceFollowRedirects(false);
            http.setUseCaches(false);
            http.setConnectTimeout(900);
            http.setReadTimeout(900);
            http.setRequestMethod("POST");
            http.setRequestProperty("Accept", "application/dns-message");
            http.setRequestProperty("Content-Type", "application/dns-message");
            http.setDoOutput(true);
            byte[] data = question(host);
            http.setFixedLengthStreamingMode(data.length);
            try (java.io.OutputStream out = http.getOutputStream()) { out.write(data); }
            if (http.getResponseCode() != 200 || http.getContentType() == null
                    || !http.getContentType().split(";")[0].trim().equalsIgnoreCase("application/dns-message")) return null;
            try (InputStream in = http.getInputStream()) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] chunk = new byte[1024];
                int n;
                while ((n = in.read(chunk)) != -1) {
                    if (bytes.size() + n > 8192 || Thread.currentThread().isInterrupted()) return null;
                    bytes.write(chunk, 0, n);
                }
                return answer(host, bytes.toByteArray());
            }
        } finally {
            http.disconnect();
        }
    }
}
