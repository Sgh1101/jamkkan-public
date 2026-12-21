package kr.exit.local20;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.gms.wearable.WearableListenerService;
import java.nio.charset.StandardCharsets;

public final class Link extends WearableListenerService {
    @Override public Task<byte[]> onRequest(String nodeId, String path, byte[] payload) {
        String result;
        try {
            result = Alarm.arm(this, Protocol.request(path, payload));
        } catch (IllegalArgumentException malformed) {
            result = Protocol.INVALID;
        }
        return Tasks.forResult(result.getBytes(StandardCharsets.UTF_8));
    }
}
