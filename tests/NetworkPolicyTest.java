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
