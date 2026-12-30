package de.nicominecith.phone;

import java.io.*;
import java.nio.file.*;
import java.util.List;
import javax.sound.sampled.*;
import javazoom.jl.decoder.*;

/** MP3-Player für config/nicophone/music, spielt auch bei geschlossenem Handy. */
final class Music {
    static volatile int volume = 70;
    static volatile boolean paused;
    static volatile String title = "";
    private static List<Path> files = List.of();
    private static int index;
    private static volatile int session;
    private Music() {}

    static synchronized List<Path> scan(Path dir) {
        try {
            Files.createDirectories(dir);
            try (var list = Files.list(dir)) {
                files = list.filter(p -> p.toString().toLowerCase().endsWith(".mp3")).sorted().toList();
            }
        } catch (IOException e) { files = List.of(); }
        return files;
    }

    static synchronized void play(int i) {
        if (files.isEmpty()) return;
        index = Math.floorMod(i, files.size());
        Path file = files.get(index);
        int mine = ++session;
        paused = false;
        title = file.getFileName().toString().replaceFirst("(?i)\\.mp3$", "");
        Thread thread = new Thread(() -> stream(file, mine), "nicophone-music");
        thread.setDaemon(true);
        thread.start();
    }

    static void toggle() { if (title.isEmpty()) play(index); else paused = !paused; }
    static void skip(int step) { play(index + step); }
    static synchronized void stop() { session++; title = ""; paused = false; }

    private static void stream(Path file, int mine) {
        SourceDataLine line = null;
        try (InputStream in = new BufferedInputStream(Files.newInputStream(file))) {
            Bitstream bits = new Bitstream(in);
            Decoder decoder = new Decoder();
            Header header;
            while (mine == session && (header = bits.readFrame()) != null) {
                SampleBuffer out = (SampleBuffer) decoder.decodeFrame(header, bits);
                if (line == null) {
                    AudioFormat format = new AudioFormat(out.getSampleFrequency(), 16, out.getChannelCount(), true, false);
                    line = AudioSystem.getSourceDataLine(format);
                    line.open(format);
                    line.start();
                }
                short[] samples = out.getBuffer();
                byte[] bytes = new byte[out.getBufferLength() * 2];
                for (int i = 0; i < out.getBufferLength(); i++) {
                    int v = samples[i] * volume / 100;
                    bytes[i * 2] = (byte) v;
                    bytes[i * 2 + 1] = (byte) (v >> 8);
                }
                while (paused && mine == session) Thread.sleep(50);
                line.write(bytes, 0, bytes.length);
                bits.closeFrame();
            }
            if (mine == session) { if (line != null) line.drain(); skip(1); }
        } catch (Exception e) {
            System.err.println("[nicophone] Musik: " + e);
            if (mine == session) title = "";
        } finally {
            if (line != null) line.close();
        }
    }
}
