package icu.xiaohelp.nfctoolbox;

import android.nfc.cardemulation.HostApduService;
import android.os.Bundle;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Demo APDU responder for our OWN reader; it cannot emulate physical card UID or encrypted cards. */
public final class DemoHceService extends HostApduService {
    private static final byte[] SELECT = hex("00A4040007F0123456789000");
    private static final byte[] OK = hex("9000");
    private static final byte[] NOT_FOUND = hex("6A82");
    private static final byte[] UNKNOWN = hex("6D00");
    @Override public byte[] processCommandApdu(byte[] command, Bundle extras) {
        if (command == null) return UNKNOWN;
        if (Arrays.equals(command, SELECT) || (command.length == SELECT.length + 1 && Arrays.equals(Arrays.copyOf(command, SELECT.length), SELECT))) {
            byte[] data = "NFC-TOOLBOX-DEMO".getBytes(StandardCharsets.US_ASCII);
            byte[] result = Arrays.copyOf(data, data.length + OK.length);
            System.arraycopy(OK, 0, result, data.length, OK.length);
            return result;
        }
        if (command.length >= 4 && (command[1] & 0xff) == 0xA4) return NOT_FOUND;
        return UNKNOWN;
    }
    @Override public void onDeactivated(int reason) { }
    private static byte[] hex(String text) {
        byte[] out = new byte[text.length()/2];
        for (int i=0;i<out.length;i++) out[i]=(byte)Integer.parseInt(text.substring(i*2,i*2+2),16);
        return out;
    }
}
