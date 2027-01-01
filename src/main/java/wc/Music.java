package wc;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.util.*;

/** Плеер: MP3, OGG и WAV. Играет через OpenAL самой игры. */
public class Music {
    private static class Pcm {
        File file;
        ShortBuffer data;
        int channels, rate;
    }

    private static int source, buffer;
    private static volatile Pcm ready;
    private static volatile File loading;
    private static File current;
    private static long duration;
    private static boolean paused;
    static String error = "";
    static final Random RANDOM = new Random();

    static File current() {
        return current;
    }

    static boolean loading() {
        return loading != null;
    }

    static boolean paused() {
        return paused;
    }

    static long duration() {
        return duration;
    }

    static String base(File f) {
        String n = f.getName();
        int dot = n.lastIndexOf('.');
        return dot < 0 ? n : n.substring(0, dot);
    }

    /** {исполнитель, название} из имени файла вида Artist_-_Title_site.net. */
    static String[] names(File f) {
        String n = base(f).replace('_', ' ').replaceAll("\\s*\\S+\\.(net|com|ru|org|me|kz)\\b", "").trim();
        int dash = n.indexOf(" - ");
        return dash < 0 ? new String[]{"", n} : new String[]{n.substring(0, dash).trim(), n.substring(dash + 3).trim()};
    }

    static List<File> songs() {
        List<File> out = new ArrayList<>();
        // на телефоне песни обычно лежат в загрузках
        for (File dir : new File[]{Config.dir("music"), new File("/storage/emulated/0/Download"), new File("/storage/emulated/0/Music")}) {
            File[] all = dir.listFiles();
            if (all == null) continue;
            Arrays.sort(all);
            for (File f : all) {
                String n = f.getName().toLowerCase();
                if (f.isFile() && (n.endsWith(".mp3") || n.endsWith(".ogg") || n.endsWith(".wav"))) out.add(f);
            }
        }
        return out;
    }

    static void play(File file) {
        stop();
        loading = file;
        error = "";
        Thread t = new Thread(() -> {
            try {
                Pcm p = decode(file);
                p.file = file;
                if (loading == file) ready = p;
                else MemoryUtil.memFree(p.data);
            } catch (Throwable e) {
                e.printStackTrace();
                if (loading == file) {
                    loading = null;
                    error = "Не получилось открыть файл";
                }
            }
        }, "WaterClient-music");
        t.setDaemon(true);
        t.start();
    }

    private static Pcm decode(File file) throws Exception {
        if (file.length() > 40_000_000L) throw new IOException("file too big");
        String n = file.getName().toLowerCase();
        Pcm p = new Pcm();
        if (n.endsWith(".ogg")) {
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
                org.lwjgl.system.libc.LibCStdlib.free(out);
            } finally {
                MemoryUtil.memFree(in);
            }
            return p;
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (n.endsWith(".mp3")) {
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

    static void stop() {
        loading = null;
        ready = null;
        if (source != 0 && AL10.alIsSource(source)) {
            AL10.alSourceStop(source);
            AL10.alDeleteSources(source);
            AL10.alDeleteBuffers(buffer);
        }
        source = 0;
        current = null;
        paused = false;
    }

    static void tick() {
        Pcm p = ready;
        if (p != null) {
            ready = null;
            if (loading == p.file) {
                buffer = AL10.alGenBuffers();
                AL10.alBufferData(buffer, p.channels == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16, p.data, p.rate);
                source = AL10.alGenSources();
                AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
                AL10.alSource3f(source, AL10.AL_POSITION, 0, 0, 0);
                AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
                AL10.alSourcef(source, AL10.AL_GAIN, volume() / 10f);
                AL10.alSourcePlay(source);
                current = p.file;
                duration = p.data.limit() * 1000L / p.channels / p.rate;
                loading = null;
                Lyrics.load(current, duration);
            }
            MemoryUtil.memFree(p.data);
        }
        if (current == null) return;
        if (!AL10.alIsSource(source)) {
            // игра перезапустила звук
            source = 0;
            current = null;
        } else if (!paused && AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) == AL10.AL_STOPPED) {
            if (Config.get("repeat", 0) == 1) AL10.alSourcePlay(source);
            else step(1);
        }
    }

    static long position() {
        return current == null ? 0 : (long) (AL10.alGetSourcef(source, AL11.AL_SEC_OFFSET) * 1000);
    }

    static void seek(long ms) {
        if (current != null) AL10.alSourcef(source, AL11.AL_SEC_OFFSET, Math.max(0, Math.min(ms, duration - 200)) / 1000f);
    }

    static void toggle() {
        if (current == null) {
            step(1);
            return;
        }
        paused = !paused;
        if (paused) AL10.alSourcePause(source);
        else AL10.alSourcePlay(source);
    }

    static void step(int direction) {
        List<File> all = songs();
        if (all.isEmpty()) return;
        int i = current == null ? 0 : all.indexOf(current) + direction;
        if (Config.get("shuffle", 0) == 1) i = RANDOM.nextInt(all.size());
        play(all.get(Math.floorMod(i, all.size())));
    }

    static int volume() {
        return Config.get("volume", 7);
    }

    static void volume(int v) {
        Config.set("volume", Math.max(0, Math.min(10, v)));
        if (current != null) AL10.alSourcef(source, AL10.AL_GAIN, volume() / 10f);
    }

    static String time(long ms) {
        return String.format("%d:%02d", ms / 60000, ms / 1000 % 60);
    }
}
