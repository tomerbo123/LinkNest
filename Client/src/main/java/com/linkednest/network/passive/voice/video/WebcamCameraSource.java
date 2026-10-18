package com.linkednest.network.passive.voice.video;

import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.FrameGrabber;
import org.bytedeco.javacv.Java2DFrameConverter;
import org.bytedeco.javacv.OpenCVFrameGrabber;
import org.bytedeco.javacv.VideoInputFrameGrabber;

import java.awt.image.BufferedImage;

public final class WebcamCameraSource implements CameraSource {

    private static final int CAP_DSHOW = 700; // OpenCV DirectShow domain offset
    private static final boolean IS_WINDOWS = System.getProperty("os.name", "")
            .toLowerCase().contains("win");

    private FrameGrabber grabber;
    private final Java2DFrameConverter converter = new Java2DFrameConverter();

    /** Preloads native camera libraries in the background to eliminate first-click delay. */
    public static void preloadAsync() {
        Thread t = new Thread(() -> {
            try {
                if (IS_WINDOWS) {
                    VideoInputFrameGrabber.tryLoad();
                }
                OpenCVFrameGrabber.tryLoad();
            } catch (Throwable ignored) {
            }
        }, "camera-native-preload");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void open() throws Exception {
        if (IS_WINDOWS) {
            // 1. Fastest path on Windows (~0.5 - 1.5s): DirectShow via OpenCV CAP_DSHOW
            try {
                grabber = new OpenCVFrameGrabber(0 + CAP_DSHOW);
                grabber.setImageWidth(320);
                grabber.setImageHeight(240);
                grabber.start();
                return;
            } catch (Exception ignored) {
                close();
            }

            // 2. Second fast Windows path: native VideoInput (DirectShow) grabber
            try {
                grabber = new VideoInputFrameGrabber(0);
                grabber.setImageWidth(320);
                grabber.setImageHeight(240);
                grabber.start();
                return;
            } catch (Exception ignored) {
                close();
            }
        }

        // 3. Default cross-platform fallback (macOS / Linux / fallback)
        grabber = new OpenCVFrameGrabber(0);
        grabber.setImageWidth(320);
        grabber.setImageHeight(240);
        grabber.start();
    }

    @Override
    public BufferedImage grab() throws Exception {
        if (grabber == null) {
            return null;
        }
        Frame frame = grabber.grab();
        if (frame == null || frame.image == null) {
            return null;
        }
        return converter.convert(frame);
    }

    @Override
    public void close() {
        if (grabber != null) {
            try {
                grabber.stop();
            } catch (Exception ignored) {
            }
            try {
                grabber.release();
            } catch (Exception ignored) {
            }
            grabber = null;
        }
    }
}