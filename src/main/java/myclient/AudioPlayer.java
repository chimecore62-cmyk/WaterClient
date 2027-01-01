package myclient;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;

/**
 * Звук через OpenAL самой игры: на Android Java Sound (Clip) часто молчит.
 * Декодирование идёт в отдельном потоке, чтобы игра не замирала.
 */
final class AudioPlayer {
    private static final class Pcm {
        File file;
        ShortBuffer data;
        int channels, rate;
    }

    private int source, buffer;
    private volatile Pcm ready;
    private volatile File loading;
    private long duration;
    boolean failed;

    boolean loading() {
        return loading != null;
    }

    boolean active() {
        return source != 0;
    }

    long duration() {
        return duration;
    }

    void open(File file) {
        stop();
        loading = file;
        failed = false;
        Thread t = new Thread(() -> {
            try {
                Pcm p = decode(file);
                p.file = file;
                if (loading == file) ready = p;
                else MemoryUtil.memFree(p.data);
            } catch (Throwable e) {
                e.printStackTrace();
                if (loading == file) {
                    failed = true;
                    loading = null;
                }
            }
        }, "WaterLyrics-decode");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    /** Вызывать из потока игры; true, когда трек только что запустился. */
    boolean poll(boolean paused, float volume) {
        Pcm p = ready;
        if (p == null) return false;
        ready = null;
        boolean started = false;
        if (loading == p.file) {
            buffer = AL10.alGenBuffers();
            AL10.alBufferData(buffer, p.channels == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16, p.data, p.rate);
            source = AL10.alGenSources();
            AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSource3f(source, AL10.AL_POSITION, 0, 0, 0);
            AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
            AL10.alSourcef(source, AL10.AL_GAIN, volume);
            AL10.alSourcePlay(source);
            if (paused) AL10.alSourcePause(source);
            duration = p.data.limit() * 1000L / p.channels / p.rate;
            loading = null;
            started = true;
        }
        MemoryUtil.memFree(p.data);
        return started;
    }

    /** Игра может перезапустить звуковую систему, тогда источник пропадает. */
    boolean lost() {
        if (source == 0 || AL10.alIsSource(source)) return false;
        source = 0;
        return true;
    }

    boolean finished() {
        return source != 0 && AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) == AL10.AL_STOPPED;
    }

    long position() {
        return source == 0 ? 0 : (long) (AL10.alGetSourcef(source, AL11.AL_SEC_OFFSET) * 1000);
    }

    void pause(boolean paused) {
        if (source == 0) return;
        if (paused) AL10.alSourcePause(source);
        else AL10.alSourcePlay(source);
    }

    void volume(float v) {
        if (source != 0) AL10.alSourcef(source, AL10.AL_GAIN, v);
    }

    void stop() {
        loading = null;
        ready = null;
        if (source != 0 && AL10.alIsSource(source)) {
            AL10.alSourceStop(source);
            AL10.alDeleteSources(source);
            AL10.alDeleteBuffers(buffer);
        }
        source = 0;
    }

    private static Pcm decode(File file) throws Exception {
        if (file.length() > 30_000_000L) throw new IOException("file too big for a phone");
        String name = file.getName().toLowerCase();
        Pcm p = new Pcm();
        if (name.endsWith(".ogg")) {
            byte[] raw = Files.readAllBytes(file.toPath());
            ByteBuffer in = MemoryUtil.memAlloc(raw.length);
            in.put(raw).flip();
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer channels = stack.mallocInt(1), rate = stack.mallocInt(1);
                ShortBuffer out = STBVorbis.stb_vorbis_decode_memory(in, channels, rate);
                if (out == null) throw new IOException("bad ogg");
                p.data = MemoryUtil.memAllocShort(out.remaining());
                p.data.put(out).flip();
                p.channels = channels.get(0);
                p.rate = rate.get(0);
                LibCStdlib.free(out);
            } finally {
                MemoryUtil.memFree(in);
            }
            return p;
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (name.endsWith(".mp3")) {
            try (InputStream in = new BufferedInputStream(new FileInputStream(file))) {
                Bitstream stream = new Bitstream(in);
                Decoder decoder = new Decoder();
                byte[] chunk = new byte[4608];
                for (Header h; (h = stream.readFrame()) != null; stream.closeFrame()) {
                    SampleBuffer s = (SampleBuffer) decoder.decodeFrame(h, stream);
                    short[] samples = s.getBuffer();
                    for (int i = 0; i < s.getBufferLength(); i++) {
                        chunk[i * 2] = (byte) samples[i];
                        chunk[i * 2 + 1] = (byte) (samples[i] >> 8);
                    }
                    bytes.write(chunk, 0, s.getBufferLength() * 2);
                    p.channels = s.getChannelCount();
                    p.rate = s.getSampleFrequency();
                }
            }
        } else {
            try (AudioInputStream in = AudioSystem.getAudioInputStream(file)) {
                AudioFormat f = in.getFormat();
                AudioFormat want = new AudioFormat(f.getSampleRate(), 16, f.getChannels(), true, false);
                try (AudioInputStream converted = AudioSystem.getAudioInputStream(want, in)) {
                    byte[] chunk = new byte[8192];
                    for (int read; (read = converted.read(chunk)) > 0; ) bytes.write(chunk, 0, read);
                }
                p.channels = f.getChannels();
                p.rate = (int) f.getSampleRate();
            }
        }
        byte[] all = bytes.toByteArray();
        if (all.length == 0) throw new IOException("empty");
        p.data = MemoryUtil.memAllocShort(all.length / 2);
        p.data.put(ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()).flip();
        return p;
    }
}
