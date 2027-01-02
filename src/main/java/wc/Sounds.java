package wc;

import org.lwjgl.openal.AL10;
import org.lwjgl.system.MemoryUtil;

import java.io.File;

/** Свои звуки из файлов hit и kill: mp3, ogg или wav. */
final class Sounds {
    static final int HIT = 0, KILL = 1;
    private static final String[] NAMES = {"hit", "kill"};
    private static final int[] buffers = new int[2];
    // несколько источников, чтобы быстрые удары не обрывали друг друга
    private static final int[][] sources = new int[2][4];
    private static final int[] turn = new int[2];
    private static boolean tried;

    private static File find(String name) {
        File[] dirs = {Config.dir("sounds"), new File("/storage/emulated/0/Download")};
        for (File dir : dirs) {
            for (String ext : new String[]{".ogg", ".wav", ".mp3"}) {
                File f = new File(dir, name + ext);
                // длинные файлы не берём: это короткие эффекты
                if (f.isFile() && f.length() < 2_000_000L) return f;
            }
        }
        return null;
    }

    /** Читает файлы заново и говорит, сколько нашлось. */
    static int reload() {
        tried = true;
        int found = 0;
        for (int kind = 0; kind < 2; kind++) {
            for (int i = 0; i < sources[kind].length; i++) {
                if (sources[kind][i] != 0 && AL10.alIsSource(sources[kind][i])) {
                    AL10.alSourceStop(sources[kind][i]);
                    AL10.alDeleteSources(sources[kind][i]);
                }
                sources[kind][i] = 0;
            }
            if (buffers[kind] != 0 && AL10.alIsBuffer(buffers[kind])) AL10.alDeleteBuffers(buffers[kind]);
            buffers[kind] = 0;
            File file = find(NAMES[kind]);
            if (file == null) continue;
            try {
                Music.Pcm p = Music.decode(file);
                buffers[kind] = AL10.alGenBuffers();
                AL10.alBufferData(buffers[kind], p.channels == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16, p.data, p.rate);
                MemoryUtil.memFree(p.data);
                for (int i = 0; i < sources[kind].length; i++) {
                    int s = AL10.alGenSources();
                    AL10.alSourcei(s, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
                    AL10.alSource3f(s, AL10.AL_POSITION, 0, 0, 0);
                    AL10.alSourcei(s, AL10.AL_BUFFER, buffers[kind]);
                    sources[kind][i] = s;
                }
                found++;
            } catch (Throwable e) {
                e.printStackTrace();
            }
        }
        return found;
    }

    /** false, если своего звука нет и нужен обычный. */
    static boolean play(int kind, float pitch, float volume) {
        if (!tried) reload();
        if (buffers[kind] == 0) return false;
        // игра могла перезапустить звук
        if (!AL10.alIsBuffer(buffers[kind])) {
            reload();
            if (buffers[kind] == 0) return false;
        }
        int s = sources[kind][turn[kind]++ & 3];
        AL10.alSourceStop(s);
        AL10.alSourcef(s, AL10.AL_PITCH, pitch);
        AL10.alSourcef(s, AL10.AL_GAIN, volume);
        AL10.alSourcePlay(s);
        return true;
    }
}
