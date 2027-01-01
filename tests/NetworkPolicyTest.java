package app.revanced.extension.tiktok.playback;

import java.io.IOException;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.List;

public final class NetworkPolicyTest {
    static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    static byte[] response(String host) throws IOException {
        byte[] query = MediaDns.question(host);
        byte[] packet = Arrays.copyOf(query, query.length + 16);
        packet[2] = (byte) 129;
        packet[3] = (byte) 128;
        packet[7] = 1;
        byte[] rr = {(byte) 192,12,0,1,0,1,0,0,0,5,0,4,1,2,3,4};
        System.arraycopy(rr, 0, packet, query.length, rr.length);
        return packet;
    }

    // A common CDN response: a compressed CNAME followed by the target's A record.
    static byte[] aliasResponse(String host) throws IOException {
        byte[] base = response(host);
        int answer = base.length - 16;
        int target = answer + 12;
        // Keep the suffix of v16.tiktokcdn.com and change just the first label.
        byte[] cname = {(byte) 192,12, 0,5, 0,1, 0,0,0,5, 0,6, 3,'v','1','9',(byte) 192,16};
        byte[] packet = Arrays.copyOf(base, base.length + cname.length);
        packet[7] = 2;
        System.arraycopy(cname, 0, packet, answer, cname.length);
        System.arraycopy(base, answer, packet, answer + cname.length, 16);
        packet[answer + cname.length + 1] = (byte) target;
        return packet;
    }

    static void testDns(String host) throws IOException {
        byte[] alias = aliasResponse(host);
        check(MediaDns.answer(host, alias)[0].getHostAddress().equals("1.2.3.4"));
        // Remove the CNAME relation. An unrelated A must no longer answer the question.
        alias[MediaDns.question(host).length + 3] = 16; // Change the first answer type to TXT.
        check(MediaDns.answer(host, alias) == null);
        for (int[] prefix : new int[][]{{0,0},{10,2},{100,64},{127,0},{169,254},{172,16},{192,168},{224,0}}) {
            byte[] packet = response(host);
            packet[packet.length - 4] = (byte) prefix[0];
            packet[packet.length - 3] = (byte) prefix[1];
            check(MediaDns.answer(host, packet) == null);
        }
        byte[] truncated = response(host);
        truncated[2] |= 2;
        try { MediaDns.answer(host, truncated); throw new AssertionError("TC bit"); }
        catch (IOException expected) {}
        check(MediaDns.endpoint("unknown", "abcdef") == null);
        check(MediaDns.endpoint("nextdns", "abcdef").equals("https://dns.nextdns.io/abcdef"));
        check(MediaDns.endpoint("nextdns", "abcdefg") == null);
        check(MediaDns.endpoint("nextdns", "abcdef/path") == null);
    }

    public static void main(String[] args) throws Exception {
        String a = "v16.tiktokcdn.com", b = "v19.tiktokcdn.com";
        String main = "https://" + a + "/video/a?sig=a%2Bb";
        String alt = "https://" + b + "/video/b?sig=b%26c";
        List<String> urls = Arrays.asList(main, alt);
        NetworkPolicy p = new NetworkPolicy();
        check(NetworkPolicy.host("http://" + a + "/v") == null);
        check(NetworkPolicy.host("https://evil@" + a + "/v") == null);
        check(NetworkPolicy.domain(a + ".example.org") == null);
        check(NetworkPolicy.domain("127.0.0.1") == null);
        check(NetworkPolicy.host("https://" + a + ":8443/video") == null);
        check(NetworkPolicy.host("https://" + a + ".example.com/video") == null);
        check(NetworkPolicy.host("https://V16.TIKTOKCDN.COM/path").equals(a));
        testDns(a);
        p.observe(a, 403, 0, 0, 1);
        p.observe(a, 503, 0, 0, 2);
        check(p.samples == 1 && p.order(urls, 3) == urls);
        p.observe(a, 502, 0, 0, 4);
        check(p.order(urls, 5).equals(Arrays.asList(alt, main)) && urls.get(0).equals(main));
        check(p.order(urls, 190000) == urls);
        p.reset();
        check(p.samples == 0 && p.changes == 0);
        for (int i = 0; i < 3; i++) {
            p.observe(a, 206, 100000, 300, 10);
            p.observe(b, 200, 200000, 300, 10);
            if (i < 2) check(p.order(urls, 11) == urls);
        }
        check(p.order(urls, 12).get(0).equals(alt));
        List<String> mixed = Arrays.asList(main, alt, "https://example.org/video");
        check(p.order(mixed, 12) == mixed);
        check(p.order(urls, 12).get(1).equals(main));
        check(urls.get(0).equals(main));
        p.observe(b, 500, 0, 0, 13);
        check(p.order(urls, 14) == urls);
        List<String> tracks = Arrays.asList("hd", "sd", "fhd", "hd2");
        int[] edges = {720,480,1080,720};
        check(NetworkPolicy.limit(tracks, edges, "auto") == tracks);
        check(NetworkPolicy.limit(tracks, edges, "360").equals(Arrays.asList("sd")));
        check(NetworkPolicy.limit(tracks, edges, "720").equals(Arrays.asList("hd", "sd", "hd2")));
        check(NetworkPolicy.limit(tracks, edges, "max").equals(Arrays.asList("fhd")));
        check(NetworkPolicy.limit(tracks, new int[]{0,360,480,720}, "360") == tracks);
        for (String key : MediaDns.IDS) {
            String endpoint = MediaDns.endpoint(key, "0abdef");
            check("system".equals(key) ? endpoint == null : endpoint.startsWith("https://"));
        }
        check(MediaDns.endpoint("nextdns", "../x") == null);
        check(MediaDns.endpoint("nextdns", "") == null);
        byte[] valid = response(a);
        InetAddress[] result = MediaDns.answer(a, valid);
        check(result.length == 1 && result[0].getHostAddress().equals("1.2.3.4"));
        for (int n = 0; n < valid.length; n++) {
            try { MediaDns.answer(a, Arrays.copyOf(valid, n)); throw new AssertionError(); }
            catch (IOException expected) {}
        }
        try { MediaDns.answer(b, valid); throw new AssertionError(); } catch (IOException expected) {}
        valid[valid.length - 4] = 127;
        check(MediaDns.answer(a, valid) == null);
        valid[valid.length - 15] = (byte) (valid.length - 16);
        try { MediaDns.answer(a, valid); throw new AssertionError(); } catch (IOException expected) {}
        System.out.println("Network, quality and DNS tests passed");
    }
}
