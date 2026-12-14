package com.jerry.pet;

import ai.onnxruntime.NodeInfo;
import ai.onnxruntime.OnnxJavaType;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OnnxValue;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import ai.onnxruntime.TensorInfo;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * LiveKit WakeWord v2.1.4 streaming ONNX client (Apache-2.0, attribution in assets).
 * Reuses direct input buffers, keeping the model's named output state for the next 80 ms.
 * Call on one worker only; there is no microphone, Android dependency or network code here.
 */
final class LiveKitWakeword implements AutoCloseable {
    static final int RATE = 16000;
    static final int SAMPLES = 1280;
    private static final int WARMUP_FRAMES = 25;
    private final LinkedHashMap<String,OnnxTensor> tensors = new LinkedHashMap<>();
    private final LinkedHashMap<String,FloatBuffer> floatState = new LinkedHashMap<>();
    private final LinkedHashMap<String,LongBuffer> longState = new LinkedHashMap<>();
    private final OrtSession session;
    private final FloatBuffer chunk;

    LiveKitWakeword(byte[] model) throws OrtException {
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            options.setIntraOpNumThreads(1);
            options.setInterOpNumThreads(1);
            // Upstream disables this ARM64 kernel; older ORT builds accept but ignore it.
            options.addConfigEntry("mlas.disable_kleidiai", "1");
            session = env.createSession(model, options);
        }
        try {
            if (!session.getOutputNames().contains("score")) throw new IllegalArgumentException("Missing wake score");
            for (Map.Entry<String,NodeInfo> e : session.getInputInfo().entrySet()) {
                final String name = e.getKey();
                TensorInfo info = (TensorInfo)e.getValue().getInfo();
                long[] shape = info.getShape();
                long count = 1;
                for (long dim : shape) {
                    if (dim <= 0 || dim > 65536) throw new IllegalArgumentException("Unexpected model shape");
                    count *= dim;
                    if (count > 262144) throw new IllegalArgumentException("Too much model state");
                }
                if (!"chunk".equals(name) && !session.getOutputNames().contains(name+"_out"))
                    throw new IllegalArgumentException("Missing paired state");
                if (info.type == OnnxJavaType.FLOAT) {
                    FloatBuffer b = buffer((int)count * Float.BYTES).asFloatBuffer();
                    floatState.put(name, b);
                    tensors.put(name, OnnxTensor.createTensor(env, b, shape));
                } else if (info.type == OnnxJavaType.INT64) {
                    LongBuffer b = buffer((int)count * Long.BYTES).asLongBuffer();
                    longState.put(name, b);
                    tensors.put(name, OnnxTensor.createTensor(env, b, shape));
                } else throw new IllegalArgumentException("Unexpected model state type");
            }
            chunk = floatState.get("chunk");
            if (chunk == null || chunk.capacity() != SAMPLES)
                throw new IllegalArgumentException("Expected one 80 ms input frame");
            for (int i=0; i<WARMUP_FRAMES; i++) step();
        } catch (OrtException | RuntimeException | LinkageError e) {
            try { close(); } catch (OrtException closeFailure) { e.addSuppressed(closeFailure); }
            throw e;
        }
    }
    private static ByteBuffer buffer(int n) {
        return ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder());
    }
    float accept(short[] pcm) throws OrtException {
        if (pcm.length != SAMPLES) throw new IllegalArgumentException("Expected exactly 1,280 PCM samples");
        for (int i=0;i<SAMPLES;i++) chunk.put(i, pcm[i] / 32768.0f);
        return step();
    }
    private float step() throws OrtException {
        try (OrtSession.Result r = session.run(tensors)) {
            float score = tensor(r,"score").getFloatBuffer().get(0);
            for (Map.Entry<String,FloatBuffer> e : floatState.entrySet()) {
                if ("chunk".equals(e.getKey())) continue;
                FloatBuffer value = tensor(r,e.getKey()+"_out").getFloatBuffer();
                FloatBuffer dest = e.getValue().duplicate();
                dest.position(0);
                dest.put(value);
            }
            for (Map.Entry<String,LongBuffer> e : longState.entrySet()) {
                LongBuffer value = tensor(r,e.getKey()+"_out").getLongBuffer();
                LongBuffer dest = e.getValue().duplicate();
                dest.position(0);
                dest.put(value);
            }
            return score;
        }
    }
    private static OnnxTensor tensor(OrtSession.Result r, String name) {
        OnnxValue v = r.get(name).orElseThrow(() -> new IllegalArgumentException("Missing "+name));
        return (OnnxTensor)v;
    }
    @Override public void close() throws OrtException {
        for (OnnxTensor t : tensors.values()) t.close();
        session.close();
    }
}
