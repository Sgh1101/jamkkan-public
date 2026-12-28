package kr.exit.local20;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;

/** Local Wear Data Layer messages. Legacy digits select the phone's saved profile. */
final class Protocol {
    private Protocol() {}
    static final String PATH = "/local20";
    static final String OK = "예약 완료";
    static final String CANCELLED = "예약 취소됨";
    static final String INVALID = "요청 오류";
    static final String CLOCK_ERROR = "시간 설정 확인";
    static final String BUSY = "통화 중 · 폰에서 먼저 종료해 주세요";
    static final int INTERVAL_MS = 20_000;
    /** Watch and phone clocks drift by seconds, so a tap may look like it comes from the near future. */
    static final int MAX_CLOCK_AHEAD_MS = 60_000;
    static final int RING_MS = 35_000;
    private static final String PREFIX = "C1\n";

    static final class Request {
        final long at;
        final String name, number; // null name means use the phone's saved profile.
        Request(long at, String name, String number) { this.at=at; this.name=name; this.number=number; }
    }
    static byte[] encode(long ms) {
        if (ms < 0) throw new IllegalArgumentException();
        return Long.toString(ms).getBytes(StandardCharsets.UTF_8);
    }
    static byte[] encode(long ms, String name, String number) {
        if (ms == 0 || name == null) return encode(ms);
        if (ms < 0 || !validCaller(name, number)) throw new IllegalArgumentException();
        return (PREFIX + ms + "\n" + name + "\n" + number).getBytes(StandardCharsets.UTF_8);
    }
    static boolean validCaller(String name, String number) {
        if (name == null || name.length() == 0 || name.length() > 36 || !name.equals(name.trim()) ||
                number == null || !number.matches("[+0-9() .-]{0,30}")) return false;
        boolean visible=false;
        for (int i=0; i<name.length();) {
            int ch=name.codePointAt(i);
            int type=Character.getType(ch);
            if (Character.isISOControl(ch) || type==Character.FORMAT || type==Character.SURROGATE ||
                    type==Character.LINE_SEPARATOR || type==Character.PARAGRAPH_SEPARATOR) return false;
            if (!Character.isWhitespace(ch) && !Character.isSpaceChar(ch)) visible=true;
            i+=Character.charCount(ch);
        }
        return visible;
    }

    private static long timestamp(String raw) {
        if (raw.isEmpty() || raw.length() > 19) throw new IllegalArgumentException();
        for (int i=0;i<raw.length();i++) if (raw.charAt(i)<'0' || raw.charAt(i)>'9') throw new IllegalArgumentException();
        long at = Long.parseLong(raw);
        if (at == 0 && raw.length() != 1) throw new IllegalArgumentException();
        return at;
    }
    static Request request(String path, byte[] bytes) {
        if (!PATH.equals(path) || bytes == null || bytes.length == 0 || bytes.length > 256) throw new IllegalArgumentException();
        final String raw;
        try { raw=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString(); }
        catch (CharacterCodingException badText) { throw new IllegalArgumentException(badText); }
        if (!raw.startsWith(PREFIX)) return new Request(timestamp(raw), null, null);
        String[] fields=raw.split("\n",-1);
        if (fields.length!=4 || !validCaller(fields[2],fields[3])) throw new IllegalArgumentException();
        long at=timestamp(fields[1]);
        if (at==0) throw new IllegalArgumentException();
        return new Request(at,fields[2],fields[3]);
    }
    static long decode(String path, byte[] bytes) { return request(path,bytes).at; }
    static long remaining(long at, long now) {
        if (at <= 0 || now < 0) return -1;
        long age = now - at;
        return age < -MAX_CLOCK_AHEAD_MS || age >= INTERVAL_MS ? -1 : INTERVAL_MS - Math.max(0, age);
    }
}
