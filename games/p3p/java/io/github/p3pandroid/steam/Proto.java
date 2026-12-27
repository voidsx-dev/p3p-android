package io.github.p3pandroid.steam;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Protocol Buffers' wire format, as much of it as Steam's messages need: a Writer that appends fields and a Message that
 * holds the parsed ones by number. The field numbers are written where the messages are built (SteamConnection,
 * SteamLogin, SteamSession); JavaSteam's .proto files are the reference for them.
 */
public final class Proto {
    private static final int VARINT = 0, FIXED64 = 1, BYTES = 2, FIXED32 = 5;

    private Proto() {}

    public static final class Writer {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();

        private void raw(long v) {
            while ((v & ~0x7FL) != 0) {
                out.write((int) (v & 0x7F) | 0x80);
                v >>>= 7;
            }
            out.write((int) v);
        }

        private void tag(int field, int wire) { raw(((long) field << 3) | wire); }

        /** uint64, int64, int32 (sign extended, as protobuf does) and enums. */
        public Writer varint(int field, long v) {
            tag(field, VARINT);
            raw(v);
            return this;
        }

        public Writer uint32(int field, int v) { return varint(field, v & 0xFFFFFFFFL); }

        public Writer bool(int field, boolean v) { return varint(field, v ? 1 : 0); }

        public Writer fixed64(int field, long v) {
            tag(field, FIXED64);
            for (int k = 0; k < 8; k++) out.write((int) (v >>> (8 * k)) & 0xFF);
            return this;
        }

        public Writer fixed32(int field, int v) {
            tag(field, FIXED32);
            for (int k = 0; k < 4; k++) out.write((v >>> (8 * k)) & 0xFF);
            return this;
        }

        public Writer bytes(int field, byte[] v) {
            tag(field, BYTES);
            raw(v.length);
            out.write(v, 0, v.length);
            return this;
        }

        public Writer string(int field, String v) { return bytes(field, v.getBytes(StandardCharsets.UTF_8)); }

        public Writer message(int field, Writer v) { return bytes(field, v.toByteArray()); }

        public byte[] toByteArray() { return out.toByteArray(); }
    }

    /** A parsed message. A field that is absent, or has another wire type than asked for, gives the default. */
    public static final class Message {
        private static final class Field {
            final int number, wire;
            final long value;
            final byte[] data;

            Field(int number, int wire, long value, byte[] data) {
                this.number = number;
                this.wire = wire;
                this.value = value;
                this.data = data;
            }
        }

        private final List<Field> fields = new ArrayList<>();

        private Message() {}

        public static Message parse(byte[] b) throws IOException { return parse(b, 0, b.length); }

        public static Message parse(byte[] b, int from, int length) throws IOException {
            if (from < 0 || length < 0 || length > b.length - from) throw new IOException("protobuf: bad range");
            Message m = new Message();
            int[] at = {from};
            final int end = from + length;
            while (at[0] < end) {
                long tag = readVarint(b, at, end);
                int number = (int) (tag >>> 3), wire = (int) (tag & 7);
                if (number <= 0) throw new IOException("protobuf: bad field number");
                if (wire == VARINT) {
                    m.fields.add(new Field(number, wire, readVarint(b, at, end), null));
                } else if (wire == FIXED64 || wire == FIXED32) {
                    int n = wire == FIXED64 ? 8 : 4;
                    if (end - at[0] < n) throw new IOException("protobuf: truncated");
                    m.fields.add(new Field(number, wire, little(b, at[0], n), null));
                    at[0] += n;
                } else if (wire == BYTES) {
                    long n = readVarint(b, at, end);
                    if (n < 0 || n > end - at[0]) throw new IOException("protobuf: truncated");
                    byte[] data = new byte[(int) n];
                    System.arraycopy(b, at[0], data, 0, data.length);
                    m.fields.add(new Field(number, wire, 0, data));
                    at[0] += data.length;
                } else {
                    throw new IOException("protobuf: unknown wire type " + wire);
                }
            }
            return m;
        }

        private static long little(byte[] b, int at, int n) {
            long v = 0;
            for (int k = 0; k < n; k++) v |= (b[at + k] & 0xFFL) << (8 * k);
            return v;
        }

        private static long readVarint(byte[] b, int[] at, int end) throws IOException {
            long v = 0;
            for (int shift = 0; shift < 64; shift += 7) {
                if (at[0] >= end) throw new IOException("protobuf: truncated");
                byte x = b[at[0]++];
                v |= (x & 0x7FL) << shift;
                if (x >= 0) return v;
            }
            throw new IOException("protobuf: varint too long");
        }

        // The last one wins, as protobuf says of a repeated scalar field.
        private Field last(int number, boolean bytes) {
            for (int k = fields.size() - 1; k >= 0; k--) {
                Field f = fields.get(k);
                if (f.number == number && (f.wire == BYTES) == bytes) return f;
            }
            return null;
        }

        public boolean has(int number) { return last(number, false) != null || last(number, true) != null; }

        public long number(int number, long fallback) {
            Field f = last(number, false);
            return f == null ? fallback : f.value;
        }

        public int integer(int number, int fallback) { return (int) number(number, fallback); }

        public boolean bool(int number) { return number(number, 0) != 0; }

        public float real(int number, float fallback) {
            Field f = last(number, false);
            return f == null || f.wire != FIXED32 ? fallback : Float.intBitsToFloat((int) f.value);
        }

        public byte[] bytes(int number) {
            Field f = last(number, true);
            return f == null ? new byte[0] : f.data;
        }

        /** A repeated fixed32, packed or not. */
        public int[] fixed32s(int number) {
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            for (Field f : fields) {
                if (f.number != number) continue;
                if (f.wire == FIXED32) for (int k = 0; k < 4; k++) all.write((int) (f.value >>> (8 * k)));
                else if (f.wire == BYTES) all.write(f.data, 0, f.data.length / 4 * 4);
            }
            byte[] b = all.toByteArray();
            int[] out = new int[b.length / 4];
            for (int k = 0; k < out.length; k++) out[k] = (int) little(b, 4 * k, 4);
            return out;
        }

        public String string(int number) { return new String(bytes(number), StandardCharsets.UTF_8); }

        public List<Message> messages(int number) throws IOException {
            List<Message> out = new ArrayList<>();
            for (Field f : fields)
                if (f.number == number && f.wire == BYTES) out.add(parse(f.data));
            return out;
        }
    }
}
