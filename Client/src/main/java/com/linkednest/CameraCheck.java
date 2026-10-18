package com.linkednest;


import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.Java2DFrameConverter;
import org.bytedeco.javacv.OpenCVFrameGrabber;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public final class CameraCheck {

    public static void main(String[] args) {
        System.out.println("Java " + System.getProperty("java.version") + " on "
                + System.getProperty("os.name") + " " + System.getProperty("os.arch"));
        System.out.println("OPENCV_VIDEOIO_MSMF_ENABLE_HW_TRANSFORMS = "
                + System.getenv("OPENCV_VIDEOIO_MSMF_ENABLE_HW_TRANSFORMS"));

        int working = 0;
        for (int index = 0; index < 3; index++) {
            System.out.println("---- camera " + index);
            OpenCVFrameGrabber grabber = new OpenCVFrameGrabber(index);
            try {
                grabber.setImageWidth(640);
                grabber.setImageHeight(480);

                long t0 = System.currentTimeMillis();
                grabber.start();
                System.out.println("opened in " + (System.currentTimeMillis() - t0) + " ms");

                Java2DFrameConverter converter = new Java2DFrameConverter();
                BufferedImage picture = null;
                for (int i = 0; i < 15; i++) {      // the first pictures are often black while the camera adjusts
                    Frame frame = grabber.grab();
                    BufferedImage converted = frame == null ? null : converter.convert(frame);
                    if (converted != null) {
                        picture = converted;
                    }
                }
                if (picture == null) {
                    System.out.println("opened, but no picture came out");
                } else {
                    File file = new File("camera-test-" + index + ".jpg");
                    ImageIO.write(picture, "jpg", file);
                    System.out.println("OK: " + picture.getWidth() + "x" + picture.getHeight()
                            + " picture saved to " + file.getAbsolutePath());
                    working++;
                }
            } catch (Throwable t) {
                System.out.println("failed:");
                t.printStackTrace(System.out);
            } finally {
                try {
                    grabber.stop();
                    grabber.release();
                } catch (Throwable ignored) {
                }
            }
        }
        System.out.println(working == 0
                ? "RESULT: no camera produced a picture."
                : "RESULT: " + working + " camera(s) work. Open the camera-test-N.jpg files to see which is your real webcam.");
        System.exit(0);
    }
}
