package com.chess.network;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Array;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.util.HashMap;
import java.util.Map;

public class LanDiscovery {
    private static final int UDP_PORT = 55555;
    private static final String MAGIC = "CHESS_GAME_V1";

    private static Thread broadcastThread;
    private static boolean isBroadcasting = false;

    public static class ServerInfo {
        public String ip;
        public String nickname;
        public ServerInfo(String ip, String nickname) {
            this.ip = ip;
            this.nickname = nickname;
        }
    }

    public static void startBroadcasting(String nickname) {
        if (isBroadcasting) return;
        isBroadcasting = true;

        broadcastThread = new Thread(() -> {
            try (DatagramSocket socket = new DatagramSocket()) {
                socket.setBroadcast(true);
                InetAddress broadcastAddr = InetAddress.getByName("255.255.255.255");
                byte[] buffer = (MAGIC + ":" + nickname).getBytes();

                while (isBroadcasting) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length, broadcastAddr, UDP_PORT);
                    socket.send(packet);
                    Thread.sleep(1000);
                }
            } catch (Exception e) {
                Gdx.app.error("LAN", "Broadcast error: " + e.getMessage());
            }
        });
        broadcastThread.setDaemon(true);
        broadcastThread.start();
    }

    public static void stopBroadcasting() {
        isBroadcasting = false;
        if (broadcastThread != null) {
            broadcastThread.interrupt();
            broadcastThread = null;
        }
    }

    public static void scanNetwork(ScanCallback callback) {
        new Thread(() -> {
            Map<String, String> foundServers = new HashMap<>();
            com.chess.ChessGame.multicastController.acquireMulticastLock();

            try (DatagramSocket socket = new DatagramSocket(UDP_PORT)) {
                socket.setSoTimeout(2000);
                byte[] buffer = new byte[1024];
                long endTime = System.currentTimeMillis() + 2000;
                while (System.currentTimeMillis() < endTime) {
                    try {
                        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                        socket.receive(packet);
                        String msg = new String(packet.getData(), 0, packet.getLength());
                        if (msg.startsWith(MAGIC)) {
                            String ip = packet.getAddress().getHostAddress();
                            String nickname = "Unknown";
                            String[] parts = msg.split(":");
                            if (parts.length >= 2) nickname = parts[1];
                            foundServers.put(ip, nickname);
                        }
                    } catch (SocketTimeoutException e) {
                        break;
                    }
                }
            } catch (Exception e) {
                Gdx.app.error("LAN", "Scan error: " + e.getMessage());
            } finally {
                com.chess.ChessGame.multicastController.releaseMulticastLock();
            }

            Array<ServerInfo> result = new Array<>();
            for (Map.Entry<String, String> entry : foundServers.entrySet()) {
                result.add(new ServerInfo(entry.getKey(), entry.getValue()));
            }

            Gdx.app.postRunnable(() -> callback.onScanComplete(result));
        }).start();
    }

    public interface ScanCallback {
        void onScanComplete(Array<ServerInfo> foundServers);
    }
}
