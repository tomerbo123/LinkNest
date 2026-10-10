package com.linkednest.network;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

//this is a class to handle every communication needed in UDP.
public class UdpSocket {
    private DatagramSocket socket;
    private volatile boolean running;  // volatile for visibility
    private Thread receiveThread;
    private int bufferSize = 672;
    private OnMessageReceivedListener listener;
    private final Object lock = new Object();

    //an interface so it will be easy to make the handling of the receiving easier

    public interface OnMessageReceivedListener {
        void onMessageReceived(byte[] data, InetAddress address, int port);
    }

    public UdpSocket(int port) throws IOException {
        socket = new DatagramSocket(port);
    }

    //start receiving will receive at all times and call the function made with the interface
    public void startReceiving() {
        synchronized (lock) {
            running = true;
        }
        receiveThread = new Thread(() -> {
            try {
                while (true) {
                    synchronized (lock) {
                        if (!running) break;
                    }
                    byte[] buffer = new byte[bufferSize];
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet);
                    OnMessageReceivedListener localListener;
                    synchronized (lock) {
                        localListener = listener;
                    }
                    if (localListener != null) {
                        localListener.onMessageReceived(packet.getData(), packet.getAddress(), packet.getPort());
                    }
                    Thread.sleep(1);
                }
            } catch (IOException e) {
                synchronized (lock) {
                    if (running) {
                        System.err.println("error in udpsocket receiving: " + e);
                    }
                }
            } catch (InterruptedException e) {
                running=false;
                System.err.println("interrupted the udp socket receiving");
            }
        });
        receiveThread.start();
    }

    //send a packet over the udp socket to the server
    public void send(byte[] data, String ipAddress, int port) throws IOException {
        InetAddress address = InetAddress.getByName(ipAddress);
        synchronized (lock) {
            if (socket == null || socket.isClosed()) {
                throw new IOException("Socket is closed");
            }
            DatagramPacket packet = new DatagramPacket(data, data.length, address, port);
            socket.send(packet);
        }
    }

    //stop the udp socket, calling this on exiting the call
    public void stop() {
        synchronized (lock) {
            running = false;
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        }
        if (receiveThread != null && receiveThread.isAlive()) {
            receiveThread.interrupt();
        }
    }

    public void setOnMessageReceivedListener(OnMessageReceivedListener listener) {
        synchronized (lock) {
            this.listener = listener;
        }
    }

    public boolean isClosed() {
        synchronized (lock) {
            return socket == null || socket.isClosed();
        }
    }
}

