package co.il.communication;

import android.graphics.Bitmap;
import android.graphics.Matrix;

import java.util.HashMap;
import java.util.Map;


//this is a class to arrange the images by the user who is sending them.
public class ImageArranger {

    //these are maps to know exactly what the image is, each is a map in case of more than 2 members in a call:
    //expectedAmount map: a map to be aware of how many packets should I
    //add in order to fill a full image.

    private final Map<String, Integer> expectedAmount = new HashMap<>();
    //imageBytesCounting map: a map to contain the image data for each member of the call.
    private final Map<String, byte[]> imageBytesCounting = new HashMap<>();
    //counter map: a map to know how many do I have left to add to the image bytes.
    private final Map<String, Integer> counter = new HashMap<>();

    //when the expectedAmount of a user is the same as counter, we know that the image in
    //imageBytesCounting is the full image, and now it is possible to show it

    private Integer packetSize;


    public ImageArranger(int packetSize) {
        this.packetSize = packetSize;
    }

    //a function called upon adding a user to the call. to add him to the maps.
    public void createUser(String identifier) {
        expectedAmount.put(identifier, 0);
        counter.put(identifier, 0);
    }
    //a function called upon starting the receiving of a new image. to start adding the image bytes.
    public void newImage(int expectedAmount, String identifier) {
        this.expectedAmount.put(identifier, expectedAmount);
        imageBytesCounting.put(identifier, new byte[(packetSize-16) * expectedAmount]);
        counter.put(identifier, 0);
    }
    //a function to add bytes to the map by identifier
    //this returns whether the image is done or not so the main ui can add the image using the getImage function.
    public boolean addingData(byte[] data, String identifier) {
        Integer count = counter.get(identifier);
        Integer total = expectedAmount.get(identifier);
        byte[] imageData = imageBytesCounting.get(identifier);

        if (count == null || total == null || imageData == null) {
            return false;
        }

        System.arraycopy(data, 0, imageData, count * (packetSize - 16), Math.min(data.length, (packetSize - 16)));

        count++;
        counter.put(identifier, count);

        return count >= total;
    }

    //called upon filling a full image to get the full image bytes.
    public byte[] getImage(String identifier) {
        return imageBytesCounting.get(identifier);
    }

    //a helper function to rotate the image(it was upside down before).
    public static Bitmap rotateBitmap(Bitmap source, float angle) {
        Matrix matrix = new Matrix();
        matrix.postRotate(angle);
        return Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
    }

}