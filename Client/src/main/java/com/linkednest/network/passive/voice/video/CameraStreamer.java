package com.linkednest.network.passive.voice.video;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.function.Consumer;

public final class CameraStreamer {

    static final int MAX_FRAME_BYTES = 32_000; // ~50 packets max
    private static final float MIN_QUALITY = 0.25f;

    private final CameraSource source;
    private final int fps;
    private final int targetWidth;
    private final Consumer<byte[]> onFrame;
    private final Consumer<String> onError;

    private volatile float quality;
    private volatile boolean running;
    private Thread thread;

    public CameraStreamer(CameraSource source, int fps, int targetWidth, float quality,
                          Consumer<byte[]> onFrame, Consumer<String> onError) {
        this.source = source;
        this.fps = fps;
        this.targetWidth = targetWidth;
        this.quality = quality;
        this.onFrame = onFrame;
        this.onError = onError;
    }

    public void start() {
        running = true;
        thread = new Thread(this::loop, "camera-stream");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        running = false;
        if (thread != null && thread != Thread.currentThread()) {
            try {
                thread.join(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void loop() {
        long periodNanos = 1_000_000_000L / Math.max(1, fps);
        try {
            source.open();
            while (running) {
                long started = System.nanoTime();

                BufferedImage picture = source.grab();
                if (picture != null) {
                    byte[] jpeg = encode(picture);
                    if (jpeg != null && running) {
                        onFrame.accept(jpeg);
                    }
                }

                long elapsed = System.nanoTime() - started;
                long leftNanos = periodNanos - elapsed;
                if (leftNanos > 0) {
                    Thread.sleep(leftNanos / 1_000_000L, (int) (leftNanos % 1_000_000L));
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable t) {
            if (running) {
                running = false;
                String why = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                onError.accept("Camera problem: " + why);
            }
        } finally {
            source.close();
        }
    }

    private byte[] encode(BufferedImage src) throws IOException {
        if (src.getWidth() < 2 || src.getHeight() < 2) {
            return null;
        }
        int w = targetWidth;
        int h = Math.max(2, (int) Math.round(src.getHeight() * (double) w / src.getWidth())) & ~1;

        BufferedImage rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();

        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try {
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(quality);

            ByteArrayOutputStream out = new ByteArrayOutputStream(16 * 1024);
            try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
                writer.setOutput(ios);
                writer.write(null, new IIOImage(rgb, null, null), param);
            }
            byte[] jpeg = out.toByteArray();

            if (jpeg.length > MAX_FRAME_BYTES) {
                quality = Math.max(MIN_QUALITY, quality - 0.1f);
                return null;
            }
            return jpeg;
        } finally {
            writer.dispose();
        }
    }
}