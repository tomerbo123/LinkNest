package com.linkednest.network.passive.voice.video;

import java.awt.image.BufferedImage;

public interface CameraSource {

    /** Opens the device. Throws if there is no camera or it is in use. */
    void open() throws Exception;

    /** The next picture, or null if none is available right now. */
    BufferedImage grab() throws Exception;

    /** Releases the device. Must be safe to call even if open() failed. */
    void close();
}